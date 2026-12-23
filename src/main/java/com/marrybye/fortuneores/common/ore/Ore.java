package com.marrybye.fortuneores.common.ore;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.config.Config;
import com.marrybye.fortuneores.common.config.OreGenMode;
import com.marrybye.fortuneores.common.config.OreVeinType;
import com.marrybye.fortuneores.common.config.PatternAnimation;
import com.marrybye.fortuneores.common.config.VeinType;
import com.marrybye.fortuneores.common.world.BiomeFilter;
import com.marrybye.fortuneores.common.world.OreSwapper;

public class Ore {

    public String name;
    public int meta;
    /**
     * Derived from the config: raw ore is on or the mode uses the mod's own block. Says nothing about the pack having
     * the
     * material.
     */
    public boolean enabled;
    /**
     * Whether this pack provides the material at all - resolved from the ore dictionary in
     * {@code FortuneOres#resolveMaterials}, which can only run once every mod has filled it. Optimistically true until
     * then, because the item and the ore blocks have to be registered in pre-init, before the answer is knowable.
     */
    public boolean materialFound = true;

    // ---- Handling switches ---------------------------------------------------------------------------------------
    /** Swap the drops of a matching mined ore block (this mod's, vanilla, or another mod's) to this ore's chunk. */
    public boolean enableRawOre = false;
    /** Without raw ore, drop the gem, crystal or dust inside instead of the ore block (diamond, coal, amber, ...). */
    public boolean dropFinishedItem = false;
    /**
     * The item {@link #dropFinishedItem} stands for in this pack, or {@code null} when the switch is off or the pack
     * has none; refreshed by {@code FortuneOres#resolveFinishedDrops}.
     */
    public ItemStack finishedDrop;
    /** World-generation setting of this ore; {@link #mode()} is what applies. */
    public OreGenMode genMode = OreGenMode.DEFAULT;
    /** Apply the Fortune enchantment to this ore's chunk drops. */
    public boolean enableFortune = true;
    /** Maximum chunks with Fortune, or 0 for no cap. */
    public int maxDropWithFortune = 0;

    /**
     * The generated blocks, one per 16 host rocks, or {@code null} when the ore's mode used no own block
     * during pre-init - the only moment blocks can be registered.
     */
    private Block[] blocks;

    // ---- Look of the generated block, client only ------------------------------------------------------------------
    /** Number of the colourless ore pattern, see {@link OreLooks#PATTERN_COUNT}. */
    public int texturePattern = 1;
    /** Number of the colourless raw ore pattern, see {@link OreLooks#RAW_PATTERN_COUNT}. */
    public int rawTexturePattern = 1;
    /** Colour of both patterns, {@code 0xRRGGBB}. */
    public int textureColor = 0xFFFFFF;
    public PatternAnimation textureAnimation = PatternAnimation.NONE;

    // ---- World generation (every ore generates its own block in CUSTOM) -----------------------------
    public int minY = 4;
    public int maxY = 32;
    public int veinSize = 6;
    public int veinsPerChunk = 3;
    /**
     * Percent chance that each of the {@link #veinsPerChunk} attempts actually places a vein. This is what separates a
     * common ore from a rare one without dropping {@code veinsPerChunk} to zero: 25 with one vein per chunk means a
     * vein roughly every fourth chunk.
     */
    public int veinChance = 100;
    /** Vein shape of this ore; DEFAULT follows {@link Config#veinType}. */
    public OreVeinType veinType = OreVeinType.DEFAULT;
    /** Greg veins: how often this ore is drawn compared with the others; 0 never. */
    public int gregVeinWeight = 20;
    /** Greg veins: how far the vein may reach past its seed chunk, in blocks. */
    public int gregVeinSize = 16;
    /** Greg veins: how tightly the vein is packed. */
    public int gregVeinDensity = 2;
    /** Greg veins: height band, {@code -1} meaning "use {@link #minY}/{@link #maxY}". */
    public int gregMinY = -1;
    public int gregMaxY = -1;
    /** Per-dimension toggles: Overworld also covers modded stone/deepslate dimensions; Nether = -1; End = 1. */
    public boolean spawnOverworld = true;
    public boolean spawnNether = true;
    public boolean spawnEnd = true;
    /**
     * Exact dimension ids this ore may generate in. When empty the three {@code spawn*} toggles decide, which is what
     * lets one switch cover "the Overworld and every modded stone dimension"; a non-empty list is an exact whitelist
     * and overrides them.
     */
    public int[] dimensionIds = new int[0];
    /**
     * Height overrides for the Nether and the End, {@code -1} meaning "use {@link #minY}/{@link #maxY}". The Nether and
     * the End are 128-block-tall solid masses, so an ore worth putting at y4-32 in the Overworld usually wants a much
     * wider band there.
     */
    public int netherMinY = -1;
    public int netherMaxY = -1;
    public int endMinY = -1;
    public int endMaxY = -1;
    /** Biome restriction, parsed from {@link #biomeRules}; unrestricted (and free) until rules are given. */
    public BiomeFilter biomes = BiomeFilter.unrestricted();
    /** The raw biome rules, both the built-in default and whatever the config ends up holding. */
    public String[] biomeRules = new String[0];
    /** Pickaxe tier required to harvest the generated ore block (0 = wood, 1 = stone, 2 = iron, 3 = diamond). */
    public int harvestLevel = 1;

    /**
     * The values this ore shipped with, captured after {@code setupOres()} and before the config file is read. The
     * in-game screen uses them for Reset; without the snapshot, Reset would only restore whatever was loaded from the
     * file.
     */
    public Defaults defaults;

    /** Lowest generation height in the given dimension, honouring the Nether/End overrides. */
    public int minYFor(int dimensionId) {
        if (dimensionId == -1 && netherMinY >= 0) return netherMinY;
        if (dimensionId == 1 && endMinY >= 0) return endMinY;
        return minY;
    }

    /** Highest generation height in the given dimension, honouring the Nether/End overrides. */
    public int maxYFor(int dimensionId) {
        int minimum = minYFor(dimensionId);
        int maximum;
        if (dimensionId == -1 && netherMaxY >= 0) {
            maximum = netherMaxY;
        } else if (dimensionId == 1 && endMaxY >= 0) {
            maximum = endMaxY;
        } else {
            maximum = maxY;
        }
        return Math.max(minimum, maximum);
    }

    /**
     * The switch everything outside the config should read: the ore is enabled <em>and</em> the pack has its material.
     * An ore whose material nothing provides is a dead end - its chunk could not be smelted, and swapping another
     * mod's ore drops for an unsmeltable item would break that mod - so it is left out of the game entirely.
     */
    public boolean isActive() {
        return enabled && materialFound;
    }

    /** Hands over the blocks registered for this ore; called once per CUSTOM ore in pre-init. */
    public void setBlocks(Block[] blocks) {
        this.blocks = blocks;
    }

    /** The registered blocks, empty when the ore has none. */
    public Block[] blocks() {
        return blocks == null ? new Block[0] : blocks;
    }

    /** The block carrying the given {@link HostRock} number; its metadata is the number modulo 16. */
    public Block blockFor(int rock) {
        return blocks[rock / HostRock.PAGE_SIZE];
    }

    public ItemStack blockStack(int rock) {
        return new ItemStack(blockFor(rock), 1, rock % HostRock.PAGE_SIZE);
    }

    /** The generated block over every rock the pack has; empty for an ore that generates none. */
    public List<ItemStack> blockStacks() {
        List<ItemStack> stacks = new ArrayList<ItemStack>();
        if (!generates()) return stacks;
        for (int i = 0; i < HostRock.count(); i++) {
            // Number 0 is what a mined block drops, so it exists even when its rock does not.
            if (i == 0 || HostRock.get(i) != null) stacks.add(blockStack(i));
        }
        return stacks;
    }

    /** Vein shape after applying the general setting. */
    public VeinType effectiveVeinType() {
        if (veinType == OreVeinType.DEFAULT) return Config.veinType;
        return veinType == OreVeinType.GREG ? VeinType.GREG : VeinType.VANILLA;
    }

    /** Lowest height of a Greg vein; the Nether/End overrides win over the Greg band. */
    public int gregMinYFor(int dimensionId) {
        boolean overridden = dimensionId == -1 && netherMinY >= 0 || dimensionId == 1 && endMinY >= 0;
        return overridden || gregMinY < 0 ? minYFor(dimensionId) : gregMinY;
    }

    /** Highest height of a Greg vein; the Nether/End overrides win over the Greg band. */
    public int gregMaxYFor(int dimensionId) {
        boolean overridden = dimensionId == -1 && netherMaxY >= 0 || dimensionId == 1 && endMaxY >= 0;
        int maximum = overridden || gregMaxY < 0 ? maxYFor(dimensionId) : gregMaxY;
        return Math.max(gregMinYFor(dimensionId), maximum);
    }

    /** World-generation mode after applying the general setting. */
    public OreGenMode mode() {
        return genMode == OreGenMode.DEFAULT ? Config.genMode : genMode;
    }

    /** Whether raw ore is switched on, for this ore or for all of them. */
    public boolean rawOre() {
        return enableRawOre || Config.rawOreForAll;
    }

    /** Re-derives {@link #enabled} from the settings. */
    public void refreshEnabled() {
        enabled = rawOre() || mode().usesOwnBlock();
    }

    /**
     * Whether this ore's own block is part of the game. An ore switched to CUSTOM or REPLACE at runtime has no
     * registered blocks yet, so it keeps behaving like VANILLA until the next start.
     */
    public boolean generates() {
        return mode().usesOwnBlock() && blocks != null && materialFound;
    }

    /** Whether this ore generates veins of its own. */
    public boolean generatesVeins() {
        return mode() == OreGenMode.CUSTOM && generates();
    }

    /** Whether foreign ore of this type turns into this mod's block while it generates. */
    public boolean replacesForeignGen() {
        return mode() == OreGenMode.REPLACE && generates();
    }

    /**
     * Whether this ore suppresses the same ore type from Minecraft and every other mod. CUSTOM only does so when the
     * ore really generates its own replacement; otherwise the material would vanish from the world.
     */
    public boolean suppressesForeignGen() {
        return mode() == OreGenMode.DISABLED || generatesVeins();
    }

    /** Whether this ore's chunk is part of the game: raw ore is on, or was on at startup and left chunks behind. */
    public boolean hasChunk() {
        return isActive() && (rawOre() || oreDicted);
    }

    /**
     * Whether mining a matching foreign ore block should pay out this ore's chunks. An ore that was off at startup has
     * no ore-dictionary entry and no recipes, so its chunk would be useless until the next start.
     */
    public boolean swapsDrops() {
        return rawOre() && materialFound && oreDicted;
    }

    /** Whether mining this mod's block hands out the block itself: no raw ore and nothing finished to drop. */
    public boolean dropsItself() {
        return !swapsDrops() && finishedDrop == null;
    }

    /** True when one mined block can drop more than one chunk, so its chunk needs a neutral ore-dictionary tag. */
    public boolean isMultiDrop() {
        return dropCount > 1 || dropCountMax > 1;
    }

    /**
     * Whether this ore may generate in the given dimension. A non-empty {@link #dimensionIds} is an exact whitelist;
     * otherwise -1 is the Nether, 1 the End and everything else - the Overworld plus every modded stone dimension -
     * follows {@link #spawnOverworld}.
     */
    public boolean allowsDimension(int dimensionId) {
        if (dimensionIds.length > 0) {
            for (int id : dimensionIds) {
                if (id == dimensionId) return true;
            }
            return false;
        }

        if (dimensionId == -1) return spawnNether;
        if (dimensionId == 1) return spawnEnd;
        return spawnOverworld;
    }

    /** Lower bound of chunks dropped when the ore is mined (before Fortune). */
    public int dropCount;
    /** Upper bound of chunks dropped when the ore is mined. When {@code > dropCount} the amount is rolled uniformly. */
    public int dropCountMax;
    /** How many result items a single chunk yields when smelted in a furnace. */
    public int smeltCount;

    public float xpSmelt;
    /** Whether mining this ore drops the configured experience range. */
    public boolean enableXpDrop = true;
    /** Lower bound of experience dropped when a player mines this ore block. */
    public int xpDropMin;
    /** Upper bound of experience dropped when a player mines this ore block. */
    public int xpDropMax;

    /** Set once the chunk has its ore-dictionary names, which only happens for ores enabled at startup. */
    public boolean oreDicted;

    /**
     * Vanilla ores (coal, diamond, redstone, lapis) drop a finished item instead of an ore-dicted ItemBlock, so they
     * are also matched directly against these blocks in {@link OreSwapper} in addition to their ore-dictionary names,
     * and their chunk is smelted into {@link #vanillaSmeltResult}.
     */
    public boolean isVanilla;
    public Block[] vanillaBlocks;
    public ItemStack vanillaSmeltResult;

    /**
     * Foreign ore blocks declared as {@code "modid:name[:meta]"} for mods that keep their ore out of the ore
     * dictionary, or whose ore block drops a finished item. Resolved into {@link #foreignBlocks} in
     * {@link FortuneOres#init}.
     */
    public ArrayList<String> foreignBlockIds;
    /** The entries of {@link #foreignBlockIds} whose mod is actually installed; empty when none is. */
    public ArrayList<ForeignOreBlock> foreignBlocks;

    public ArrayList<String> oreNames;
    /**
     * How many leading {@link #oreNames} entries come from the ore's own name; everything after them was added by
     * {@code OreCatalog} aliases and is an alias. Two ores may legitimately share a name that way (Rutile carries
     * {@code oreTitanium} so it can be processed as titanium), and {@link #isAlias} is what lets the ore owning the
     * name outright win over the one merely aliasing it.
     */
    public int primaryNameCount;
    /**
     * Explicit smelting targets (e.g. {@code quicksilver} for Cinnabar), checked before anything derived from the
     * ore's own name, in the order they were added.
     */
    public ArrayList<String> smeltNames;
    /**
     * The ore's name plus its aliases. Each is tried with the {@code ingot} / {@code gem} / {@code dust} prefixes, in
     * that priority order, to find what a chunk smelts into (see {@code FortuneOres#resolveSmeltResult}).
     */
    public ArrayList<String> smeltBases;

    public Ore(String oreName, int oreMeta) {
        name = oreName;
        meta = oreMeta;

        dropCount = 1;
        dropCountMax = 1;
        smeltCount = 1;

        xpSmelt = 0;
        xpDropMin = 0;
        xpDropMax = 0;

        oreNames = new ArrayList<>();
        smeltNames = new ArrayList<>();
        smeltBases = new ArrayList<>();
        foreignBlockIds = new ArrayList<>();
        foreignBlocks = new ArrayList<>();
    }

    public Ore(String oreName, int oreMeta, int droppedXPMin, int droppedXPMax, float xpSmelt) {
        this(oreName, oreMeta);
        this.xpSmelt = xpSmelt;
        xpDropMin = droppedXPMin;
        xpDropMax = droppedXPMax;
    }

    public void addOreName(String name) {
        // The first name an ore is given is always its own (both addUniversalOre and addVanillaOre start with it);
        // every later one comes from addAlias.
        if (oreNames.isEmpty()) primaryNameCount = 2;

        oreNames.add("ore" + name);
        oreNames.add("oreNether" + name);
    }

    /** True when {@code oreNames.get(index)} is an alias rather than one of the ore's own two names. */
    public boolean isAlias(int index) {
        return index >= primaryNameCount;
    }

    public void addSmeltName(String name) {
        smeltNames.add(name);
    }

    /** Adds a name (the ore's own or an alias) that the ingot/gem/dust smelting lookup should try. */
    public void addSmeltBase(String name) {
        smeltBases.add(name);
    }

    public void addForeignBlockId(String id) {
        foreignBlockIds.add(id);
    }

    /** Takes the immutable snapshot the config screen resets to. */
    public void captureDefaults() {
        defaults = new Defaults(this);
    }

    /** Immutable copy of an ore's shipped configuration, taken before the config file overrides anything. */
    public static final class Defaults {

        public final boolean enableRawOre;
        public final OreGenMode genMode;
        public final boolean dropFinishedItem;
        public final int texturePattern;
        public final int rawTexturePattern;
        public final int textureColor;
        public final PatternAnimation textureAnimation;
        public final OreVeinType veinType;
        public final int gregVeinWeight;
        public final int gregVeinSize;
        public final int gregVeinDensity;
        public final int gregMinY;
        public final int gregMaxY;
        public final boolean enableFortune;
        public final int maxDropWithFortune;
        public final boolean enableXpDrop;
        public final int xpDropMin;
        public final int xpDropMax;
        public final int dropCount;
        public final int dropCountMax;
        public final int smeltCount;
        public final int minY;
        public final int maxY;
        public final int veinSize;
        public final int veinsPerChunk;
        public final int veinChance;
        public final int harvestLevel;
        public final boolean spawnOverworld;
        public final boolean spawnNether;
        public final boolean spawnEnd;
        public final int[] dimensionIds;
        public final int netherMinY;
        public final int netherMaxY;
        public final int endMinY;
        public final int endMaxY;
        public final String[] biomeRules;
        public final String[] foreignBlockIds;

        private Defaults(Ore ore) {
            enableRawOre = ore.enableRawOre;
            genMode = ore.genMode;
            dropFinishedItem = ore.dropFinishedItem;
            texturePattern = ore.texturePattern;
            rawTexturePattern = ore.rawTexturePattern;
            textureColor = ore.textureColor;
            textureAnimation = ore.textureAnimation;
            veinType = ore.veinType;
            gregVeinWeight = ore.gregVeinWeight;
            gregVeinSize = ore.gregVeinSize;
            gregVeinDensity = ore.gregVeinDensity;
            gregMinY = ore.gregMinY;
            gregMaxY = ore.gregMaxY;
            enableFortune = ore.enableFortune;
            maxDropWithFortune = ore.maxDropWithFortune;
            enableXpDrop = ore.enableXpDrop;
            xpDropMin = ore.xpDropMin;
            xpDropMax = ore.xpDropMax;
            dropCount = ore.dropCount;
            dropCountMax = ore.dropCountMax;
            smeltCount = ore.smeltCount;
            minY = ore.minY;
            maxY = ore.maxY;
            veinSize = ore.veinSize;
            veinsPerChunk = ore.veinsPerChunk;
            veinChance = ore.veinChance;
            harvestLevel = ore.harvestLevel;
            spawnOverworld = ore.spawnOverworld;
            spawnNether = ore.spawnNether;
            spawnEnd = ore.spawnEnd;
            dimensionIds = ore.dimensionIds.clone();
            netherMinY = ore.netherMinY;
            netherMaxY = ore.netherMaxY;
            endMinY = ore.endMinY;
            endMaxY = ore.endMaxY;
            biomeRules = ore.biomeRules.clone();
            foreignBlockIds = ore.foreignBlockIds.toArray(new String[0]);
        }
    }
}
