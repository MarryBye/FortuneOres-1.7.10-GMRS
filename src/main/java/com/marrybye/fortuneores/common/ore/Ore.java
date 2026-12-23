package com.marrybye.fortuneores.common.ore;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.config.OreGenMode;
import com.marrybye.fortuneores.common.world.BiomeFilter;
import com.marrybye.fortuneores.common.world.OreSwapper;

public class Ore {

    public String name;
    public String texture;
    public int meta;
    /**
     * Derived from the config: {@code enableRawOre || genMode == CUSTOM}. Says nothing about the pack having the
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
    public boolean enableRawOre = true;
    /**
     * World-generation mode: {@link OreGenMode#VANILLA} leaves foreign generation untouched and generates no own veins,
     * {@link OreGenMode#CUSTOM} generates own veins and suppresses foreign generation, and {@link OreGenMode#DISABLED}
     * suppresses foreign generation without generating own veins or registering own blocks.
     */
    public OreGenMode genMode = OreGenMode.VANILLA;
    /** Apply the Fortune enchantment to this ore's chunk drops. */
    public boolean enableFortune = true;
    /** Maximum chunks with Fortune, or 0 for no cap. */
    public int maxDropWithFortune = 0;

    /** True when the ore was in {@link OreGenMode#CUSTOM} during pre-init, the only moment blocks can be registered. */
    private boolean customRegistered;
    /** The hosts whose blocks were registered for this ore in pre-init; anything else needs a restart. */
    private final EnumSet<OreHost> registeredHosts = EnumSet.noneOf(OreHost.class);

    // ---- World generation (every ore generates its own block when genMode == CUSTOM) -----------------------------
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

    /** Records that this ore takes part in block registration; called once per CUSTOM ore in pre-init. */
    public void markCustomRegistered() {
        customRegistered = true;
    }

    /** Records that this ore's block was registered for the given host. */
    public void markHostRegistered(OreHost host) {
        registeredHosts.add(host);
    }

    /** Whether this ore's block exists for the given host, whatever the current settings say. */
    public boolean carriesHost(OreHost host) {
        return materialFound && registeredHosts.contains(host);
    }

    /**
     * Whether this ore generates its own block. An ore switched to CUSTOM at runtime has no registered blocks yet, so
     * it keeps behaving like VANILLA until the next start.
     */
    public boolean generates() {
        return genMode == OreGenMode.CUSTOM && customRegistered && materialFound;
    }

    /**
     * Whether this ore suppresses the same ore type from Minecraft and every other mod. CUSTOM only does so when the
     * ore really generates its own replacement; otherwise the material would vanish from the world.
     */
    public boolean suppressesForeignGen() {
        return genMode == OreGenMode.DISABLED || generates();
    }

    /**
     * Whether mining a matching foreign ore block should pay out this ore's chunks. An ore that was off at startup has
     * no ore-dictionary entry and no recipes, so its chunk would be useless until the next start.
     */
    public boolean swapsDrops() {
        return enableRawOre && materialFound && oreDicted;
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

    /**
     * Whether this ore's block is ever placed for the given host, which is what decides whether that block has to be
     * registered at all: an ore generating nowhere - or nowhere but the Nether - leaves the other hosts' blocks
     * unregistered instead of filling the block registry and the texture atlas with variants nothing can place. The
     * stone and deepslate variants both follow the Overworld toggle, since the generator picks between the two by
     * height rather than by dimension.
     */
    public boolean usesHost(OreHost host) {
        return generates() && registeredHosts.contains(host) && wantsHost(host);
    }

    /** Whether the dimension settings ask for the given host, regardless of what has been registered. */
    public boolean wantsHost(OreHost host) {
        boolean customDimensions = usesCustomDimensions();
        switch (host) {
            case NETHERRACK:
                return allowsDimension(-1) || customDimensions;
            case ENDSTONE:
                return allowsDimension(1) || customDimensions;
            default:
                return usesOverworldHosts() || customDimensions;
        }
    }

    /** True when {@link #dimensionIds} contains an id other than the vanilla Overworld, Nether or End. */
    private boolean usesCustomDimensions() {
        for (int id : dimensionIds) {
            if (id != 0 && id != -1 && id != 1) return true;
        }
        return false;
    }

    /** True when this ore generates in any dimension the stone/deepslate variants host. */
    private boolean usesOverworldHosts() {
        if (dimensionIds.length > 0) {
            for (int id : dimensionIds) {
                if (id != -1 && id != 1) return true;
            }
            return false;
        }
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
        texture = oreName.toLowerCase(Locale.ROOT);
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
