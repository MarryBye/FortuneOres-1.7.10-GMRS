package com.marrybye.fortuneores.common.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.ore.BlockFortuneOre;
import com.marrybye.fortuneores.common.ore.HostRock;
import com.marrybye.fortuneores.common.ore.Ore;
import com.marrybye.fortuneores.common.ore.OreLooks;
import com.marrybye.fortuneores.common.world.BiomeFilter;
import com.marrybye.fortuneores.common.world.OreGenSuppressor;
import com.marrybye.fortuneores.common.world.OreSwapper;
import com.marrybye.fortuneores.common.world.WorldGenOres;

import cpw.mods.fml.common.FMLLog;

/**
 * Reads the config file into the ore catalogue.
 *
 * <p>
 * Out of the box foreign ores generate as this mod's blocks ({@code GenMode = REPLACE}). Metals and most minerals drop
 * raw ore ({@code EnableRawOre}); gems, coal, redstone, quartz and the like drop their finished item, as in vanilla.
 * That default is only as broad as it looks because it is paired with {@code RequireRegisteredMaterial}: an ore whose
 * material nothing in the pack provides is dropped entirely, so "every ore on" really means "every ore the pack can do
 * something with".
 */
public class Config {

    public static final String CATEGORY_GENERAL = "AAAGeneral";
    public static final String KEY_ALLOW_PROCESSING = "AllowProcessing";
    public static final String KEY_REQUIRE_REGISTERED_MATERIAL = "RequireRegisteredMaterial";
    public static final String KEY_STRICT_ORE_GEN_SUPPRESSION = "StrictOreGenSuppression";
    public static final String KEY_RAW_ORE_FOR_ALL = "RawOreForAll";
    public static final String KEY_VEIN_TYPE = "VeinType";
    public static final String KEY_GREG_VEIN_SPACING = "GregVeinSpacing";
    public static final String KEY_GREG_VEIN_CHANCE = "GregVeinChance";
    public static final String KEY_HOST_ROCKS = "HostRocks";
    public static final String KEY_TECH_MOD_INTEGRATION = "TechModIntegration";
    public static final String KEY_MACHINE_OUTPUT_MULTIPLIER = "MachineOutputMultiplier";
    public static final String KEY_TINKERS_INTEGRATION = "TinkersSmelteryIntegration";
    public static final String KEY_THAUMCRAFT_INTEGRATION = "ThaumcraftAspectIntegration";
    public static final String KEY_ORE_DICT_TOOLTIPS = "OreDictionaryTooltips";
    public static final String KEY_DEBUG_LOGGING = "DebugLogging";
    public static final String KEY_FOREIGN_ORE_BLOCKS = "ForeignOreBlocks";

    public static final String KEY_ENABLE_RAW_ORE = "EnableRawOre";
    public static final String KEY_DROP_FINISHED_ITEM = "DropFinishedItem";
    public static final String KEY_GEN_MODE = "GenMode";
    public static final String LEGACY_KEY_ENABLE_ORE_GEN = "EnableOreGen";
    public static final String KEY_ENABLE_FORTUNE = "EnableFortune";
    public static final String KEY_MAX_DROP_WITH_FORTUNE = "MaxDropWithFortune";
    public static final String KEY_ENABLE_XP_DROP = "EnableXpDrop";
    public static final String KEY_XP_DROP_MIN = "XpDropMin";
    public static final String KEY_XP_DROP_MAX = "XpDropMax";
    public static final String KEY_BASE_DROP = "BaseDrop";
    public static final String KEY_BASE_DROP_MAX = "BaseDropMax";
    public static final String KEY_SMELT_COUNT = "SmeltCount";
    public static final String KEY_ORE_MIN_Y = "OreMinY";
    public static final String KEY_ORE_MAX_Y = "OreMaxY";
    public static final String KEY_ORE_VEIN_SIZE = "OreVeinSize";
    public static final String KEY_ORE_VEINS_PER_CHUNK = "OreVeinsPerChunk";
    public static final String KEY_ORE_VEIN_CHANCE = "OreVeinChance";
    public static final String KEY_ORE_HARVEST_LEVEL = "OreHarvestLevel";
    public static final String KEY_SPAWN_OVERWORLD = "SpawnInOverworld";
    public static final String KEY_SPAWN_NETHER = "SpawnInNether";
    public static final String KEY_SPAWN_END = "SpawnInEnd";
    public static final String KEY_DIMENSION_IDS = "DimensionIds";
    public static final String KEY_NETHER_MIN_Y = "NetherMinY";
    public static final String KEY_NETHER_MAX_Y = "NetherMaxY";
    public static final String KEY_END_MIN_Y = "EndMinY";
    public static final String KEY_END_MAX_Y = "EndMaxY";
    public static final String KEY_BIOMES = "Biomes";
    public static final String KEY_ORE_VEIN_TYPE = "OreVeinType";
    public static final String KEY_GREG_VEIN_WEIGHT = "GregVeinWeight";
    public static final String KEY_GREG_VEIN_SIZE = "GregVeinSize";
    public static final String KEY_GREG_VEIN_DENSITY = "GregVeinDensity";
    public static final String KEY_GREG_MIN_Y = "GregMinY";
    public static final String KEY_GREG_MAX_Y = "GregMaxY";
    public static final String KEY_TEXTURE_PATTERN = "TexturePattern";
    public static final String KEY_RAW_TEXTURE_PATTERN = "RawTexturePattern";
    public static final String KEY_TEXTURE_COLOR = "TextureColor";
    public static final String KEY_TEXTURE_ANIMATION = "TextureAnimation";

    /** Placeholder for an unused rock number: a list in a config file cannot hold an empty line. */
    public static final String NO_ROCK = "-";
    private static final String[] DEFAULT_HOST_ROCKS = { "minecraft:stone", "etfuturum:deepslate",
        "minecraft:netherrack", "minecraft:end_stone", "etfuturum:stone:1", "etfuturum:stone:3", "etfuturum:stone:5",
        "etfuturum:tuff", "etfuturum:blackstone", "etfuturum:basalt", "etfuturum:calcite, oceansandcaves:calcite",
        "etfuturum:dripstone_block, oceansandcaves:dripstone_block", "oceansandcaves:red_dripstone_block",
        "oceansandcaves:scorched_stone", "oceansandcaves:sulfur", "oceansandcaves:cinnabar" };

    private static final int MAX_FORTUNE_CAP = 4096;
    private static final int MAX_XP_DROP = 255;

    private static Configuration configuration;

    public static boolean allowProcessing;
    public static boolean requireRegisteredMaterial;
    public static boolean strictOreGenSuppression;
    /** Mode of the ores set to DEFAULT; never DEFAULT itself. */
    public static OreGenMode genMode = OreGenMode.REPLACE;
    public static boolean rawOreForAll;
    public static VeinType veinType = VeinType.VANILLA;
    public static int gregVeinSpacing = 3;
    public static int gregVeinChance = 100;
    /** Rocks an ore block can imitate, see {@link HostRock}; the position is the rock's number. */
    public static String[] hostRocks = DEFAULT_HOST_ROCKS;
    public static boolean techModIntegration;
    public static int machineOutputMultiplier;
    public static boolean tinkersIntegration;
    public static boolean thaumcraftIntegration;
    public static boolean oreDictTooltips;
    public static boolean debugLogging = false;

    public Config(Configuration config) {
        configuration = config;
        config.load();

        Config.allowProcessing = config.get(CATEGORY_GENERAL, KEY_ALLOW_PROCESSING, true)
            .getBoolean(true);

        Config.requireRegisteredMaterial = config.get(
            CATEGORY_GENERAL,
            KEY_REQUIRE_REGISTERED_MATERIAL,
            true,
            "Drop an ore entirely unless the pack provides its material - an ingot, gem, dust or the ore's own smelting "
                + "target somewhere in the ore dictionary. Such an ore gets no chunk name, no icon, no ore dictionary "
                + "entry, no recipe, no creative tab entry and no world generation, and mining another mod's ore of "
                + "that type is left alone: a chunk that cannot be smelted into anything is a dead end, and handing "
                + "one out in place of a working ore drop would break the mod that ore came from. This is what keeps "
                + "'every ore enabled' cheap - a plain Forge pack ends up with the vanilla materials and nothing else. "
                + "Turn off only if you want the chunks of materials your pack does not have.")
            .getBoolean(true);

        // ---- World generation master switches ----------------------------------------------------------------------
        // Foreign ore generation is controlled per ore by GenMode: CUSTOM generates this mod's block and suppresses
        // the matching foreign ore type, DISABLED only suppresses foreign generation, and VANILLA leaves it alone.
        Config.strictOreGenSuppression = config.get(
            CATEGORY_GENERAL,
            KEY_STRICT_ORE_GEN_SUPPRESSION,
            true,
            "Also deny foreign ore blocks at placement level while a chunk generates, for every ore whose foreign "
                + "generation is suppressed (CUSTOM or DISABLED). The ore-gen event only reaches generators that fire "
                + "it; this catches the rest - vanilla emerald (placed straight from the hills biome) and mods that run "
                + "their own world generator. Only applies during world generation and only where the ore would replace "
                + "an existing natural host block, so placing an ore block by hand and ore inside generated structures "
                + "are left alone. Turn off to fall back to event-only suppression.")
            .getBoolean(true);
        Config.genMode = parseEnum(
            config.get(
                CATEGORY_GENERAL,
                KEY_GEN_MODE,
                OreGenMode.REPLACE.name(),
                "World generation of every ore whose own GenMode is DEFAULT. CUSTOM: this mod's veins instead of the "
                    + "ores of Minecraft and other mods. REPLACE: those ores keep generating by their own rules, in the "
                    + "same places and amounts, but as this mod's blocks. VANILLA: leave them alone. DISABLED: no ore.")
                .getString(),
            OreGenMode.REPLACE,
            KEY_GEN_MODE);
        if (Config.genMode == OreGenMode.DEFAULT) Config.genMode = OreGenMode.REPLACE;
        Config.rawOreForAll = config
            .get(
                CATEGORY_GENERAL,
                KEY_RAW_ORE_FOR_ALL,
                false,
                "Turn raw ore on for every ore at once. Off, each ore follows its own EnableRawOre.")
            .getBoolean(false);
        Config.veinType = parseEnum(
            config.get(
                CATEGORY_GENERAL,
                KEY_VEIN_TYPE,
                VeinType.VANILLA.name(),
                "Vein shape of the ores generated by this mod. VANILLA: small veins, several per chunk, like the "
                    + "game's own ores. GREG: huge but rare flat veins in the style of GregTech, seven blocks thick "
                    + "and up to several chunks wide, each made of a single ore. OreVeinType overrides this per ore.")
                .getString(),
            VeinType.VANILLA,
            KEY_VEIN_TYPE);
        Config.gregVeinSpacing = clamp(
            config.get(
                CATEGORY_GENERAL,
                KEY_GREG_VEIN_SPACING,
                3,
                "GREG veins: distance between neighbouring veins in chunks (1-32). 3 is GregTech's own grid: one vein "
                    + "in every 3x3 chunks. Raise it to make veins rarer.")
                .getInt(),
            1,
            32);
        Config.gregVeinChance = clampPercent(
            config
                .get(
                    CATEGORY_GENERAL,
                    KEY_GREG_VEIN_CHANCE,
                    100,
                    "GREG veins: percent chance that a cell of that grid holds a vein at all (1-100).")
                .getInt());
        Config.hostRocks = normalizeRocks(
            config.get(
                CATEGORY_GENERAL,
                KEY_HOST_ROCKS,
                DEFAULT_HOST_ROCKS,
                "Rocks an ore block can sit in, one 'modid:name' or 'modid:name:meta' per line, " + HostRock.MAX_ROCKS
                    + " at most. An ore generated in one of them shows that rock's own texture behind its pattern. "
                    + "Several blocks on one line, separated by commas, share a number: the same rock from different "
                    + "mods. Rocks of missing mods are ignored. A mined ore block always "
                    + "shows the first rock, so that ore from different rocks stacks. The position in the list is saved in the world with "
                    + "every ore block, so add new rocks at the end and put '-' in place of a removed one. More than "
                    + HostRock.PAGE_SIZE
                    + " lines need a second block id for every ore.")
                .getStringList());

        // ---- Tech mod ore processing -------------------------------------------------------------------------------
        Config.techModIntegration = config.get(
            CATEGORY_GENERAL,
            KEY_TECH_MOD_INTEGRATION,
            true,
            "Register the ore chunks and the ore blocks in the ore-processing machines of every supported tech mod "
                + "that is installed: Mekanism's Enrichment Chamber, Thermal Expansion's Pulverizer, IC2's Macerator "
                + "and Immersive Engineering's Crusher. Those mods only build ore recipes for a hard-coded list of "
                + "materials of their own, so without this only a handful of ores (iron, gold, copper, ...) can be "
                + "doubled and the rest are furnace-only. A machine that can be asked is never given a recipe for an "
                + "input it already handles; Mekanism cannot be asked, but keys its recipes by input and so ends up "
                + "with exactly one either way. Turn off to leave every machine as its own mod set it up.")
            .getBoolean(true);
        Config.machineOutputMultiplier = clampMultiplier(
            config.get(
                CATEGORY_GENERAL,
                KEY_MACHINE_OUTPUT_MULTIPLIER,
                2,
                "How many outputs one ore chunk is worth in those machines (1-64). 2 is the ore doubling all of them "
                    + "are built around; 1 turns the machines into an alternative to the furnace rather than a "
                    + "profit. An ore block (silk touch) pays this times its BaseDrop, so processing the chunks a "
                    + "mined block drops is never worse than processing the block - that route still gets Fortune.")
                .getInt());
        Config.tinkersIntegration = config.get(
            CATEGORY_GENERAL,
            KEY_TINKERS_INTEGRATION,
            true,
            "Let the ore chunks and the ore blocks melt in Tinkers' Construct's smeltery, into the molten fluid of "
                + "their own material. Tinkers only sets melting up for its own material list, so without this every "
                + "chunk outside iron/gold/copper/tin/... is not a smeltery input at all. The fluid is whatever the "
                + "pack registered for the material (iron.molten, molten.iron, ...), the melting point is the one "
                + "Tinkers itself uses for it, and an input Tinkers already melts is left untouched. A chunk is worth "
                + "MachineOutputMultiplier times what its smelted item melts into, an ore block that times its "
                + "BaseDrop. Materials with no "
                + "molten form in the pack (most gems) are simply skipped. Has no effect without Tinkers' Construct.")
            .getBoolean(true);
        Config.thaumcraftIntegration = config.get(
            CATEGORY_GENERAL,
            KEY_THAUMCRAFT_INTEGRATION,
            true,
            "Give the ore chunks and the ore blocks Thaumcraft aspects, so they can be scanned, put into a crucible "
                + "and spent on an infusion like any other ore. Thaumcraft works aspects out from an item's crafting "
                + "recipe and a chunk has none, so without this a chunk is aspect-less no matter what it is made of. "
                + "The aspects are those of what the chunk smelts into plus terra for the rock, falling back to "
                + "metallum/vitreus for a material Thaumcraft does not know. Has no effect without Thaumcraft.")
            .getBoolean(true);
        Config.oreDictTooltips = config.get(
            CATEGORY_GENERAL,
            KEY_ORE_DICT_TOOLTIPS,
            false,
            "Add an item's ore dictionary names to its advanced tooltip (F3+H). This is a debugging aid and it applies "
                + "to every item in the pack, not only this mod's, which is why it is off by default - NEI and most "
                + "inspection mods already show the same information on request. Turn on to see at a glance which "
                + "names an ore chunk carries.")
            .getBoolean(false);
        Config.debugLogging = config
            .get(CATEGORY_GENERAL, KEY_DEBUG_LOGGING, false, "Write diagnostic messages to the log (off by default).")
            .getBoolean(false);

        FortuneOres.debug(
            "General config: allowProcessing=%s, requireRegisteredMaterial=%s, strictOreGenSuppression=%s, "
                + "genMode=%s, rawOreForAll=%s, veinType=%s, gregVeinSpacing=%d, gregVeinChance=%d, techModIntegration=%s, machineOutputMultiplier=%d, "
                + "tinkersIntegration=%s, thaumcraftIntegration=%s, oreDictTooltips=%s, debugLogging=%s.",
            Config.allowProcessing,
            Config.requireRegisteredMaterial,
            Config.strictOreGenSuppression,
            Config.genMode,
            Config.rawOreForAll,
            Config.veinType,
            Config.gregVeinSpacing,
            Config.gregVeinChance,
            Config.techModIntegration,
            Config.machineOutputMultiplier,
            Config.tinkersIntegration,
            Config.thaumcraftIntegration,
            Config.oreDictTooltips,
            Config.debugLogging);

        readForeignOreBlocks(config);

        // Every ore's drop/smelt AND world-gen settings live together in its own config category (the ore name).
        // Forge lower-cases category names unless case-sensitive categories are enabled, while getCategory() itself
        // looks names up verbatim, so every direct category lookup has to lower-case first.
        for (Ore ore : FortuneOres.oreStorage) {
            String cat = ore.name.toLowerCase(Locale.ROOT);
            // Two independent settings decide how this ore is handled:
            // - EnableRawOre: mining a matching ore block (this mod's, vanilla, or another mod's) drops this mod's
            // chunk. Turn this on to keep foreign ores in the world but harvest chunks from them.
            // - GenMode: where this ore comes from, see OreGenMode.
            ore.enableRawOre = config.get(
                cat,
                KEY_ENABLE_RAW_ORE,
                ore.enableRawOre,
                "Turn a mined " + ore.name
                    + " ore block (this mod's, vanilla, or from another mod) into this mod's chunk. Enable to keep "
                    + "other mods' ores in the world while still harvesting chunks from them. With this off, "
                    + "GenMode VANILLA or DISABLED the ore leaves the game entirely: its chunk gets no ore dictionary "
                    + "entry, no smelting recipe, no machine recipe, no icon and no place in the creative tab.")
                .getBoolean(ore.enableRawOre);
            ore.dropFinishedItem = config.get(
                cat,
                KEY_DROP_FINISHED_ITEM,
                ore.dropFinishedItem,
                "With EnableRawOre off, drop the finished gem, crystal or dust from this mod's " + ore.name
                    + " ore block, the way vanilla diamond and coal ore do. Off, the block drops itself, the way iron "
                    + "ore does.")
                .getBoolean(ore.dropFinishedItem);
            ConfigCategory oreCategory = config.getCategory(cat);
            if (oreCategory.containsKey(KEY_GEN_MODE)) {
                String modeName = config.get(cat, KEY_GEN_MODE, OreGenMode.DEFAULT.name(), genModeComment(ore))
                    .getString();
                ore.genMode = parseEnum(modeName, OreGenMode.DEFAULT, ore.name + " " + KEY_GEN_MODE);
                oreCategory.remove(LEGACY_KEY_ENABLE_ORE_GEN);
            } else {
                if (oreCategory.containsKey(LEGACY_KEY_ENABLE_ORE_GEN)) {
                    ore.genMode = oreCategory.get(LEGACY_KEY_ENABLE_ORE_GEN)
                        .getBoolean(false) ? OreGenMode.CUSTOM : OreGenMode.VANILLA;
                }
                config.get(cat, KEY_GEN_MODE, ore.genMode.name(), genModeComment(ore))
                    .set(ore.genMode.name());
                oreCategory.remove(LEGACY_KEY_ENABLE_ORE_GEN);
            }
            ore.refreshEnabled();
            // BaseDrop is the minimum chunk drop; BaseDropMax adds an upper bound for a random range (e.g. 4-8 for
            // redstone/lapis). SmeltCount multiplies the furnace output per chunk. Defaults come from setupOres().
            ore.dropCount = clamp(
                config.get(cat, KEY_BASE_DROP, ore.dropCount)
                    .getInt(),
                0,
                64);
            // Never below BaseDrop: the drop roll is a uniform range, and an inverted one would silently pay out the
            // minimum for ever.
            ore.dropCountMax = Math.max(
                ore.dropCount,
                clamp(
                    config.get(cat, KEY_BASE_DROP_MAX, Math.max(ore.dropCount, ore.dropCountMax))
                        .getInt(),
                    0,
                    64));
            ore.enableFortune = config
                .get(
                    cat,
                    KEY_ENABLE_FORTUNE,
                    true,
                    "Apply the Fortune enchantment to " + ore.name
                        + " chunk drops. Leave off for a fixed drop that ignores Fortune.")
                .getBoolean(true);
            ore.maxDropWithFortune = clamp(
                config
                    .get(
                        cat,
                        KEY_MAX_DROP_WITH_FORTUNE,
                        ore.maxDropWithFortune,
                        "Maximum " + ore.name
                            + " chunks dropped with Fortune; 0 means no cap. Only applies when EnableFortune is on.")
                    .getInt(),
                0,
                MAX_FORTUNE_CAP);
            ore.enableXpDrop = config.get(
                cat,
                KEY_ENABLE_XP_DROP,
                true,
                "Drop mining experience when a player mines " + ore.name
                    + " ore. Works for this mod's ore blocks and for matching vanilla or modded ore blocks. Leave off "
                    + "to drop no experience.")
                .getBoolean(true);
            int xpMin = clamp(
                config
                    .get(
                        cat,
                        KEY_XP_DROP_MIN,
                        ore.xpDropMin,
                        "Minimum " + ore.name
                            + " experience dropped when the ore block is mined; 0 allows no experience.")
                    .getInt(),
                0,
                MAX_XP_DROP);
            int xpMax = clamp(
                config
                    .get(
                        cat,
                        KEY_XP_DROP_MAX,
                        Math.max(ore.xpDropMin, ore.xpDropMax),
                        "Maximum " + ore.name
                            + " experience dropped when the ore block is mined. Equal to XpDropMin for a fixed amount.")
                    .getInt(),
                0,
                MAX_XP_DROP);
            ore.xpDropMin = xpMin;
            ore.xpDropMax = Math.max(xpMin, xpMax);
            // A furnace recipe has to hand out at least one item, or there is no recipe.
            ore.smeltCount = clamp(
                config.get(cat, KEY_SMELT_COUNT, ore.smeltCount)
                    .getInt(),
                1,
                64);

            // World generation shape. These knobs only matter when GenMode is CUSTOM. Defaults are seeded per rarity
            // (see OreCatalog.OreRarity) and can all be overridden here.
            ore.minY = clampHeight(
                config.get(cat, KEY_ORE_MIN_Y, ore.minY)
                    .getInt());
            ore.maxY = Math.max(
                ore.minY,
                clampHeight(
                    config.get(cat, KEY_ORE_MAX_Y, ore.maxY)
                        .getInt()));
            // The vein shape divides by this, so zero would place a vein of NaN-sized nothing.
            ore.veinSize = clamp(
                config.get(
                    cat,
                    KEY_ORE_VEIN_SIZE,
                    ore.veinSize,
                    "Upper bound on one " + ore.name
                        + " vein. It feeds the same ellipsoid vanilla uses, so it is a bound rather than an exact count: "
                        + "12 lands roughly 6-12 blocks, 6 lands 3-6 and 3 lands 1-2.")
                    .getInt(),
                1,
                64);
            ore.veinsPerChunk = clamp(
                config.get(cat, KEY_ORE_VEINS_PER_CHUNK, ore.veinsPerChunk, "Vein attempts per chunk.")
                    .getInt(),
                0,
                64);
            ore.veinChance = clampPercent(
                config.get(
                    cat,
                    KEY_ORE_VEIN_CHANCE,
                    ore.veinChance,
                    "Percent chance that each attempt actually places a vein (1-100). This is how a rare ore stays rare "
                        + "without turning OreVeinsPerChunk down to zero: 25 with one attempt per chunk is a vein about "
                        + "every fourth chunk.")
                    .getInt());
            ore.harvestLevel = clamp(
                config.get(
                    cat,
                    KEY_ORE_HARVEST_LEVEL,
                    ore.harvestLevel,
                    "Pickaxe tier needed to harvest the generated " + ore.name
                        + " ore block: 0 = wooden/golden, 1 = stone, 2 = iron, 3 = diamond. Mods that show a harvest "
                        + "level in a tooltip (WAILA) may number the tiers from 1, in which case the value shown there is "
                        + "this one plus one.")
                    .getInt(),
                0,
                3);
            // Per-dimension toggles. The Overworld one also governs modded stone dimensions.
            ore.spawnOverworld = config
                .get(
                    cat,
                    KEY_SPAWN_OVERWORLD,
                    ore.spawnOverworld,
                    "Generate " + ore.name + " ore in the Overworld and in modded stone dimensions.")
                .getBoolean(ore.spawnOverworld);
            ore.spawnNether = config
                .get(cat, KEY_SPAWN_NETHER, ore.spawnNether, "Generate " + ore.name + " ore in the Nether.")
                .getBoolean(ore.spawnNether);
            ore.spawnEnd = config.get(cat, KEY_SPAWN_END, ore.spawnEnd, "Generate " + ore.name + " ore in the End.")
                .getBoolean(ore.spawnEnd);
            ore.dimensionIds = config.get(
                cat,
                KEY_DIMENSION_IDS,
                ore.dimensionIds,
                "Exact dimension ids " + ore.name
                    + " ore may generate in (0 = Overworld, -1 = Nether, 1 = End, anything else = a modded dimension). "
                    + "Leave empty to use the three SpawnIn* switches instead, which is what covers 'every modded "
                    + "stone dimension' with one toggle; a non-empty list is an exact whitelist and overrides them.")
                .getIntList();
            // Height overrides for the Nether and the End, which are solid 128-block masses rather than a thin
            // overworld crust; -1 keeps OreMinY/OreMaxY.
            ore.netherMinY = clamp(
                config.get(cat, KEY_NETHER_MIN_Y, ore.netherMinY, "Nether-only OreMinY override; -1 uses OreMinY.")
                    .getInt(),
                -1,
                255);
            ore.netherMaxY = clamp(
                config.get(cat, KEY_NETHER_MAX_Y, ore.netherMaxY, "Nether-only OreMaxY override; -1 uses OreMaxY.")
                    .getInt(),
                -1,
                255);
            if (ore.netherMinY >= 0 && ore.netherMaxY >= 0 && ore.netherMaxY < ore.netherMinY) {
                ore.netherMaxY = ore.netherMinY;
            }
            ore.endMinY = clamp(
                config.get(cat, KEY_END_MIN_Y, ore.endMinY, "End-only OreMinY override; -1 uses OreMinY.")
                    .getInt(),
                -1,
                255);
            ore.endMaxY = clamp(
                config.get(cat, KEY_END_MAX_Y, ore.endMaxY, "End-only OreMaxY override; -1 uses OreMaxY.")
                    .getInt(),
                -1,
                255);
            if (ore.endMinY >= 0 && ore.endMaxY >= 0 && ore.endMaxY < ore.endMinY) {
                ore.endMaxY = ore.endMinY;
            }
            readGregVein(config, cat, ore);
            readLook(config, cat, ore);
            // Biome restriction. Note that suppression of the foreign ore this one replaces is not biome-restricted -
            // GenMode CUSTOM/DISABLED replaces that ore everywhere, so narrowing the biomes down makes the ore
            // genuinely scarcer.
            ore.biomeRules = config.get(
                cat,
                KEY_BIOMES,
                ore.biomeRules,
                "Biomes " + ore.name
                    + " ore may generate in, one rule per line; empty means every biome. A rule is a Forge biome type "
                    + "('type:MOUNTAIN', which also covers modded biomes tagged with it), a biome name ('Extreme "
                    + "Hills', matched ignoring case/spaces/underscores) or a raw id ('id:35'). Prefix a rule with '!' "
                    + "to exclude instead, e.g. '!type:OCEAN'; exclusions win over inclusions, and a list of only "
                    + "exclusions means everywhere but those. Types available in 1.7.10: HOT, COLD, SPARSE, DENSE, WET, "
                    + "DRY, SAVANNA, CONIFEROUS, JUNGLE, SPOOKY, DEAD, LUSH, NETHER, END, MUSHROOM, MAGICAL, OCEAN, "
                    + "RIVER, WATER, MESA, FOREST, PLAINS, MOUNTAIN, HILLS, SWAMP, SANDY, SNOWY, WASTELAND, BEACH.")
                .getStringList();
            ore.biomes = BiomeFilter.parse(ore.name, ore.biomeRules);
            FortuneOres.debug(
                "Ore config %s: raw=%s, genMode=%s, enabled=%s, drops=%d-%d, fortune=%s/%d, xp=%s/%d-%d, smeltCount=%d, "
                    + "veinSize=%d, veinsPerChunk=%d, veinChance=%d, height=%d-%d, harvestLevel=%d, "
                    + "spawn=%s/%s/%s, dimensionIds=%s, netherHeight=%d-%d, endHeight=%d-%d, biomes=%s.",
                ore.name,
                ore.enableRawOre,
                ore.genMode,
                ore.enabled,
                ore.dropCount,
                ore.dropCountMax,
                ore.enableFortune,
                ore.maxDropWithFortune,
                ore.enableXpDrop,
                ore.xpDropMin,
                ore.xpDropMax,
                ore.smeltCount,
                ore.veinSize,
                ore.veinsPerChunk,
                ore.veinChance,
                ore.minY,
                ore.maxY,
                ore.harvestLevel,
                ore.spawnOverworld,
                ore.spawnNether,
                ore.spawnEnd,
                Arrays.toString(ore.dimensionIds),
                ore.netherMinY,
                ore.netherMaxY,
                ore.endMinY,
                ore.endMaxY,
                Arrays.toString(ore.biomeRules));
        }

        if (config.hasChanged()) {
            config.save();
        }
    }

    private static void readGregVein(Configuration config, String cat, Ore ore) {
        ore.veinType = parseEnum(
            config
                .get(
                    cat,
                    KEY_ORE_VEIN_TYPE,
                    ore.veinType.name(),
                    "Vein shape of " + ore.name + ": DEFAULT (the general VeinType), VANILLA or GREG.")
                .getString(),
            ore.veinType,
            ore.name + " " + KEY_ORE_VEIN_TYPE);
        ore.gregVeinWeight = clamp(
            config
                .get(
                    cat,
                    KEY_GREG_VEIN_WEIGHT,
                    ore.gregVeinWeight,
                    "GREG veins: how often a vein is " + ore.name
                        + " compared with the other ores; twice the weight is twice as many veins, 0 is none.")
                .getInt(),
            0,
            1000);
        ore.gregVeinSize = clamp(
            config
                .get(
                    cat,
                    KEY_GREG_VEIN_SIZE,
                    ore.gregVeinSize,
                    "GREG veins: how many blocks the vein may reach past its middle chunk on each side.")
                .getInt(),
            1,
            64);
        ore.gregVeinDensity = clamp(
            config.get(
                cat,
                KEY_GREG_VEIN_DENSITY,
                ore.gregVeinDensity,
                "GREG veins: how tightly the vein is packed with ore; 1 is sparse, 5 is nearly solid in the middle.")
                .getInt(),
            1,
            32);
        ore.gregMinY = clamp(
            config.get(cat, KEY_GREG_MIN_Y, ore.gregMinY, "GREG veins: lowest height; -1 uses OreMinY.")
                .getInt(),
            -1,
            255);
        ore.gregMaxY = clamp(
            config.get(cat, KEY_GREG_MAX_Y, ore.gregMaxY, "GREG veins: highest height; -1 uses OreMaxY.")
                .getInt(),
            -1,
            255);
        if (ore.gregMinY >= 0 && ore.gregMaxY >= 0 && ore.gregMaxY < ore.gregMinY) ore.gregMaxY = ore.gregMinY;
    }

    private static void readLook(Configuration config, String cat, Ore ore) {
        ore.texturePattern = clamp(
            config
                .get(
                    cat,
                    KEY_TEXTURE_PATTERN,
                    ore.texturePattern,
                    "Number of the pattern drawn over the rock, 1-" + OreLooks.PATTERN_COUNT + ".")
                .getInt(),
            1,
            OreLooks.PATTERN_COUNT);
        ore.rawTexturePattern = clamp(
            config
                .get(
                    cat,
                    KEY_RAW_TEXTURE_PATTERN,
                    ore.rawTexturePattern,
                    "Number of the raw ore item's pattern, 1-" + OreLooks.RAW_PATTERN_COUNT + ".")
                .getInt(),
            1,
            OreLooks.RAW_PATTERN_COUNT);
        String color = config
            .get(
                cat,
                KEY_TEXTURE_COLOR,
                formatColor(ore.textureColor),
                "Colour of the ore block's and raw ore's pattern as RRGGBB.")
            .getString();
        int parsed = parseColor(color);
        if (parsed < 0) {
            FMLLog.warning("[FortuneOres] Invalid TextureColor '%s' for %s; using the default.", color, ore.name);
        } else {
            ore.textureColor = parsed;
        }
        ore.textureAnimation = parseEnum(
            config.get(
                cat,
                KEY_TEXTURE_ANIMATION,
                ore.textureAnimation.name(),
                "Animation of the pattern: NONE, PULSE (slowly brightens and fades) or SHIMMER (a glint runs across).")
                .getString(),
            ore.textureAnimation,
            ore.name + " " + KEY_TEXTURE_ANIMATION);
    }

    /** Parses {@code RRGGBB}, with or without a leading {@code #}; -1 when the text is no colour. */
    public static int parseColor(String text) {
        String digits = text == null ? "" : text.trim();
        if (digits.startsWith("#")) digits = digits.substring(1);
        return digits.matches("[0-9a-fA-F]{6}") ? Integer.parseInt(digits, 16) : -1;
    }

    public static String formatColor(int color) {
        return String.format("%06X", color);
    }

    public static String[] defaultHostRocks() {
        return DEFAULT_HOST_ROCKS.clone();
    }

    /** Trims the list, marks unused numbers in the middle and drops those at the end. */
    public static String[] normalizeRocks(String[] rocks) {
        List<String> result = new ArrayList<String>();
        for (String rock : rocks) {
            String id = rock == null ? "" : rock.trim();
            result.add(id.isEmpty() ? NO_ROCK : id);
        }
        while (!result.isEmpty() && result.get(result.size() - 1)
            .equals(NO_ROCK)) result.remove(result.size() - 1);
        if (result.size() > HostRock.MAX_ROCKS) {
            FMLLog.warning("[FortuneOres] Only the first %d host rocks are used.", HostRock.MAX_ROCKS);
        }
        return result.toArray(new String[0]);
    }

    private static <E extends Enum<E>> E parseEnum(String raw, E fallback, String setting) {
        try {
            return Enum.valueOf(
                fallback.getDeclaringClass(),
                raw.trim()
                    .toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            FMLLog.warning("[FortuneOres] Invalid value '%s' for %s; using %s.", raw, setting, fallback);
            return fallback;
        }
    }

    private static String genModeComment(Ore ore) {
        return "Where " + ore.name
            + " ore comes from: DEFAULT (the general GenMode), VANILLA (leave the ores of Minecraft and other mods "
            + "alone), REPLACE (they generate by their own rules, but as this mod's block), CUSTOM (this mod's own "
            + "veins instead of them), DISABLED (none at all).";
    }

    private static int clamp(int value, int min, int max) {
        if (value < min) return min;
        if (value > max) return max;
        return value;
    }

    /** A machine output has to fit in one stack, and 0 would register recipes that hand out nothing. */
    private static int clampMultiplier(int value) {
        return clamp(value, 1, 64);
    }

    /** Keeps a height inside the world; the generator reads nothing outside it and would place nothing there. */
    private static int clampHeight(int value) {
        return clamp(value, 0, 255);
    }

    /** Keeps a percentage knob usable: 0 or less would silence the ore entirely, which is what GenMode is for. */
    private static int clampPercent(int value) {
        return clamp(value, 1, 100);
    }

    /**
     * Reads the {@code OreName=modid:block[:meta]} list that assigns another mod's ore block to one of this mod's
     * ores. It exists for the mods the ore dictionary cannot describe: ores that are never registered in it, and ores
     * sharing one block with unrelated ones, where only certain metadata values may be swapped. The list in the config
     * file replaces the built-in one wholesale, so an entry can be removed by deleting its line.
     */
    private void readForeignOreBlocks(Configuration config) {
        List<String> builtIn = new ArrayList<String>();
        for (Ore ore : FortuneOres.oreStorage) {
            for (String blockId : ore.foreignBlockIds) builtIn.add(ore.name + "=" + blockId);
        }

        String[] configured = config.get(
            CATEGORY_GENERAL,
            KEY_FOREIGN_ORE_BLOCKS,
            builtIn.toArray(new String[builtIn.size()]),
            "Ore blocks from other mods that this mod should handle as one of its own ores, one 'OreName=modid:block' "
                + "or 'OreName=modid:block:meta' per line. Only needed for ores the ore dictionary does not describe - "
                + "everything registered as oreCopper, oreIron and so on is already found automatically. Give the "
                + "metadata when one block holds several unrelated ores (Thaumcraft's blockCustomOre: 0 is cinnabar, "
                + "1-6 are the infused ores, 7 is amber); leave it out to match every metadata value. Entries whose "
                + "mod is not installed are ignored, and an entry is removed by deleting its line.")
            .getStringList();

        applyForeignOreBlocks(configured);
    }

    /** Replaces the configured foreign ore block ids; {@link FortuneOres#resolveForeignBlocks} looks them up. */
    private static void applyForeignOreBlocks(String[] entries) {
        for (Ore ore : FortuneOres.oreStorage) ore.foreignBlockIds.clear();

        if (entries == null) return;

        for (String entry : entries) {
            if (entry == null) continue;

            int sep = entry.indexOf('=');
            Ore ore = sep <= 0 ? null
                : FortuneOres.getOre(
                    entry.substring(0, sep)
                        .trim());
            if (ore == null) {
                FMLLog.warning("[FortuneOres] Ignoring invalid ForeignOreBlocks entry '%s'.", entry);
                continue;
            }

            ore.addForeignBlockId(
                entry.substring(sep + 1)
                    .trim());
        }
    }

    public static void save() {
        if (configuration == null) {
            return;
        }

        set(CATEGORY_GENERAL, KEY_ALLOW_PROCESSING, Config.allowProcessing);
        set(CATEGORY_GENERAL, KEY_REQUIRE_REGISTERED_MATERIAL, Config.requireRegisteredMaterial);
        set(CATEGORY_GENERAL, KEY_STRICT_ORE_GEN_SUPPRESSION, Config.strictOreGenSuppression);
        set(CATEGORY_GENERAL, KEY_GEN_MODE, Config.genMode.name());
        set(CATEGORY_GENERAL, KEY_RAW_ORE_FOR_ALL, Config.rawOreForAll);
        set(CATEGORY_GENERAL, KEY_VEIN_TYPE, Config.veinType.name());
        set(CATEGORY_GENERAL, KEY_GREG_VEIN_SPACING, Config.gregVeinSpacing);
        set(CATEGORY_GENERAL, KEY_GREG_VEIN_CHANCE, Config.gregVeinChance);
        Config.hostRocks = normalizeRocks(Config.hostRocks);
        set(CATEGORY_GENERAL, KEY_HOST_ROCKS, Config.hostRocks);
        set(CATEGORY_GENERAL, KEY_TECH_MOD_INTEGRATION, Config.techModIntegration);
        set(CATEGORY_GENERAL, KEY_MACHINE_OUTPUT_MULTIPLIER, Config.machineOutputMultiplier);
        set(CATEGORY_GENERAL, KEY_TINKERS_INTEGRATION, Config.tinkersIntegration);
        set(CATEGORY_GENERAL, KEY_THAUMCRAFT_INTEGRATION, Config.thaumcraftIntegration);
        set(CATEGORY_GENERAL, KEY_ORE_DICT_TOOLTIPS, Config.oreDictTooltips);
        set(CATEGORY_GENERAL, KEY_DEBUG_LOGGING, Config.debugLogging);
        set(CATEGORY_GENERAL, KEY_FOREIGN_ORE_BLOCKS, currentForeignOreBlocks());

        // Every ore's settings live in its own category, exactly as they are read back in the constructor.
        for (Ore ore : FortuneOres.oreStorage) {
            String cat = ore.name.toLowerCase(Locale.ROOT);
            ore.refreshEnabled();
            configuration.getCategory(cat)
                .remove(LEGACY_KEY_ENABLE_ORE_GEN);

            set(cat, KEY_ENABLE_RAW_ORE, ore.enableRawOre);
            set(cat, KEY_DROP_FINISHED_ITEM, ore.dropFinishedItem);
            set(cat, KEY_GEN_MODE, ore.genMode.name());
            set(cat, KEY_ENABLE_FORTUNE, ore.enableFortune);
            set(cat, KEY_MAX_DROP_WITH_FORTUNE, ore.maxDropWithFortune);
            set(cat, KEY_ENABLE_XP_DROP, ore.enableXpDrop);
            set(cat, KEY_XP_DROP_MIN, ore.xpDropMin);
            set(cat, KEY_XP_DROP_MAX, ore.xpDropMax);
            set(cat, KEY_BASE_DROP, ore.dropCount);
            set(cat, KEY_BASE_DROP_MAX, ore.dropCountMax);
            set(cat, KEY_SMELT_COUNT, ore.smeltCount);
            set(cat, KEY_ORE_MIN_Y, ore.minY);
            set(cat, KEY_ORE_MAX_Y, ore.maxY);
            set(cat, KEY_ORE_VEIN_SIZE, ore.veinSize);
            set(cat, KEY_ORE_VEINS_PER_CHUNK, ore.veinsPerChunk);
            set(cat, KEY_ORE_VEIN_CHANCE, ore.veinChance);
            set(cat, KEY_ORE_HARVEST_LEVEL, ore.harvestLevel);
            set(cat, KEY_SPAWN_OVERWORLD, ore.spawnOverworld);
            set(cat, KEY_SPAWN_NETHER, ore.spawnNether);
            set(cat, KEY_SPAWN_END, ore.spawnEnd);
            set(cat, KEY_DIMENSION_IDS, ore.dimensionIds);
            set(cat, KEY_NETHER_MIN_Y, ore.netherMinY);
            set(cat, KEY_NETHER_MAX_Y, ore.netherMaxY);
            set(cat, KEY_END_MIN_Y, ore.endMinY);
            set(cat, KEY_END_MAX_Y, ore.endMaxY);
            set(cat, KEY_BIOMES, ore.biomeRules);
            set(cat, KEY_ORE_VEIN_TYPE, ore.veinType.name());
            set(cat, KEY_GREG_VEIN_WEIGHT, ore.gregVeinWeight);
            set(cat, KEY_GREG_VEIN_SIZE, ore.gregVeinSize);
            set(cat, KEY_GREG_VEIN_DENSITY, ore.gregVeinDensity);
            set(cat, KEY_GREG_MIN_Y, ore.gregMinY);
            set(cat, KEY_GREG_MAX_Y, ore.gregMaxY);
            set(cat, KEY_TEXTURE_PATTERN, ore.texturePattern);
            set(cat, KEY_RAW_TEXTURE_PATTERN, ore.rawTexturePattern);
            set(cat, KEY_TEXTURE_COLOR, formatColor(ore.textureColor));
            set(cat, KEY_TEXTURE_ANIMATION, ore.textureAnimation.name());
        }

        configuration.save();
        onRuntimeConfigChanged();
        FortuneOres.debug("Configuration saved.");
    }

    /** Refreshes the live runtime caches that depend on the staged configuration. */
    public static void onRuntimeConfigChanged() {
        for (Ore ore : FortuneOres.oreStorage) {
            ore.refreshEnabled();
            ore.biomes = BiomeFilter.parse(ore.name, ore.biomeRules);
        }
        HostRock.resolve();
        FortuneOres.resolveForeignBlocks();
        FortuneOres.resolveFinishedDrops();
        for (Ore ore : FortuneOres.oreStorage) {
            for (Block block : ore.blocks()) ((BlockFortuneOre) block).refreshHarvestLevel();
        }
        OreSwapper.rebuild();
        OreGenSuppressor.rebuild();
        WorldGenOres.refreshOreCache();
    }

    private static void set(String category, String key, boolean value) {
        Property property = configuration.getCategory(category.toLowerCase(Locale.ROOT))
            .get(key);
        if (property != null) property.set(value);
    }

    private static void set(String category, String key, int value) {
        Property property = configuration.getCategory(category.toLowerCase(Locale.ROOT))
            .get(key);
        if (property != null) property.set(value);
    }

    private static void set(String category, String key, String value) {
        Property property = configuration.getCategory(category.toLowerCase(Locale.ROOT))
            .get(key);
        if (property != null) property.set(value);
    }

    private static void set(String category, String key, int[] value) {
        Property property = configuration.getCategory(category.toLowerCase(Locale.ROOT))
            .get(key);
        if (property != null) property.set(value);
    }

    private static void set(String category, String key, String[] value) {
        Property property = configuration.getCategory(category.toLowerCase(Locale.ROOT))
            .get(key);
        if (property != null) property.set(value);
    }

    /** The effective foreign ore block list in the {@code OreName=modid:block[:meta]} form of the config file. */
    private static String[] currentForeignOreBlocks() {
        List<String> entries = new ArrayList<String>();
        for (Ore ore : FortuneOres.oreStorage) {
            for (String id : ore.foreignBlockIds) entries.add(ore.name + "=" + id);
        }
        return entries.toArray(new String[0]);
    }
}
