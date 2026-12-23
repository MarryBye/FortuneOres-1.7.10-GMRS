package com.marrybye.fortuneores.common.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.BlockEvent.HarvestDropsEvent;
import net.minecraftforge.oredict.OreDictionary;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.config.Config;
import com.marrybye.fortuneores.common.ore.BlockFortuneOre;
import com.marrybye.fortuneores.common.ore.Drops;
import com.marrybye.fortuneores.common.ore.ForeignOreBlock;
import com.marrybye.fortuneores.common.ore.Ore;
import com.marrybye.fortuneores.common.ore.OreNames;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Turns the drops of a mined foreign ore block (vanilla or from another mod) into this mod's chunks.
 *
 * <p>
 * The swap itself lives in the static {@link #swapDrops} because it has to run from two places:
 *
 * <ul>
 * <li>{@link com.marrybye.fortuneores.mixins.MixinBlock}, injected into {@code Block.getDrops} - the method
 * <em>every</em> drop path funnels through, including the machine miners (Mekanism's Digital Miner, quarries, ...) that
 * collect a block's drops themselves and never fire a Forge harvest event;</li>
 * <li>the {@link HarvestDropsEvent} handler below, which still covers the blocks whose class overrides
 * {@code getDrops} wholesale (the mixin only applies to {@code Block}'s own implementation) and which is where the
 * mod's extra mining XP is granted.</li>
 * </ul>
 *
 * <p>
 * Both entry points are idempotent: whichever runs first converts the drops, and the other one sees chunks already in
 * the list and leaves them alone.
 *
 * <p>
 * An ore block is recognised by <em>the block that was mined</em> (its instance plus its metadata), not by what it
 * drops, so what it would have dropped does not matter: an ore handing out a finished item (Thaumcraft's amber-bearing
 * stone drops plain amber) is swapped just like one dropping an ore-dicted ItemBlock. The blocks worth swapping are
 * collected from the ore dictionary, from {@link Ore#vanillaBlocks} and from {@link Ore#foreignBlockIds}. Matching the
 * dropped stack through the ore dictionary is kept as a fallback for drops that are ore blocks in their own right.
 */
public class OreSwapper {

    /** Immutable snapshot of every lookup table, replaced as a single unit on rebuild. */
    private static final class Tables {

        final Map<Integer, DropStorage> dropMap;
        final Map<Block, DropStorage[]> blockMap;
        final Map<Integer, DropStorage> xpDropMap;
        final Map<Block, DropStorage[]> xpBlockMap;

        Tables(Map<Integer, DropStorage> dropMap, Map<Block, DropStorage[]> blockMap,
            Map<Integer, DropStorage> xpDropMap, Map<Block, DropStorage[]> xpBlockMap) {
            this.dropMap = dropMap;
            this.blockMap = blockMap;
            this.xpDropMap = xpDropMap;
            this.xpBlockMap = xpBlockMap;
        }
    }

    private static volatile Tables tables;

    /** True once the drop tables have been built; early callers wait until post-initialization sets them up. */
    public static boolean isReady() {
        return tables != null;
    }

    /**
     * Builds all lookup tables. Called from {@link FortuneOres#postInit}, once every mod has registered the ingots and
     * gems that decide which ores have a material at all, and lazily from {@link #swapDrops} in case something manages
     * to break a block even earlier. Idempotent.
     */
    public static synchronized void build() {
        if (tables != null) return;
        tables = buildTables();
    }

    /** Rebuilds the lookup tables after a runtime configuration change, publishing one new snapshot. */
    public static synchronized void rebuild() {
        tables = buildTables();
    }

    /** Returns the current tables, building them lazily on first use. */
    private static Tables currentTables() {
        Tables current = tables;
        if (current != null) return current;
        build();
        return tables;
    }

    private static Tables buildTables() {
        Map<Ore, MaterialInfo> materials = new HashMap<Ore, MaterialInfo>();

        Map<Integer, DropStorage> newDropMap = new HashMap<Integer, DropStorage>();
        Map<Block, DropStorage[]> newBlockMap = new HashMap<Block, DropStorage[]>();
        buildDropMap(newDropMap, false, materials);
        buildBlockMap(newBlockMap, false, materials);

        // XP overrides follow the material rather than EnableRawOre, so a player can tune or disable the experience of
        // a vanilla or modded ore without having to hand out chunks from it.
        Map<Integer, DropStorage> newXpDropMap = new HashMap<Integer, DropStorage>();
        Map<Block, DropStorage[]> newXpBlockMap = new HashMap<Block, DropStorage[]>();
        buildDropMap(newXpDropMap, true, materials);
        buildBlockMap(newXpBlockMap, true, materials);

        if (Config.debugLogging) {
            FortuneOres.debug(
                "Built ore drop tables: %d ore-dictionary entries and %d block entries (%d XP entries and %d XP blocks).",
                newDropMap.size(),
                newBlockMap.size(),
                newXpDropMap.size(),
                newXpBlockMap.size());
        }
        return new Tables(
            Collections.unmodifiableMap(newDropMap),
            Collections.unmodifiableMap(newBlockMap),
            Collections.unmodifiableMap(newXpDropMap),
            Collections.unmodifiableMap(newXpBlockMap));
    }

    /** Whether an ore contributes to a table: swapping requires EnableRawOre, while XP follows material presence. */
    private static boolean included(Ore ore, boolean forXp) {
        return forXp ? ore.materialFound : ore.swapsDrops();
    }

    /**
     * Fills an ore-dictionary id table in two passes, because two ores may share a name: Rutile carries oreTitanium
     * so it can be processed as titanium, but a mined titanium ore block still belongs to the Titanium ore. An ore's
     * own names are claimed first and an alias only takes what is left, so the ore owning a name outright always wins.
     */
    private static void buildDropMap(Map<Integer, DropStorage> target, boolean forXp,
        Map<Ore, MaterialInfo> materials) {
        for (Ore ore : FortuneOres.oreStorage) {
            if (!included(ore, forXp)) continue;

            for (int i = 0; i < ore.oreNames.size(); i++) {
                if (!ore.isAlias(i)) addOreWithVariants(target, ore.oreNames.get(i), ore, materials);
            }
        }
        for (Ore ore : FortuneOres.oreStorage) {
            if (!included(ore, forXp)) continue;

            for (int i = 0; i < ore.oreNames.size(); i++) {
                if (!ore.isAlias(i)) continue;

                String oreName = ore.oreNames.get(i);
                String deepslateName = OreNames.deepslateVariant(oreName);
                if (isClaimed(target, oreName) || isClaimed(target, deepslateName)) continue;
                addOreWithVariants(target, oreName, ore, materials);
            }
        }
    }

    private static boolean isClaimed(Map<Integer, DropStorage> target, String oreName) {
        return oreName != null && OreDictionary.doesOreNameExist(oreName)
            && target.containsKey(OreDictionary.getOreID(oreName));
    }

    private static void addOreWithVariants(Map<Integer, DropStorage> target, String oreName, Ore ore,
        Map<Ore, MaterialInfo> materials) {
        addOre(target, oreName, ore, materials);
        addOre(target, OreNames.deepslateVariant(oreName), ore, materials);
    }

    private static void addOre(Map<Integer, DropStorage> target, String oreName, Ore ore,
        Map<Ore, MaterialInfo> materials) {
        if (oreName == null || !OreDictionary.doesOreNameExist(oreName)) return;
        target.put(OreDictionary.getOreID(oreName), storageFor(ore, OreNames.isNetherVariant(oreName), materials));
    }

    /** How many chunks one mined block of {@code ore} yields; the legacy "oreNether*" names pay out double. */
    private static DropStorage storageFor(Ore ore, boolean nether, Map<Ore, MaterialInfo> materials) {
        int dropMin = ore.dropCount;
        int dropMax = Math.max(ore.dropCount, ore.dropCountMax);
        if (nether) {
            dropMin *= 2;
            dropMax *= 2;
        }
        MaterialInfo material = materials.get(ore);
        if (material == null) {
            material = new MaterialInfo(ore);
            materials.put(ore, material);
        }
        return new DropStorage(ore, dropMin, dropMax, material);
    }

    /**
     * Builds the mined-block lookup table: everything an ore owns outright - its vanilla blocks, its own
     * ore-dictionary names and the foreign blocks pinned to it by registry id.
     */
    private static void buildBlockMap(Map<Block, DropStorage[]> target, boolean forXp,
        Map<Ore, MaterialInfo> materials) {
        for (Ore ore : FortuneOres.oreStorage) {
            if (!included(ore, forXp)) continue;

            // Vanilla ore blocks (coal, diamond, ...) are not ore-dicted, and lit redstone ore is a block of its own.
            if (ore.vanillaBlocks != null) {
                DropStorage entry = storageFor(ore, false, materials);
                for (Block block : ore.vanillaBlocks) {
                    markBlock(target, block, OreDictionary.WILDCARD_VALUE, entry, true);
                }
            }

            markNamedBlocks(target, ore, false, materials);

            // Ores their own mod never puts in the ore dictionary, addressed by registry id instead.
            for (ForeignOreBlock foreign : ore.foreignBlocks) {
                markBlock(target, foreign.block, foreign.meta, storageFor(ore, false, materials), true);
            }
        }

        // Aliases second, and only for blocks no ore has claimed by a name of its own.
        for (Ore ore : FortuneOres.oreStorage) {
            if (!included(ore, forXp)) continue;

            markNamedBlocks(target, ore, true, materials);
        }
    }

    /** Marks every block registered under the ore's own names ({@code aliases} false) or under its aliases (true). */
    private static void markNamedBlocks(Map<Block, DropStorage[]> target, Ore ore, boolean aliases,
        Map<Ore, MaterialInfo> materials) {
        for (int i = 0; i < ore.oreNames.size(); i++) {
            if (ore.isAlias(i) != aliases) continue;

            String oreName = ore.oreNames.get(i);
            String deepslateName = OreNames.deepslateVariant(oreName);
            markOreDictionaryBlocks(target, oreName, ore, aliases, materials);
            if (deepslateName != null) markOreDictionaryBlocks(target, deepslateName, ore, aliases, materials);
        }
    }

    private static void markOreDictionaryBlocks(Map<Block, DropStorage[]> target, String oreName, Ore ore,
        boolean aliases, Map<Ore, MaterialInfo> materials) {
        if (!OreDictionary.doesOreNameExist(oreName)) return;
        boolean nether = OreNames.isNetherVariant(oreName);
        DropStorage entry = storageFor(ore, nether, materials);
        for (ItemStack stack : OreDictionary.getOres(oreName)) {
            if (stack == null || stack.getItem() == null) continue;
            markBlock(target, Block.getBlockFromItem(stack.getItem()), stack.getItemDamage(), entry, !aliases);
        }
    }

    /** {@code claim} false only fills metadata values still unclaimed, which is how an alias yields to an owner. */
    private static void markBlock(Map<Block, DropStorage[]> target, Block block, int meta, DropStorage entry,
        boolean claim) {
        if (block == null || block == Blocks.air) return;
        // Our own ore blocks carry the very same ore-dictionary names and roll their own drops in
        // BlockFortuneOre#getDrops and XP in BlockFortuneOre#getExpDrop - never touch those.
        if (block instanceof BlockFortuneOre) return;

        DropStorage[] metas = target.get(block);
        if (metas == null) {
            metas = new DropStorage[16];
            target.put(block, metas);
        }

        if (meta == OreDictionary.WILDCARD_VALUE) {
            // A wildcard registration claims only the metadata values no ore has claimed by number.
            for (int i = 0; i < metas.length; i++) {
                if (metas[i] == null) metas[i] = entry;
            }
        } else if (meta >= 0 && meta < metas.length) {
            if (claim || metas[meta] == null) metas[meta] = entry;
        }
    }

    /** The chunk drop registered for the mined block at this metadata, or null when the block is none of ours. */
    private static DropStorage lookupBlock(Map<Block, DropStorage[]> table, Block block, int metadata) {
        DropStorage[] metas = table.get(block);
        if (metas == null || metadata < 0 || metadata >= metas.length) return null;
        return metas[metadata];
    }

    /**
     * Replaces every matching ore drop in {@code drops} with this mod's chunks, in place.
     *
     * @return true when the list was changed, false when this block is none of our business (or its drops have already
     *         been converted by the other entry point).
     */
    public static boolean swapDrops(Block block, int metadata, List<ItemStack> drops, int fortune, Random rand) {
        return swapDrops(block, metadata, drops, fortune, rand, false);
    }

    /**
     * Replaces matching ore drops in {@code drops}. When {@code preserveBonusDrops} is true (the HarvestDropsEvent
     * path), only the mined block's own drop is replaced; other mods' bonus drops in the list are preserved.
     */
    public static boolean swapDrops(Block block, int metadata, List<ItemStack> drops, int fortune, Random rand,
        boolean preserveBonusDrops) {
        if (block == null || drops == null || drops.isEmpty()) return false;
        // Our own ore blocks roll their chunk drops in BlockFortuneOre#getDrops; never touch them again.
        if (block instanceof BlockFortuneOre) return false;

        Tables current = currentTables();

        // Already converted (the mixin runs before the harvest event) - nothing left to do.
        if (containsChunk(drops)) return false;

        // Primary match: the block that was mined. Whatever it would have dropped is replaced wholesale, so this also
        // covers the ores that drop a finished item (Thaumcraft amber, vanilla coal/diamond/redstone/lapis, ...).
        DropStorage blockEntry = lookupBlock(current.blockMap, block, metadata);
        if (blockEntry != null) {
            int count = preserveBonusDrops ? Drops.recallRoll(block, metadata) : -1;
            if (count < 0) {
                count = Drops.applyFortune(
                    Drops.randomInRange(blockEntry.countMin, blockEntry.countMax, rand),
                    fortune,
                    rand,
                    blockEntry.ore);
            }
            if (!preserveBonusDrops) Drops.rememberRoll(block, metadata, count);

            if (Config.debugLogging) {
                FortuneOres.debug(
                    "Replacing drops from %s (metadata %d) with %d %s chunks (fortune %d).",
                    block,
                    metadata,
                    count,
                    blockEntry.ore.name,
                    fortune);
            }
            if (preserveBonusDrops) {
                Iterator<ItemStack> iterator = drops.iterator();
                while (iterator.hasNext()) {
                    ItemStack drop = iterator.next();
                    if (isOriginalOreDrop(current, block, blockEntry, drop)) iterator.remove();
                }
            } else {
                drops.clear();
            }
            Drops.addStackedDrops(drops, FortuneOres.itemChunk, blockEntry.ore.meta, count);
            return true;
        }

        // Fallback: the drop is an ore block itself (a machine handing out ore blocks, a block dropping a different
        // ore than it is). Never touch container contents or re-roll Fortune on stacked container output.
        if (block.hasTileEntity(metadata)) return false;
        ArrayList<ItemStack> newDrops = new ArrayList<ItemStack>(drops.size());
        boolean modified = false;

        // Only ItemBlocks can be an ore block's drop; anything else (a finished item, a bonus drop) passes through.
        for (ItemStack drop : drops) {
            DropStorage result = (drop != null && drop.getItem() instanceof ItemBlock) ? lookup(current.dropMap, drop)
                : null;

            if (result == null) {
                if (drop != null) newDrops.add(drop);
                continue;
            }

            modified = true;
            // A drop of N ore blocks (some machines hand out stacks) yields N separate chunk rolls.
            int effectiveFortune = drop.stackSize > 1 ? 0 : fortune;
            for (int stack = 0; stack < Math.max(1, drop.stackSize); ++stack) {
                int count = Drops.applyFortune(
                    Drops.randomInRange(result.countMin, result.countMax, rand),
                    effectiveFortune,
                    rand,
                    result.ore);
                Drops.addStackedDrops(newDrops, FortuneOres.itemChunk, result.ore.meta, count);
            }
        }

        if (!modified) return false;

        if (Config.debugLogging) {
            FortuneOres.debug(
                "Converted ore-block drops from %s (metadata %d) into %d stacks.",
                block,
                metadata,
                newDrops.size());
        }
        drops.clear();
        drops.addAll(newDrops);
        return true;
    }

    /** Whether a drop is one of the mined block's own drops rather than another mod's bonus drop. */
    private static boolean isOriginalOreDrop(Tables current, Block block, DropStorage entry, ItemStack drop) {
        if (drop == null || drop.getItem() == null) return false;
        if (drop.getItem() instanceof ItemBlock) {
            Block droppedBlock = Block.getBlockFromItem(drop.getItem());
            if (droppedBlock == block) return true;
        }
        Ore ore = entry.ore;
        if (ore.isVanilla && ore.vanillaSmeltResult != null
            && drop.getItem() == ore.vanillaSmeltResult.getItem()
            && drop.getItemDamage() == ore.vanillaSmeltResult.getItemDamage()) {
            return true;
        }
        MaterialInfo material = entry.material;
        if (material.smeltItem != null && drop.getItem() == material.smeltItem
            && drop.getItemDamage() == material.smeltMeta) {
            return true;
        }
        if (material.matchesOreId(drop)) return true;
        return lookup(current.dropMap, drop) != null;
    }

    /** The chunk drop registered for the first ore-dictionary name of {@code stack} we know about, or null. */
    private static DropStorage lookup(Map<Integer, DropStorage> table, ItemStack stack) {
        int[] oreIDs = OreDictionary.getOreIDs(stack);
        for (int i = 0; i < oreIDs.length; i++) {
            DropStorage result = table.get(oreIDs[i]);
            if (result != null) return result;
        }
        return null;
    }

    private static boolean containsChunk(List<ItemStack> drops) {
        for (ItemStack drop : drops) {
            if (drop != null && drop.getItem() == FortuneOres.itemChunk) return true;
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void SwapOres(HarvestDropsEvent event) {
        if (event.world == null) return;
        if (event.isSilkTouching) return;
        if (event.drops.isEmpty()) return;
        // Our own blocks pay out their own drops and XP (BlockFortuneOre#getDrops / #getExpDrop).
        if (event.block instanceof BlockFortuneOre) {
            restoreOwnDrops(event);
            return;
        }

        // The mixin may already have converted the drops in Block#getDrops; swapping is idempotent and this path still
        // covers blocks that override getDrops wholesale.
        swapDrops(event.block, event.blockMetadata, event.drops, event.fortuneLevel, event.world.rand, true);
    }

    /**
     * Puts this mod's drop back when another mod already turned it into its own raw ore. Et Futurum Requiem does so
     * for every drop tagged {@code oreIron}, {@code oreGold} or {@code oreCopper}, at the highest event priority.
     */
    private static void restoreOwnDrops(HarvestDropsEvent event) {
        BlockFortuneOre block = (BlockFortuneOre) event.block;
        Ore ore = block.ore;
        ItemStack expected = ore.swapsDrops() ? new ItemStack(FortuneOres.itemChunk, 1, ore.meta)
            : ore.finishedDrop != null ? ore.finishedDrop : ore.blockStack(0);
        for (ItemStack drop : event.drops) {
            if (drop != null && drop.isItemEqual(expected)) return;
        }

        DropStorage entry = storageFor(ore, false, new HashMap<Ore, MaterialInfo>());
        Tables current = currentTables();
        boolean replaced = false;
        Iterator<ItemStack> iterator = event.drops.iterator();
        while (iterator.hasNext()) {
            if (!isOriginalOreDrop(current, event.block, entry, iterator.next())) continue;
            iterator.remove();
            replaced = true;
        }
        if (!replaced) return;

        if (ore.dropsItself()) {
            event.drops.add(expected);
            return;
        }
        int count = Drops.recallRoll(event.block, event.blockMetadata);
        if (count < 0) count = Drops.rollChunks(ore, event.fortuneLevel, event.world.rand);
        block.addDrops(event.drops, count);
    }

    /**
     * Replaces the mining experience of a matching foreign ore block with this ore's configured amount. Runs at
     * LOWEST priority so the per-ore config wins over vanilla and modded {@code getExpDrop} implementations, including
     * blocks that override it to return 0 or their own payout. Silk Touch and blocks the tool cannot harvest give 0,
     * matching vanilla, and explosions never fire this event.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void overrideXpDrop(BlockEvent.BreakEvent event) {
        if (event == null || event.isCanceled()) return;
        if (event.world == null || event.block == null) return;
        // Our own blocks use BlockFortuneOre#getExpDrop, which reads the same configured range.
        if (event.block instanceof BlockFortuneOre) return;

        EntityPlayer player = event.getPlayer();
        if (player == null || player.capabilities.isCreativeMode) return;

        Ore ore = oreOfForXp(currentTables(), event.block, event.blockMetadata);
        if (ore == null) return;
        // Without raw ore an iron ore block still drops itself; experience would make it an endless farm.
        if (!ore.swapsDrops() && dropsItself(event)) return;

        boolean silkTouch = event.block
            .canSilkHarvest(event.world, player, event.x, event.y, event.z, event.blockMetadata)
            && EnchantmentHelper.getSilkTouchModifier(player);
        if (silkTouch || !ForgeHooks.canHarvestBlock(event.block, player, event.blockMetadata)) {
            event.setExpToDrop(0);
            return;
        }
        int xp = Drops.rollXp(ore, event.world.rand);
        if (Config.debugLogging) {
            FortuneOres.debug(
                "Overriding mining XP for %s (metadata %d) to %d for %s.",
                event.block,
                event.blockMetadata,
                xp,
                ore.name);
        }
        event.setExpToDrop(xp);
    }

    /** Whether the block pays out itself. Asks for the real drops: many mods only override {@code getDrops}. */
    private static boolean dropsItself(BlockEvent.BreakEvent event) {
        Item own = Item.getItemFromBlock(event.block);
        for (ItemStack drop : event.block.getDrops(event.world, event.x, event.y, event.z, event.blockMetadata, 0)) {
            if (drop != null && drop.getItem() == own) return true;
        }
        return false;
    }

    /** The ore a mined block belongs to through the XP table (independent of EnableRawOre), or null. */
    private static Ore oreOfForXp(Tables current, Block block, int metadata) {
        DropStorage entry = lookupBlock(current.xpBlockMap, block, metadata);
        if (entry != null) return entry.ore;

        Item blockItem = Item.getItemFromBlock(block);
        if (blockItem == null) return null;

        // Every name the block carries, not just the first one: a block registered as both oreCopper and oreTin-like
        // aliases would otherwise be looked up under whichever name Forge happened to register first.
        for (int id : OreDictionary.getOreIDs(new ItemStack(blockItem, 1, metadata))) {
            entry = current.xpDropMap.get(Integer.valueOf(id));
            if (entry != null) return entry.ore;
        }
        return null;
    }

    /** Material facts about an ore cached once per table rebuild and shared by all its drop entries. */
    private static final class MaterialInfo {

        final Item smeltItem;
        final int smeltMeta;
        final Set<Integer> materialOreIds;

        MaterialInfo(Ore ore) {
            ItemStack smeltResult = FortuneOres.resolveSmeltResult(ore);
            smeltItem = smeltResult != null ? smeltResult.getItem() : null;
            smeltMeta = smeltResult != null ? smeltResult.getItemDamage() : -1;

            Set<Integer> ids = new HashSet<Integer>();
            for (String smeltName : ore.smeltNames) addOreId(ids, smeltName);
            addOreId(ids, "raw" + ore.name);
            for (String base : ore.smeltBases) {
                addOreId(ids, "raw" + base);
                addOreId(ids, "gem" + base);
                addOreId(ids, "dust" + base);
                addOreId(ids, "crystal" + base);
            }
            materialOreIds = Collections.unmodifiableSet(ids);
        }

        private static void addOreId(Set<Integer> ids, String oreName) {
            if (oreName == null || oreName.isEmpty()) return;
            if (!OreDictionary.doesOreNameExist(oreName)) return;
            ids.add(Integer.valueOf(OreDictionary.getOreID(oreName)));
        }

        boolean matchesOreId(ItemStack drop) {
            if (materialOreIds.isEmpty()) return false;
            for (int id : OreDictionary.getOreIDs(drop)) {
                if (materialOreIds.contains(Integer.valueOf(id))) return true;
            }
            return false;
        }
    }

    private static final class DropStorage {

        final Ore ore;
        final int countMin;
        final int countMax;
        final MaterialInfo material;

        DropStorage(Ore ore, int baseCountMin, int baseCountMax, MaterialInfo material) {
            this.ore = ore;
            countMin = baseCountMin;
            countMax = baseCountMax;
            this.material = material;
        }
    }

}
