package com.marrybye.fortuneores.common.world;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraft.world.gen.feature.WorldGenerator;
import net.minecraftforge.event.terraingen.OreGenEvent;
import net.minecraftforge.event.terraingen.OreGenEvent.GenerateMinable.EventType;
import net.minecraftforge.oredict.OreDictionary;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.config.Config;
import com.marrybye.fortuneores.common.ore.BlockFortuneOre;
import com.marrybye.fortuneores.common.ore.ForeignOreBlock;
import com.marrybye.fortuneores.common.ore.HostRock;
import com.marrybye.fortuneores.common.ore.Ore;
import com.marrybye.fortuneores.common.ore.OreNames;

import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Suppresses or, in {@link com.marrybye.fortuneores.common.config.OreGenMode#REPLACE}, converts foreign ore generation.
 * Suppression applies to {@link Ore#suppressesForeignGen()} ores, which are the
 * {@link com.marrybye.fortuneores.common.config.OreGenMode#CUSTOM} and
 * {@link com.marrybye.fortuneores.common.config.OreGenMode#DISABLED} modes. The standard
 * {@link OreGenEvent.GenerateMinable} event covers vanilla and modded veins, while the strict layer hooks
 * {@code World.setBlock} to catch generators that never fire that event. Dirt and gravel pockets are never touched.
 *
 * <p>
 * Both lookup tables are immutable snapshots published through volatile fields, so a runtime config rebuild from the
 * client thread never mutates structures the integrated server is reading.
 */
public class OreGenSuppressor {

    /** Immutable snapshot of the event-suppression tables, replaced as a single unit on rebuild. */
    private static final class EventTables {

        final Set<EventType> suppressTypes;
        final Set<Integer> suppressOreIds;
        final Field oreBlockField;
        final Field oreBlockMetaField;

        EventTables(Set<EventType> suppressTypes, Set<Integer> suppressOreIds, Field oreBlockField,
            Field oreBlockMetaField) {
            this.suppressTypes = suppressTypes;
            this.suppressOreIds = suppressOreIds;
            this.oreBlockField = oreBlockField;
            this.oreBlockMetaField = oreBlockMetaField;
        }
    }

    private static volatile EventTables eventTables;
    /** Foreign ore block -> which of its 16 metadata values belong to a suppressed ore. */
    private static volatile Map<Block, boolean[]> suppressBlocks = Collections.emptyMap();
    /** Foreign ore block -> the ore whose block takes its place, per metadata value. */
    private static volatile Map<Block, Ore[]> replaceBlocks = Collections.emptyMap();
    /** False until the block table has found at least one block worth checking; keeps the hook free. */
    private static volatile boolean blockTableActive;
    private static volatile boolean blockTableBuilt;

    /**
     * How deep into chunk population this thread currently is. A counter rather than a flag because generating one
     * chunk can cascade into generating its neighbours, nesting {@code populate} calls.
     */
    private static final ThreadLocal<int[]> WORLD_GEN_DEPTH = new ThreadLocal<int[]>() {

        @Override
        protected int[] initialValue() {
            return new int[1];
        }
    };

    /** Rebuilds the event and block suppression tables after a runtime configuration change. */
    public static synchronized void rebuild() {
        eventTables = createEventTables();
        createBlockTables();
    }

    /** Maps this mod's ore name onto the vanilla ore-gen {@link EventType} it corresponds to, or {@code null}. */
    private static EventType vanillaType(String oreName) {
        if (oreName.equalsIgnoreCase("Coal")) return EventType.COAL;
        if (oreName.equalsIgnoreCase("Iron")) return EventType.IRON;
        if (oreName.equalsIgnoreCase("Gold")) return EventType.GOLD;
        if (oreName.equalsIgnoreCase("Diamond")) return EventType.DIAMOND;
        if (oreName.equalsIgnoreCase("Redstone")) return EventType.REDSTONE;
        if (oreName.equalsIgnoreCase("Lapis")) return EventType.LAPIS;
        if (oreName.equalsIgnoreCase("Quartz")) return EventType.QUARTZ;
        return null;
    }

    /** Names claimed as primary names by any ore, used to keep aliases from stealing another ore's identity. */
    private static Set<String> claimedPrimaryNames() {
        Set<String> claimed = new HashSet<String>();
        for (Ore ore : FortuneOres.oreStorage) {
            int limit = Math.min(ore.primaryNameCount, ore.oreNames.size());
            for (int i = 0; i < limit; i++) claimed.add(ore.oreNames.get(i));
        }
        return claimed;
    }

    /** Primary names of the ore plus aliases no other ore owns as a primary name, with deepslate variants. */
    private static List<String> suppressionNames(Ore ore, Set<String> claimedPrimary) {
        List<String> names = new ArrayList<String>();
        for (int i = 0; i < ore.oreNames.size(); i++) {
            String oreName = ore.oreNames.get(i);
            if (OreNames.isNetherVariant(oreName)) continue;
            if (ore.isAlias(i) && claimedPrimary.contains(oreName)) continue;
            names.add(oreName);
            String deepslate = OreNames.deepslateVariant(oreName);
            if (deepslate != null) names.add(deepslate);
        }
        return names;
    }

    /** Builds a fresh event-suppression snapshot from the current configuration. */
    private static EventTables createEventTables() {
        Set<EventType> types = EnumSet.noneOf(EventType.class);
        Set<Integer> oreIds = new HashSet<Integer>();
        Set<String> claimedPrimary = claimedPrimaryNames();
        for (Ore ore : FortuneOres.oreStorage) {
            if (!ore.suppressesForeignGen()) continue;

            EventType type = vanillaType(ore.name);
            if (type != null) types.add(type);

            for (String oreName : suppressionNames(ore, claimedPrimary)) {
                if (!OreDictionary.doesOreNameExist(oreName)) continue;
                oreIds.add(OreDictionary.getOreID(oreName));
            }
        }

        Field blockField = null;
        Field metaField = null;
        try {
            List<Field> fields = new ArrayList<Field>();
            for (Field field : WorldGenMinable.class.getDeclaredFields()) {
                if (Block.class.isAssignableFrom(field.getType())) fields.add(field);
            }
            blockField = findBlockField(fields);
            if (blockField != null) blockField.setAccessible(true);
            metaField = findMetaField();
            if (metaField != null) metaField.setAccessible(true);
        } catch (Throwable ignored) {
            // Reflection unavailable: modded CUSTOM veins simply can't be inspected (vanilla types still work).
        }
        return new EventTables(
            Collections.unmodifiableSet(types),
            Collections.unmodifiableSet(oreIds),
            blockField,
            metaField);
    }

    /** Returns the event snapshot, building it lazily on first use. */
    private static EventTables eventTables() {
        EventTables current = eventTables;
        if (current != null) return current;
        buildEventTables();
        return eventTables;
    }

    private static synchronized void buildEventTables() {
        if (eventTables == null) eventTables = createEventTables();
    }

    private static Field findBlockField(List<Field> fields) {
        for (String name : new String[] { "field_150519_a", "oreBlock" }) {
            for (Field field : fields) {
                if (field.getName()
                    .equals(name)) return field;
            }
        }
        for (Field field : fields) {
            if (!field.getName()
                .equals("field_150518_c")
                && !field.getName()
                    .equals("targetBlock"))
                return field;
        }
        return fields.isEmpty() ? null : fields.get(0);
    }

    private static Field findMetaField() {
        for (String name : new String[] { "mineableBlockMeta", "field_150520_b" }) {
            try {
                Field field = WorldGenMinable.class.getDeclaredField(name);
                if (field.getType() == int.class) return field;
            } catch (NoSuchFieldException ignored) {
                // Try the next name.
            }
        }
        for (Field field : WorldGenMinable.class.getDeclaredFields()) {
            if (field.getType() != int.class) continue;
            String name = field.getName();
            if (name.equals("numberOfBlocks") || name.equals("field_76541_b") || name.startsWith("__OBFID")) continue;
            return field;
        }
        return null;
    }

    @SubscribeEvent
    public void onGenerateMinable(OreGenEvent.GenerateMinable event) {
        // Never cancel plain terrain fillers - only actual ore veins.
        if (event.type == EventType.DIRT || event.type == EventType.GRAVEL) return;

        EventTables tables = eventTables();
        if (!blockTableBuilt) buildBlockTable();

        if (tables.suppressTypes.contains(event.type)) {
            if (Config.debugLogging) {
                FortuneOres.debug("Suppressed vanilla ore-gen event for %s.", event.type);
            }
            event.setResult(Result.DENY);
            return;
        }

        // Modded ores arrive as CUSTOM; identify them by the block and metadata they would place.
        if (event.type == EventType.CUSTOM && matchesSuppressedOre(tables, event.generator)) {
            if (Config.debugLogging) {
                FortuneOres.debug("Suppressed modded ore-gen event from %s.", event.generator);
            }
            event.setResult(Result.DENY);
        }
    }

    // ---- Strict suppression: deny the block placement itself -------------------------------------------------------

    /** Called from {@link com.marrybye.fortuneores.mixins.MixinChunkProviderServer} around chunk population. */
    public static void beginWorldGen() {
        if (!blockTableBuilt) buildBlockTable();
        WORLD_GEN_DEPTH.get()[0]++;
    }

    public static void endWorldGen() {
        int[] depth = WORLD_GEN_DEPTH.get();
        if (depth[0] > 0) depth[0]--;
    }

    /**
     * True when this block placement is a foreign ore we suppress and must therefore be dropped on the floor. Called
     * from the {@code World.setBlock} mixin, so the cheap checks come first. It only fires during chunk population and
     * only replaces a natural host block, leaving player placement and structures alone; surface gravel ores are
     * the one exception, since they have no host rock.
     */
    public static boolean shouldSuppress(World world, int x, int y, int z, Block block, int meta) {
        if (!Config.strictOreGenSuppression) return false;
        if (!blockTableActive) return false;
        if (WORLD_GEN_DEPTH.get()[0] <= 0) return false;

        boolean[] metas = suppressBlocks.get(block);
        if (metas == null || meta < 0 || meta >= metas.length || !metas[meta]) return false;
        if (!world.blockExists(x, y, z)) return false;

        Block existing = world.getBlock(x, y, z);
        boolean naturalHost = HostRock.indexOf(existing, world.getBlockMetadata(x, y, z)) >= 0
            // Gravel ores (Tinkers' Construct) lie on the surface and replace dirt, plants and air alike.
            || block instanceof BlockFalling
            // Modded host rocks (Underground Biomes, BoP, Chisel, ...) answer isReplaceableOreGen for the
            // reference host block they replace; the target argument is the rock being replaced, not the ore.
            || existing.isReplaceableOreGen(world, x, y, z, Blocks.stone)
            || existing.isReplaceableOreGen(world, x, y, z, Blocks.netherrack)
            || existing.isReplaceableOreGen(world, x, y, z, Blocks.end_stone);
        if (naturalHost && Config.debugLogging) {
            FortuneOres.debug(
                "Suppressed foreign ore placement %s:%d at (%d, %d, %d) in dimension %d.",
                block.getUnlocalizedName(),
                meta,
                x,
                y,
                z,
                world.provider.dimensionId);
        }
        return naturalHost;
    }

    /**
     * Puts this mod's block where a foreign ore is about to generate, if that ore is in REPLACE mode. Returns false
     * when the placement is none of our business: outside of chunk population, or not into rock, which leaves
     * structures and the gravel ores on the surface alone.
     */
    public static boolean replace(World world, int x, int y, int z, Block block, int meta) {
        if (!blockTableActive || WORLD_GEN_DEPTH.get()[0] <= 0) return false;

        Ore[] metas = replaceBlocks.get(block);
        if (metas == null || meta < 0 || meta >= metas.length || metas[meta] == null) return false;
        return WorldGenOres.place(world, x, y, z, metas[meta]);
    }

    /**
     * Collects every foreign block registered under a suppression name of an ore in CUSTOM or DISABLED mode, plus its
     * vanilla and foreign blocks. Built lazily on the first chunk population and refreshed after config changes.
     */
    private static synchronized void buildBlockTable() {
        if (!blockTableBuilt) createBlockTables();
    }

    /** Builds both foreign-block tables from the current configuration. */
    private static void createBlockTables() {
        Map<Block, boolean[]> suppressed = new HashMap<Block, boolean[]>();
        Map<Block, Ore[]> replaced = new HashMap<Block, Ore[]>();
        Set<String> claimedPrimary = claimedPrimaryNames();

        for (Ore ore : FortuneOres.oreStorage) {
            boolean suppresses = ore.suppressesForeignGen();
            if (!suppresses && !ore.replacesForeignGen()) continue;

            Map<Block, boolean[]> own = foreignBlocks(ore, claimedPrimary);
            for (Map.Entry<Block, boolean[]> entry : own.entrySet()) {
                boolean[] metas = entry.getValue();
                for (int meta = 0; meta < metas.length; meta++) {
                    if (!metas[meta]) continue;
                    if (suppresses) mark(suppressed, entry.getKey(), meta);
                    else markReplaced(replaced, entry.getKey(), meta, ore);
                }
            }
        }
        suppressBlocks = Collections.unmodifiableMap(suppressed);
        replaceBlocks = Collections.unmodifiableMap(replaced);
        blockTableActive = !suppressed.isEmpty() || !replaced.isEmpty();
        blockTableBuilt = true;
    }

    private static void markReplaced(Map<Block, Ore[]> blocks, Block block, int meta, Ore ore) {
        Ore[] metas = blocks.get(block);
        if (metas == null) {
            metas = new Ore[16];
            blocks.put(block, metas);
        }
        if (metas[meta] == null) metas[meta] = ore;
    }

    /** Every foreign block and metadata value that is this ore. */
    private static Map<Block, boolean[]> foreignBlocks(Ore ore, Set<String> claimedPrimary) {
        Map<Block, boolean[]> blocks = new HashMap<Block, boolean[]>();
        for (String oreName : suppressionNames(ore, claimedPrimary)) {
            if (!OreDictionary.doesOreNameExist(oreName)) continue;
            for (ItemStack stack : OreDictionary.getOres(oreName)) {
                if (stack == null || stack.getItem() == null) continue;
                mark(blocks, Block.getBlockFromItem(stack.getItem()), stack.getItemDamage());
            }
        }

        // Vanilla ore states that are not in the ore dictionary themselves (lit redstone ore).
        if (ore.vanillaBlocks != null) {
            for (Block block : ore.vanillaBlocks) mark(blocks, block, OreDictionary.WILDCARD_VALUE);
        }

        // Ores their own mod never puts in the ore dictionary, addressed by registry id instead.
        for (ForeignOreBlock foreign : ore.foreignBlocks) mark(blocks, foreign.block, foreign.meta);
        return blocks;
    }

    private static void mark(Map<Block, boolean[]> blocks, Block block, int meta) {
        if (block == null || block == Blocks.air) return;
        // Our own ore blocks carry the very same ore-dictionary names - never deny our own generator.
        if (block instanceof BlockFortuneOre) return;

        boolean[] metas = blocks.get(block);
        if (metas == null) {
            metas = new boolean[16];
            blocks.put(block, metas);
        }

        if (meta == OreDictionary.WILDCARD_VALUE) {
            Arrays.fill(metas, true);
        } else if (meta >= 0 && meta < metas.length) {
            metas[meta] = true;
        }
    }

    /**
     * Identifies a modded ore vein by reading the ore block and metadata its {@link WorldGenMinable} would place.
     * Generators that are not {@link WorldGenMinable} cannot be inspected and are left alone.
     */
    private static boolean matchesSuppressedOre(EventTables tables, WorldGenerator generator) {
        if (!(generator instanceof WorldGenMinable) || tables.oreBlockField == null) return false;
        try {
            Object blockValue = tables.oreBlockField.get(generator);
            if (!(blockValue instanceof Block)) return false;
            Block block = (Block) blockValue;
            int meta = tables.oreBlockMetaField != null ? tables.oreBlockMetaField.getInt(generator) : 0;
            if (isSuppressedBlock(block, meta)) return true;

            Item item = Item.getItemFromBlock(block);
            if (item == null) return false;
            for (int id : OreDictionary.getOreIDs(new ItemStack(item, 1, meta))) {
                if (tables.suppressOreIds.contains(id)) return true;
            }
        } catch (Throwable ignored) {
            // Unreadable field: leave the generator alone.
        }
        return false;
    }

    private static boolean isSuppressedBlock(Block block, int meta) {
        boolean[] metas = suppressBlocks.get(block);
        return metas != null && meta >= 0 && meta < metas.length && metas[meta];
    }
}
