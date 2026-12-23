package com.marrybye.fortuneores;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.oredict.OreDictionary;

import com.marrybye.fortuneores.common.CommonProxy;
import com.marrybye.fortuneores.common.compat.EtFuturumCompat;
import com.marrybye.fortuneores.common.compat.MachineCompat;
import com.marrybye.fortuneores.common.compat.ThaumcraftCompat;
import com.marrybye.fortuneores.common.compat.TinkersCompat;
import com.marrybye.fortuneores.common.config.Config;
import com.marrybye.fortuneores.common.config.OreGenMode;
import com.marrybye.fortuneores.common.ore.BlockFortuneOre;
import com.marrybye.fortuneores.common.ore.CTabChunks;
import com.marrybye.fortuneores.common.ore.ForeignOreBlock;
import com.marrybye.fortuneores.common.ore.ItemBlockFortuneOre;
import com.marrybye.fortuneores.common.ore.ItemChunk;
import com.marrybye.fortuneores.common.ore.Ore;
import com.marrybye.fortuneores.common.ore.OreCatalog;
import com.marrybye.fortuneores.common.ore.OreHost;
import com.marrybye.fortuneores.common.ore.OreNames;
import com.marrybye.fortuneores.common.world.OreGenSuppressor;
import com.marrybye.fortuneores.common.world.OreSwapper;
import com.marrybye.fortuneores.common.world.WorldGenOres;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;

@Mod(
    modid = FortuneOres.MODID,
    name = FortuneOres.NAME,
    version = FortuneOres.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:gtnhlib@[0.12.17,);required-after:mbui@[2.1.0,);required-after:unimixins",
    guiFactory = "com.marrybye.fortuneores.client.FortuneGuiFactory")
public class FortuneOres {

    // Mod Info
    /** Also the resource domain: every asset lives under {@code assets/fortuneores/}. */
    public static final String MODID = "fortuneores";
    public static final String NAME = "Fortune Ores Redropped";
    public static final String VERSION = Tags.VERSION;
    // Mod Info End

    @SidedProxy(
        clientSide = "com.marrybye.fortuneores.client.ClientProxy",
        serverSide = "com.marrybye.fortuneores.common.CommonProxy")
    public static CommonProxy proxy;

    public static ArrayList<Ore> oreStorage;

    public static CreativeTabs creativeTab;
    public static ItemChunk itemChunk;

    // Every ore now generates its own block. The concrete blocks live on the OreHost enum values (host.groupBlocks),
    // one block per group of 16 ores; oreGroupCount is how many groups (and therefore blocks per host) there are.
    private static int oreGroupCount;
    public static Block deepslateBlock;

    public static int nextMeta;

    public FortuneOres() {
        oreStorage = new OreCatalog().build();
        nextMeta = oreStorage.size();
    }

    /**
     * Writes a diagnostic message when {@code DebugLogging} is enabled in the config. Off by default; verbose startup
     * and runtime diagnostics go through this method so the option silences all of them.
     */
    public static void debug(String format, Object... args) {
        if (!Config.debugLogging) return;
        FMLLog.info("[FortuneOres] [debug] " + format, args);
    }

    /** Looks up a registered ore by (case-insensitive) name; used by the ore blocks and the world generator. */
    public static Ore getOre(String name) {
        for (Ore ore : oreStorage) {
            if (ore.name.equalsIgnoreCase(name)) return ore;
        }
        return null;
    }

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        new Config(new Configuration(event.getSuggestedConfigurationFile()));
        debug(
            "Configuration loaded from %s.",
            event.getSuggestedConfigurationFile()
                .getAbsolutePath());
        proxy.preInit(event);

        // An ore the config switched off is not registered anywhere: no ore-dictionary entry, no smelting recipe, no
        // icon on the atlas and no generated block. With every ore off the mod registers no content at all rather than
        // an item and a creative tab that could only ever hold unusable stacks.
        if (!anyOreEnabled()) {
            FMLLog.info(
                "[FortuneOres] Every ore is disabled in the config - no item, block or ore-dictionary entry is registered.");
            return;
        }

        creativeTab = new CTabChunks(CreativeTabs.getNextID(), "OreChunks");
        itemChunk = new ItemChunk();
        GameRegistry.registerItem(itemChunk, "oreChunk");

        registerOreBlocks();
    }

    /** True when at least one ore survived the config, i.e. the mod has any content to register at all. */
    public static boolean anyOreEnabled() {
        for (Ore ore : oreStorage) {
            if (ore.enabled) return true;
        }
        return false;
    }

    /**
     * Registers the generated ore blocks, leaving out everything nothing can ever place. A host whose dimension no
     * enabled ore generates in is skipped whole - an Overworld-only pack therefore never pays for the netherrack and
     * end-stone variants - and within a host only the groups actually holding such an ore are registered. What is left
     * out stays {@code null} in {@link OreHost#groupBlocks}, which every caller reads as "this variant does not exist".
     *
     * <p>
     * A block that is not registered cannot be loaded from a save either, so switching an ore (or a whole dimension)
     * off in an existing world drops the ore blocks already generated there, exactly like removing a mod would.
     */
    private void registerOreBlocks() {
        oreGroupCount = (oreStorage.size() + BlockFortuneOre.GROUP_SIZE - 1) / BlockFortuneOre.GROUP_SIZE;

        for (Ore ore : oreStorage) {
            if (ore.genMode == OreGenMode.CUSTOM) ore.markCustomRegistered();
        }

        boolean deepslateAvailable = deepslateHostAvailable();
        int registered = 0;

        for (OreHost host : OreHost.values()) {
            host.groupBlocks = new Block[oreGroupCount];
            // The deepslate variants are hosted by another mod's block; without that mod they could never be placed.
            if (host == OreHost.DEEPSLATE && !deepslateAvailable) continue;

            for (int g = 0; g < oreGroupCount; g++) {
                if (!groupUsesHost(g, host)) continue;

                Block block = new BlockFortuneOre(host, g);
                host.groupBlocks[g] = block;
                markGroupRegistered(g, host);
                GameRegistry.registerBlock(block, ItemBlockFortuneOre.class, host.registryName + "_g" + g);
                registered++;
                debug(
                    "Registered ore block %s:%s_g%d for host %s, group %d.",
                    MODID,
                    host.registryName,
                    g,
                    host.name(),
                    g);
            }
        }

        FMLLog.info(
            "[FortuneOres] %d of %d ores enabled, %d of them generating; registered %d of %d possible ore blocks.",
            countOres(false),
            oreStorage.size(),
            countOres(true),
            registered,
            OreHost.values().length * oreGroupCount);
    }

    /** How many ores are enabled ({@code generatingOnly} false) or generate their own block (true). */
    private static int countOres(boolean generatingOnly) {
        int count = 0;
        for (Ore ore : oreStorage) {
            if (generatingOnly ? ore.generates() : ore.enabled) count++;
        }
        return count;
    }

    /** Whether any ore in this group of 16 generates in a dimension the given host covers. */
    private static boolean groupUsesHost(int group, OreHost host) {
        for (Ore ore : oresInGroup(group)) {
            if (ore.generates() && ore.wantsHost(host)) return true;
        }
        return false;
    }

    /** Tells every ore generating in the given host that its block exists now. */
    private static void markGroupRegistered(int group, OreHost host) {
        for (Ore ore : oresInGroup(group)) {
            if (ore.generates() && ore.wantsHost(host)) ore.markHostRegistered(host);
        }
    }

    private static List<Ore> oresInGroup(int group) {
        int first = group * BlockFortuneOre.GROUP_SIZE;
        int last = Math.min(first + BlockFortuneOre.GROUP_SIZE, oreStorage.size());
        return oreStorage.subList(first, last);
    }

    /**
     * Whether the deepslate variants are worth registering: the config has to name a deepslate block and the mod
     * providing it has to be installed. The block itself can only be looked up in {@link #init} - registries are still
     * filling up during pre-init - but a registry id's domain is the id of the mod that registered it, and the mod list
     * is complete well before pre-init, so a pack without a deepslate mod never registers a deepslate ore block.
     */
    private static boolean deepslateHostAvailable() {
        if (Config.deepslateBlockId == null || Config.deepslateBlockId.isEmpty()) {
            debug("DeepslateBlockId is empty; deepslate ore blocks are skipped.");
            return false;
        }

        for (String candidate : Config.deepslateBlockId.split(",")) {
            candidate = candidate.trim();
            int sep = candidate.indexOf(':');
            if (sep <= 0) continue;
            if (modLoaded(candidate.substring(0, sep))) return true;
        }

        FMLLog.info(
            "[FortuneOres] No installed mod provides '%s' - the deepslate ore blocks are not registered.",
            Config.deepslateBlockId);
        return false;
    }

    /** {@link Loader#isModLoaded} ignoring case, plus "minecraft" for the vanilla domain. */
    private static boolean modLoaded(String domain) {
        if (domain.equalsIgnoreCase("minecraft")) return true;

        for (ModContainer mod : Loader.instance()
            .getActiveModList()) {
            if (mod.getModId()
                .equalsIgnoreCase(domain)) return true;
        }
        return false;
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        // Registered unconditionally so switching an ore to DISABLED at runtime in the config screen starts
        // suppressing its ore-gen events without a restart.
        MinecraftForge.ORE_GEN_BUS.register(new OreGenSuppressor());

        // Nothing was registered in pre-init, so there is nothing to resolve or generate, but DISABLED/CUSTOM ores
        // may still need to suppress foreign generation.
        if (itemChunk == null) {
            resolveForeignBlocks();
            refreshDeepslateBlock();
            return;
        }

        // Which materials the pack actually has can only be answered now: the ore dictionary is filled during every
        // mod's pre-init, and everything below - ore-dicting, drops, world generation - depends on the answer.
        resolveMaterials();
        addOreDicting();
        addBlockOreDicting();
        warnAboutUnnamedOres();
        // Every mod has registered its blocks by now, so the "modid:name[:meta]" ore blocks can be looked up.
        resolveForeignBlocks();
        MinecraftForge.EVENT_BUS.register(new OreSwapper());

        refreshDeepslateBlock();
        if (deepslateBlock != null) {
            FMLLog.info(
                "[FortuneOres] Deepslate host block resolved to '%s'; deepslate ore variants will generate.",
                Config.deepslateBlockId);
        } else {
            FMLLog.info(
                "[FortuneOres] Deepslate host block '%s' not found - only stone-hosted ores will generate. "
                    + "Install the providing mod (e.g. Et Futurum Requiem) or set 'DeepslateBlockId' in the config.",
                Config.deepslateBlockId);
        }
        // Run late (high weight) so any mod that turns deep stone into deepslate (e.g. Et Futurum Requiem) has already
        // done so by the time our host-aware vein generator reads the terrain.
        WorldGenOres.refreshOreCache();
        GameRegistry.registerWorldGenerator(new WorldGenOres(), 2000);
    }

    /**
     * Turns every ore's declared {@code "modid:name[:meta]"} ore blocks into block references. Ids belonging to a mod
     * that is not installed are simply dropped, which is what makes these declarations soft dependencies. Rebuilds the
     * lists from scratch, so it also applies a runtime change of the configured ids.
     */
    public static void resolveForeignBlocks() {
        for (Ore ore : oreStorage) {
            ArrayList<ForeignOreBlock> blocks = new ArrayList<ForeignOreBlock>();
            if (ore.isActive() || ore.suppressesForeignGen()) collectForeignBlocks(ore, blocks);
            ore.foreignBlocks = blocks;
        }
    }

    private static void collectForeignBlocks(Ore ore, List<ForeignOreBlock> blocks) {
        for (String blockId : ore.foreignBlockIds) {
            ForeignOreBlock resolved = ForeignOreBlock.resolve(blockId);
            if (resolved == null) {
                debug("Foreign ore block '%s' for %s is not installed; ignored.", blockId, ore.name);
                continue;
            }
            if (containsBlock(blocks, resolved)) continue;

            blocks.add(resolved);
            if (!containsBlock(ore.foreignBlocks, resolved)) {
                FMLLog.info(
                    "[FortuneOres] Foreign ore block '%s' found; it is now handled as %s ore.",
                    blockId,
                    ore.name);
            }
        }
    }

    private static boolean containsBlock(List<ForeignOreBlock> blocks, ForeignOreBlock wanted) {
        for (ForeignOreBlock existing : blocks) {
            if (existing.block == wanted.block && existing.meta == wanted.meta) return true;
        }
        return false;
    }

    /**
     * Resolves a "modid:name" registry id to a block (soft dependency); returns null if absent. Accepts a
     * comma-separated list of candidate ids and returns the first one that exists, so a single config value can cover
     * differently-named deepslate blocks across modpacks.
     */
    private static Block resolveBlock(String id) {
        if (id == null || id.isEmpty()) return null;
        for (String candidate : id.split(",")) {
            candidate = candidate.trim();
            int sep = candidate.indexOf(':');
            if (sep < 0) continue;
            String domain = candidate.substring(0, sep);
            String name = candidate.substring(sep + 1);
            Block block = GameRegistry.findBlock(domain, name);
            if (block != null) return block;
        }
        return null;
    }

    /** Re-resolves the configured deepslate host block after a configuration change. */
    public static void refreshDeepslateBlock() {
        deepslateBlock = resolveBlock(Config.deepslateBlockId);
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        if (itemChunk == null) return;

        // A mod may only have registered its ingots and gems in init, so the ores that found nothing get a second
        // chance before the smelting recipes, the drop tables and the icons are built on the answer.
        if (resolveMaterials() > 0) {
            addOreDicting();
            addBlockOreDicting();
            resolveForeignBlocks();
        }
        WorldGenOres.refreshOreCache();
        // The chunk names were built in pre-init, when every enabled ore still counted as having its material.
        itemChunk.createNames();
        verifyChunkOreDict();
        logMaterialSummary();

        addSmelting();
        // Builds the drop-swap tables that both the harvest event and the Block#getDrops mixin read. Here rather than
        // in init so they see the final materials; they also build themselves lazily, should anything manage to break
        // a block before this point.
        OreSwapper.build();
        // Late enough that every mod has registered its dusts, gems and machine recipes; see MachineCompat.
        MachineCompat.register();
        // Same reason, plus: Tinkers has to have registered its fluids and Thaumcraft its own aspects first.
        TinkersCompat.register();
        ThaumcraftCompat.register();
        debug(
            "Post-initialization finished: %d ores generating their own blocks, %d ore groups, deepslate ceiling %d.",
            countOres(true),
            oreGroupCount,
            Config.deepslateMaxY);
    }

    /** Late enough that Et Futurum Requiem has filled its deepslate table from the ore dictionary. */
    @EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        if (itemChunk != null) EtFuturumCompat.register();
    }

    /**
     * Works out which enabled ores this pack can actually use, and returns how many of them found their material only
     * now. Called twice - in init, where the answer decides what gets ore-dicted, and again in post-init to pick up
     * the mods that register their ingots and gems late. An ore never loses its material once found, so the second
     * pass can only add.
     */
    private int resolveMaterials() {
        if (!Config.requireRegisteredMaterial) return 0;

        int found = 0;
        for (Ore ore : oreStorage) {
            boolean present = ore.enabled && hasMaterial(ore);
            if (present && !ore.materialFound) found++;
            ore.materialFound = present;
        }
        return found;
    }

    /**
     * Whether the pack provides this ore's material at all: a vanilla ore always does, and every other ore does when
     * its chunk resolves to something - one of its explicit smelting targets, an ingot, a gem or a dust. That is
     * deliberately the same question {@link #resolveSmeltResult} answers, because a chunk that smelts into nothing is
     * a dead end no matter how it was obtained.
     */
    private static boolean hasMaterial(Ore ore) {
        if (ore.isVanilla) return ore.vanillaSmeltResult != null;

        return resolveSmeltResult(ore) != null;
    }

    /** One line saying what the pack ended up with, since "my ore is missing" is otherwise hard to explain. */
    private void logMaterialSummary() {
        StringBuilder dropped = new StringBuilder();
        int active = 0;
        int generating = 0;
        int off = 0;

        for (Ore ore : oreStorage) {
            if (!ore.enabled) {
                off++;
                continue;
            }
            if (!ore.materialFound) {
                if (dropped.length() > 0) dropped.append(", ");
                dropped.append(ore.name);
                continue;
            }
            active++;
            if (ore.generates()) generating++;
        }

        FMLLog.info(
            "[FortuneOres] %d ores active (%d generating their own block), %d switched off in the config, "
                + "%d dropped for lack of a material in this pack.",
            active,
            generating,
            off,
            oreStorage.size() - active - off);
        if (dropped.length() > 0) {
            FMLLog.info("[FortuneOres] No material in this pack, so nothing was registered for: %s.", dropped);
        }
    }

    /**
     * An ore without an ore-dictionary name would be invisible to every other mod (and to this mod's own suppressor).
     * Anything reported here is a missing addOreName in {@code setupOres()}.
     */
    private void warnAboutUnnamedOres() {
        for (Ore ore : oreStorage) {
            if (ore.isActive() && ore.oreNames.isEmpty()) {
                FMLLog.severe("[FortuneOres] Ore '%s' has no ore-dictionary name and stays untagged.", ore.name);
            }
        }
    }

    /**
     * Ore-dicts every enabled ore's chunk. Unconditional on purpose: a chunk is the ore's raw form whether or not some
     * other mod happens to provide the same material, and this mod generates the ore block itself, so a pack where
     * nothing else registers "oreCopper" still needs the copper chunk under that name. Nothing here waits on another
     * mod, so a pack's load order cannot leave a chunk untagged.
     */
    private void addOreDicting() {
        for (Ore ore : oreStorage) {
            registerChunkOreDict(ore);
        }
    }

    /**
     * The ore-dictionary prefix for a chunk: {@code ore*} while processing is enabled for single-drop ores, and a
     * neutral {@code raw*} tag when processing is off or a block can drop several chunks (so machines never treat one
     * chunk as a whole ore block, and raw chunks are never accepted as finished dust in crafting recipes).
     */
    public static String chunkOreDictPrefix(Ore ore) {
        return Config.allowProcessing && !ore.isMultiDrop() ? "ore" : "raw";
    }

    /**
     * Registers an enabled ore's chunk under every ore-dictionary name the ore owns, aliases included, so a chunk is
     * interchangeable with the ore it came from no matter which spelling a mod expects (oreAluminum/oreAluminium,
     * oreMithril/oreMythril). Multi-drop chunks and chunks with {@code AllowProcessing} off take neutral {@code raw*}
     * names instead, under exactly the same material names, so they still have to be smelted or processed. Idempotent
     * through {@link Ore#oreDicted}.
     */
    static void registerChunkOreDict(Ore ore) {
        if (ore.oreDicted) return;
        if (!ore.isActive() || itemChunk == null) return;
        ore.oreDicted = true;

        ItemStack chunk = new ItemStack(itemChunk, 1, ore.meta);
        String prefix = chunkOreDictPrefix(ore);
        for (String oreName : ore.oreNames) {
            String material = oreMaterial(oreName);
            if (material == null) continue;

            registerOreOnce(prefix + material, chunk);
        }
    }

    /**
     * The material inside an {@code "ore*"} entry, or null for the variants a chunk must not be registered under: the
     * legacy {@code oreNether*} and the {@code oreDense*} names both mean "this ore, but paying double", which a
     * machine reading them would hand out for free. Only the prefix is stripped - "ore" also occurs inside material
     * names (oreFluorite), so replacing every occurrence would mangle them.
     */
    static String oreMaterial(String oreName) {
        if (oreName == null || !oreName.startsWith("ore")) return null;
        if (oreName.startsWith("oreNether") || oreName.startsWith("oreDense")) return null;

        return oreName.substring("ore".length());
    }

    /**
     * Registers every generated ore <em>block</em> (all hosts: stone / deepslate / netherrack / end-stone, all group
     * metadata) into the ore dictionary under each of the ore's "oreX" names. {@link #addOreDicting()} only ore-dicts
     * the chunk <em>item</em>, which world-block scanners like Mekanism's Digital Miner cannot detect - they look up
     * the
     * block placed in the world. Every alias already collected in {@link Ore#oreNames} (e.g. oreMithril + oreMythril,
     * oreAluminum + oreAluminium) is used, so the block matches whichever spelling a scanning mod expects. The legacy
     * "oreNether*" variants are skipped, matching {@link #addOreDicting()}.
     *
     * <p>
     * The deepslate variant is registered under {@code oreDeepslate*} on top of the plain {@code ore*} name, which is
     * how Et Futurum Requiem names its own deepslate ores - a modpack recipe or scanner written against those names
     * therefore matches this mod's deepslate ores too.
     */
    private void addBlockOreDicting() {
        for (Ore ore : oreStorage) {
            if (!ore.isActive()) continue;
            // Reported once by warnAboutUnnamedOres; this method runs again when a material turns up late.
            if (ore.oreNames.isEmpty()) continue;

            int offset = ore.meta % BlockFortuneOre.GROUP_SIZE;
            for (String oreName : ore.oreNames) {
                if (OreNames.isNetherVariant(oreName)) continue;
                for (OreHost host : OreHost.values()) {
                    if (!ore.usesHost(host)) continue;
                    Block block = host.blockFor(ore);
                    if (block == null) continue;

                    registerOreOnce(oreName, new ItemStack(block, 1, offset));
                    if (host == OreHost.DEEPSLATE) {
                        registerOreOnce(OreNames.deepslateVariant(oreName), new ItemStack(block, 1, offset));
                    }
                }
            }
        }
    }

    /**
     * Registers {@code stack} under an ore-dictionary name unless that exact item and metadata is already registered
     * there. Forge's own {@code registerOre} does not deduplicate, and one name is reached from several places - the
     * chunk in {@link #addOreDicting()}, the four host blocks in {@link #addBlockOreDicting()}, and any of the aliases
     * two ores may share - so without this an item can end up listed twice under the same name.
     */
    private static void registerOreOnce(String oreName, ItemStack stack) {
        if (isRegistered(oreName, stack)) return;

        OreDictionary.registerOre(oreName, stack);
    }

    /** Whether this exact item and metadata is already listed under {@code oreName}. */
    private static boolean isRegistered(String oreName, ItemStack stack) {
        if (!OreDictionary.doesOreNameExist(oreName)) return false;
        for (ItemStack existing : OreDictionary.getOres(oreName)) {
            if (existing == null) continue;
            if (existing.getItem() == stack.getItem() && existing.getItemDamage() == stack.getItemDamage()) return true;
        }
        return false;
    }

    /**
     * Checks that every enabled ore's chunk really ended up under the ore-dictionary names it is supposed to carry.
     * Those names are the only thing another mod can recognise a chunk by, so a missing one silently makes the material
     * unusable in every recipe, machine and scanner in the pack - worth a loud line in the log rather than a bug report
     * about a chunk "no machine accepts". Anything reported here is either an ore left without a name in
     * {@code setupOres()} or an ore-dictionary entry a later mod replaced.
     */
    private void verifyChunkOreDict() {
        int chunks = 0;
        int names = 0;

        for (Ore ore : oreStorage) {
            if (!ore.isActive()) continue;

            String prefix = chunkOreDictPrefix(ore);
            boolean tagged = false;
            for (String oreName : ore.oreNames) {
                String material = oreMaterial(oreName);
                if (material == null) continue;

                if (isRegistered(prefix + material, new ItemStack(itemChunk, 1, ore.meta))) {
                    tagged = true;
                    names++;
                } else {
                    FMLLog.severe(
                        "[FortuneOres] The %s chunk is missing its '%s' ore dictionary entry.",
                        ore.name,
                        prefix + material);
                }
            }

            if (tagged) {
                chunks++;
            } else {
                FMLLog.severe(
                    "[FortuneOres] The %s chunk carries no ore dictionary name - no other mod can recognise it.",
                    ore.name);
            }
        }

        FMLLog.info("[FortuneOres] %d ore chunks registered under %d ore/raw dictionary names.", chunks, names);
    }

    /**
     * Smelting output priority: a chunk becomes an ingot when the modpack has one, otherwise a gem, and only a dust
     * when it has neither. So iron yields an ingot, emerald yields a gem, and an ore that is neither smeltable nor
     * cuttable still yields its dust.
     */
    private static final String[] SMELT_PREFIXES = { "ingot", "gem", "dust" };

    /**
     * Resolves what a chunk/ore of the given ore should smelt into: a fixed vanilla item, otherwise the first match
     * among the ore's explicit smelting targets, and finally its name (and aliases) run through
     * {@link #SMELT_PREFIXES}. Always returns a copy so callers can freely set the stack size.
     */
    public static ItemStack resolveSmeltResult(Ore ore) {
        if (ore.isVanilla) {
            return ore.vanillaSmeltResult != null ? ore.vanillaSmeltResult.copy() : null;
        }

        // Explicit targets (Cinnabar -> quicksilver, CertusQuartz -> crystalCertusQuartz) win over anything derived
        // from the ore's own name.
        for (String smeltName : ore.smeltNames) {
            ItemStack match = firstOreDictItem(smeltName);
            if (match != null) return match;
        }

        for (String prefix : SMELT_PREFIXES) {
            for (String base : ore.smeltBases) {
                ItemStack match = firstOreDictItem(prefix + base);
                if (match != null) return match;
            }
        }
        return null;
    }

    /**
     * The first usable item registered under an ore-dictionary name, as a copy, or null when there is none. This mod's
     * own chunks are skipped: a chunk that smelts into a chunk is not a recipe.
     */
    public static ItemStack firstOreDictItem(String oreName) {
        if (oreName == null || !OreDictionary.doesOreNameExist(oreName)) return null;
        for (ItemStack stack : OreDictionary.getOres(oreName)) {
            if (stack == null || stack.getItem() == null) continue;
            if (stack.getItem() == itemChunk) continue;

            ItemStack result = stack.copy();
            // A wildcard registration means "any variant"; a furnace output has to name one, so take the first.
            if (result.getItemDamage() == OreDictionary.WILDCARD_VALUE) result.setItemDamage(0);
            return result;
        }
        return null;
    }

    private void addSmelting() {
        for (Ore ore : oreStorage) {
            if (!ore.isActive()) continue;

            ItemStack result = resolveSmeltResult(ore);
            if (result == null) continue;
            int smeltCount = Math.max(1, ore.smeltCount);

            ItemStack chunkResult = result.copy();
            chunkResult.stackSize = smeltCount;
            ItemStack chunk = new ItemStack(itemChunk, 1, ore.meta);
            GameRegistry.addSmelting(chunk, chunkResult, ore.xpSmelt);

            // Silk-touched ore blocks smelt straight into the same result as one chunk.
            int offset = ore.meta % BlockFortuneOre.GROUP_SIZE;
            for (OreHost host : OreHost.values()) {
                if (!ore.usesHost(host)) continue;
                Block block = host.blockFor(ore);
                if (block == null) continue;

                ItemStack blockResult = result.copy();
                blockResult.stackSize = smeltCount;
                GameRegistry.addSmelting(new ItemStack(block, 1, offset), blockResult, ore.xpSmelt);
            }
        }
    }
}
