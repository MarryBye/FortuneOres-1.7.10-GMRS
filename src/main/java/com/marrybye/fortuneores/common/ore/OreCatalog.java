package com.marrybye.fortuneores.common.ore;

import java.util.ArrayList;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import com.marrybye.fortuneores.common.config.Config;
import com.marrybye.fortuneores.common.world.BiomeFilter;
import com.marrybye.fortuneores.common.world.OreSwapper;

/**
 * The mod's ore catalogue and its fluent setup helpers. Kept separate from the mod entry point so the registration
 * lifecycle stays small. Order is append-only: the index of an ore in the returned list is its metadata.
 */
public final class OreCatalog {

    private final ArrayList<Ore> ores = new ArrayList<Ore>();
    private int nextMeta;

    public ArrayList<Ore> build() {
        setupOres();
        setupFinishedDrops();
        setupRawOre();
        setupGemXp();
        setupGregVeins();
        OreLooks.apply(ores);
        // Snapshot the shipped values before Config reads the file, so the in-game screen can reset to them.
        for (Ore ore : ores) ore.captureDefaults();
        return ores;
    }

    /**
     * World-gen and reward defaults per tier. Veins are deliberately few per chunk - the mod can have dozens of ores
     * enabled at once, so rarity is expressed through {@code veinChance} (how often an attempt places anything at all)
     * and vein size rather than through stacking veins per chunk.
     */
    public enum OreRarity {

        // xpMin, xpMax, xpSmelt, then world-gen defaults: minY, maxY, veinSize, veinsPerChunk, veinChance,
        // harvestLevel, gregVeinWeight.
        // Mining XP is measured against vanilla: common ores pay like coal, rare ones like lapis, epic ones slightly
        // more than diamond.
        COMMON(0, 2, 0.4f, 0, 80, 12, 2, 100, 1, 80),
        UNCOMMON(1, 3, 0.6f, 0, 64, 9, 2, 70, 1, 40),
        RARE(2, 5, 0.9f, 4, 40, 6, 1, 45, 2, 20),
        EPIC(4, 8, 1.2f, 4, 24, 5, 1, 20, 3, 10);

        public final int xpMin;
        public final int xpMax;
        public final float xpSmelt;
        public final int minY;
        public final int maxY;
        public final int veinSize;
        public final int veinsPerChunk;
        public final int veinChance;
        public final int harvestLevel;
        public final int gregVeinWeight;

        OreRarity(int xpMin, int xpMax, float xpSmelt, int minY, int maxY, int veinSize, int veinsPerChunk,
            int veinChance, int harvestLevel, int gregVeinWeight) {
            this.xpMin = xpMin;
            this.xpMax = xpMax;
            this.xpSmelt = xpSmelt;
            this.minY = minY;
            this.maxY = maxY;
            this.veinSize = veinSize;
            this.veinsPerChunk = veinsPerChunk;
            this.veinChance = veinChance;
            this.harvestLevel = harvestLevel;
            this.gregVeinWeight = gregVeinWeight;
        }
    }

    private void addUniversalOre(String oreName, OreRarity rarity, String... customSmeltTargets) {
        Ore newOre = new Ore(oreName, nextMeta, rarity.xpMin, rarity.xpMax, rarity.xpSmelt);
        // Seed the ore's world-gen defaults from its rarity; the config can override every one of these per ore.
        newOre.minY = rarity.minY;
        newOre.maxY = rarity.maxY;
        newOre.veinSize = rarity.veinSize;
        newOre.veinsPerChunk = rarity.veinsPerChunk;
        newOre.veinChance = rarity.veinChance;
        newOre.harvestLevel = rarity.harvestLevel;
        newOre.gregVeinWeight = rarity.gregVeinWeight;
        newOre.addOreName(oreName);
        // The ingot/gem/dust names are derived from this at smelting time, in that priority order.
        newOre.addSmeltBase(oreName);

        // Explicit smelting targets, checked before the derived ones (Cinnabar -> quicksilver, ...).
        for (String customTarget : customSmeltTargets) {
            newOre.addSmeltName(customTarget);
        }

        ores.add(newOre);
        nextMeta++;
    }

    private void addAlias(String... aliases) {
        Ore ore = ores.get(nextMeta - 1);
        for (String alias : aliases) {
            ore.addOreName(alias);
            ore.addSmeltBase(alias);
        }
    }

    /**
     * Points the last-added ore at another mod's ore block, given as {@code "modid:name"} or {@code "modid:name:meta"}.
     * Needed for the mods whose ore is not in the ore dictionary at all, and for the ones packing several unrelated
     * ores into one block where only some metadata values may be touched. Ids whose mod is not installed are ignored.
     */
    private void addForeignBlock(String... blockIds) {
        Ore ore = ores.get(nextMeta - 1);
        for (String blockId : blockIds) {
            ore.addForeignBlockId(blockId);
        }
    }

    /**
     * Overrides how many chunks the last-added ore drops before Fortune. {@link #addUniversalOre} leaves this at the
     * 1-1 default; ores that should come out in a handful (the certus quartzes, the infused shards) set a range here.
     */
    private void setDrops(int min, int max) {
        Ore ore = ores.get(nextMeta - 1);
        ore.dropCount = min;
        ore.dropCountMax = max;
    }

    /**
     * Overrides the world-gen shape of the last-added ore, whose defaults otherwise come from its {@link OreRarity}.
     * Note that {@code veinSize} feeds the same ellipsoid vanilla {@code WorldGenMinable} uses, so it is an upper bound
     * on a vein rather than an exact block count: 8 lands 4-8 blocks, 5 lands 2-6, and 3 lands 1-2 (and nothing at all
     * about two thirds of the time, which is how a genuinely rare ore stays rare). All four values are config knobs.
     */
    private void setVeins(int minY, int maxY, int veinSize, int veinsPerChunk) {
        Ore ore = ores.get(nextMeta - 1);
        ore.minY = minY;
        ore.maxY = maxY;
        ore.veinSize = veinSize;
        ore.veinsPerChunk = veinsPerChunk;
    }

    /** {@link #setVeins(int, int, int, int)} plus the per-attempt chance, which is the real rarity knob. */
    private void setVeins(int minY, int maxY, int veinSize, int veinsPerChunk, int veinChance) {
        setVeins(minY, maxY, veinSize, veinsPerChunk);
        setVeinChance(veinChance);
    }

    /** Percent chance that each of the last-added ore's vein attempts places anything; see {@link Ore#veinChance}. */
    private void setVeinChance(int veinChance) {
        ores.get(nextMeta - 1).veinChance = veinChance;
    }

    /**
     * Restricts the last-added ore to certain biomes; see {@link BiomeFilter} for the rule syntax. This is only the
     * default - the ore's {@code Biomes} config list replaces it wholesale, and clearing that list lifts the
     * restriction.
     */
    private void setBiomes(String... rules) {
        ores.get(nextMeta - 1).biomeRules = rules;
    }

    /** Keeps the last-added ore to vanilla stone dimensions, where vanilla itself puts it. */
    private void setOverworldOnly() {
        Ore ore = ores.get(nextMeta - 1);
        ore.spawnNether = false;
        ore.spawnEnd = false;
    }

    /** Overrides the pickaxe tier the last-added ore needs (0 = wood, 1 = stone, 2 = iron, 3 = diamond). */
    private void setHarvestLevel(int harvestLevel) {
        ores.get(nextMeta - 1).harvestLevel = harvestLevel;
    }

    /** Nether-only height band for the last-added ore, which is a solid 128-block mass rather than a thin crust. */
    private void setNetherHeight(int minY, int maxY) {
        Ore ore = ores.get(nextMeta - 1);
        ore.netherMinY = minY;
        ore.netherMaxY = maxY;
    }

    /**
     * End-only height band for the last-added ore. Needed by every ore meant to appear in the End: the islands there
     * float around y40-75, so an ore left at a normal Overworld band (y4-32) would never find end stone to sit in.
     */
    private void setEndHeight(int minY, int maxY) {
        Ore ore = ores.get(nextMeta - 1);
        ore.endMinY = minY;
        ore.endMaxY = maxY;
    }

    /**
     * Also makes the given vanilla ore block(s) drop the last-added ore's chunk, on top of its ore-dictionary matching.
     * Used for vanilla ores (e.g. emerald) whose block drops a finished item and therefore cannot be matched through
     * the
     * ore dictionary in {@link OreSwapper}.
     */
    private void addVanillaBlock(Block... blocks) {
        ores.get(nextMeta - 1).vanillaBlocks = blocks;
    }

    /**
     * Registers a vanilla ore whose block drops a finished item (coal, diamond, redstone, lapis) rather than an
     * ore-dicted ItemBlock. Such ores are matched by block instance in {@link OreSwapper} and smelt straight into
     * {@code smeltResult}.
     *
     * @param smeltResult item produced per chunk when smelted (its stack size is taken from {@code SmeltCount}).
     * @param xpSmelt     experience granted per smelted chunk.
     * @param dropMin     minimum chunks dropped when mined (before Fortune).
     * @param dropMax     maximum chunks dropped when mined; a value {@code > dropMin} makes the drop random.
     * @param smeltCount  items produced per chunk in the furnace.
     * @param blocks      the vanilla ore block variants that should drop this chunk (e.g. lit + unlit redstone).
     */
    private void addVanillaOre(String oreName, ItemStack smeltResult, float xpSmelt, int dropMin, int dropMax,
        int smeltCount, int xpDropMin, int xpDropMax, int minY, int maxY, int veinSize, int veinsPerChunk,
        int harvestLevel, Block... blocks) {
        Ore ore = new Ore(oreName, nextMeta, xpDropMin, xpDropMax, xpSmelt);
        ore.isVanilla = true;
        // Even though a vanilla ore is matched by block instance rather than through the ore dictionary, it still needs
        // its ore-dictionary names: they are what this mod's own generated ore blocks are registered under (oreDiamond,
        // oreCoal, ...) in addBlockOreDicting, and what lets the suppressor recognise a modded ore of the same type.
        ore.addOreName(oreName);
        ore.vanillaBlocks = blocks;
        ore.vanillaSmeltResult = smeltResult;
        ore.dropCount = dropMin;
        ore.dropCountMax = dropMax;
        ore.smeltCount = smeltCount;
        ore.minY = minY;
        ore.maxY = maxY;
        ore.veinSize = veinSize;
        ore.veinsPerChunk = veinsPerChunk;
        ore.harvestLevel = harvestLevel;

        ores.add(ore);
        nextMeta++;
    }

    /**
     * The mod's ore catalogue. Every entry ships generating its own block in place of the foreign ore (see
     * {@link Config}), and an ore whose material the pack does not provide drops out on its own.
     *
     * <p>
     * The shipped balance: the vanilla ores keep the vein counts, sizes, heights and dimensions of Minecraft 1.7.10,
     * since they replace vanilla's own. The other ores a modpack's progression is built on (copper, tin, aluminium,
     * osmium, the certus quartzes, draconium) generate in every biome, and only their vein size
     * and per-attempt chance separate common from rare. Everything that is flavour rather than progression - the gems,
     * the Thaumcraft infused ores, the Nether metals - is keyed to the biomes it thematically belongs in, so exploring
     * a new biome is what opens up a new material. Nether-only materials get their biome rule rather than a dimension
     * switch, so they also appear in modded Nether-tagged biomes.
     */
    private void setupOres() {
        // ---- Common metals ----------------------------------------------------------------------------------------
        addUniversalOre("Copper", OreRarity.COMMON);
        setVeins(0, 80, 10, 2, 100);
        addUniversalOre("Iron", OreRarity.COMMON);
        setVeins(0, 63, 8, 20, 100);
        setOverworldOnly();
        addUniversalOre("Tin", OreRarity.COMMON);
        setVeins(0, 80, 9, 2, 90);
        addUniversalOre("Lead", OreRarity.COMMON);
        addUniversalOre("Osmium", OreRarity.COMMON);
        setVeins(0, 72, 8, 1, 70);
        addUniversalOre("Aluminum", OreRarity.COMMON);
        setVeins(0, 72, 9, 1, 80);
        addAlias("Aluminium", "NaturalAluminum");
        addUniversalOre("Bauxite", OreRarity.COMMON);
        addUniversalOre("Silicon", OreRarity.COMMON);
        addUniversalOre("Cheese", OreRarity.COMMON);
        addUniversalOre("Fossil", OreRarity.COMMON);

        // ---- Uncommon metals & industrial minerals ----------------------------------------------------------------
        addUniversalOre("Silver", OreRarity.UNCOMMON);
        addUniversalOre("Nickel", OreRarity.UNCOMMON);
        addUniversalOre("Zinc", OreRarity.UNCOMMON);
        addUniversalOre("Boron", OreRarity.UNCOMMON);
        addUniversalOre("Lithium", OreRarity.UNCOMMON);
        addUniversalOre("Magnesium", OreRarity.UNCOMMON);
        addUniversalOre("Manganese", OreRarity.UNCOMMON);
        addAlias("Mangnanese");
        addUniversalOre("Cinnabar", OreRarity.UNCOMMON, "quicksilver");
        // Thaumcraft packs its ores into one "blockCustomOre" (0 = cinnabar, 1-6 = infused stone, 7 = amber-bearing
        // stone), so each is pinned down by metadata; the six infused ones are handled further down.
        addForeignBlock("Thaumcraft:blockCustomOre:0");
        // A hydrothermal mineral: hot, volcanic and barren ground, and the Nether is nothing but that.
        setVeins(4, 40, 5, 1, 45);
        setBiomes("type:HOT", "type:MOUNTAIN", "type:WASTELAND", "type:NETHER");
        setNetherHeight(32, 110); // above the lava sea, where a player actually walks
        addUniversalOre("Pyrite", OreRarity.UNCOMMON);
        addUniversalOre("Apatite", OreRarity.UNCOMMON);
        addUniversalOre("Saltpeter", OreRarity.UNCOMMON);
        addAlias("Saltpetre");
        addUniversalOre("Potash", OreRarity.UNCOMMON);
        // Thaumcraft's amber-bearing stone drops finished amber rather than an ore-dicted ore block; the chunk smelts
        // back into that amber through the ore dictionary's "gemAmber".
        addUniversalOre("Amber", OreRarity.UNCOMMON);
        addForeignBlock("Thaumcraft:blockCustomOre:7");
        // Fossil resin, so it follows the forests - conifers above all - and sits shallow.
        setVeins(8, 45, 4, 1, 40);
        setBiomes("type:FOREST", "type:CONIFEROUS", "type:SPOOKY", "type:SWAMP");
        addUniversalOre("Biotite", OreRarity.UNCOMMON);
        addUniversalOre("Linium", OreRarity.UNCOMMON);
        addUniversalOre("Crystal", OreRarity.UNCOMMON);
        addUniversalOre("Dark", OreRarity.UNCOMMON);

        // ---- Rare metals ------------------------------------------------------------------------------------------
        addUniversalOre("Gold", OreRarity.RARE);
        setVeins(0, 31, 8, 2, 100);
        setOverworldOnly();
        addUniversalOre("Platinum", OreRarity.RARE);
        addUniversalOre("Titanium", OreRarity.RARE);
        addUniversalOre("Tungsten", OreRarity.RARE);
        addAlias("Wolfram");
        // Cobalt and ardite are Nether materials and stay that way: the biome rule (rather than SpawnInNether alone)
        // also covers modded Nether-tagged biomes, and both want a diamond pickaxe like they do in Tinkers' Construct.
        addUniversalOre("Cobalt", OreRarity.RARE);
        setVeins(8, 110, 6, 1, 45);
        setBiomes("type:NETHER");
        setHarvestLevel(3);
        addUniversalOre("Ardite", OreRarity.RARE);
        setVeins(8, 110, 6, 1, 45);
        setBiomes("type:NETHER");
        setHarvestLevel(3);
        addUniversalOre("Thorium", OreRarity.RARE);
        addUniversalOre("Uranium", OreRarity.RARE);
        addUniversalOre("Rutile", OreRarity.RARE);
        // Rutile is titanium dioxide - the ore titanium is actually won from - so it also carries "oreTitanium", which
        // is what lets a tech mod process it as titanium and what makes its chunk smelt into a titanium ingot when the
        // pack has no rutile of its own. The alias never steals another mod's titanium ore: an ore's own name beats
        // another ore's alias in OreSwapper, so a mined titanium ore block still belongs to the Titanium ore above.
        addAlias("Titanium");
        // Rutile is a heavy beach sand mineral, so it washes up along shores and dry river country.
        setVeins(4, 40, 5, 1, 40);
        setBiomes("type:BEACH", "type:SANDY", "type:MESA", "type:RIVER");
        addUniversalOre("Dilithium", OreRarity.RARE);
        // A crystal, not a metal: cold, magical and outer-dimensional ground.
        setVeins(4, 32, 4, 1, 25);
        setBiomes("type:END", "type:MAGICAL", "type:COLD");
        setEndHeight(40, 75);
        addUniversalOre("Lutetium", OreRarity.RARE);
        addUniversalOre("Adamantium", OreRarity.RARE);
        addUniversalOre("CrimsonIron", OreRarity.RARE);
        addUniversalOre("DeepIron", OreRarity.RARE);
        addUniversalOre("ShadowIron", OreRarity.RARE);
        addUniversalOre("AstralSilver", OreRarity.RARE);

        // ---- Metallurgy metals ------------------------------------------------------------------------------------
        addUniversalOre("Carmot", OreRarity.RARE);
        addUniversalOre("Ignatius", OreRarity.RARE);
        addUniversalOre("Midasium", OreRarity.RARE);
        addUniversalOre("Kalendrite", OreRarity.RARE);
        addUniversalOre("Alduorite", OreRarity.RARE);
        addUniversalOre("Ceruclase", OreRarity.RARE);
        addUniversalOre("Oureclase", OreRarity.RARE);
        addUniversalOre("Infuscolium", OreRarity.RARE);
        addUniversalOre("Eximite", OreRarity.RARE);
        addUniversalOre("Meutoite", OreRarity.RARE);
        addUniversalOre("Rubracium", OreRarity.RARE);
        addUniversalOre("Promethium", OreRarity.RARE);
        addAlias("Prometheum");
        addUniversalOre("Pyridium", OreRarity.RARE);
        addUniversalOre("Vulcanite", OreRarity.RARE);
        addUniversalOre("Neridium", OreRarity.RARE);

        // ---- Dimensional / mod-specific metals --------------------------------------------------------------------
        addUniversalOre("Abyssalnite", OreRarity.RARE);
        addUniversalOre("Ambrosium", OreRarity.UNCOMMON);
        addUniversalOre("Atlarus", OreRarity.EPIC);
        addUniversalOre("Cincinnasite", OreRarity.RARE);
        addUniversalOre("Foulite", OreRarity.RARE);
        addUniversalOre("Lemurite", OreRarity.RARE);
        addUniversalOre("Zanite", OreRarity.RARE);
        addUniversalOre("Gravitite", OreRarity.EPIC);
        addAlias("EnchantedGravitite");
        addUniversalOre("Desh", OreRarity.EPIC);
        addUniversalOre("Resonating", OreRarity.RARE);
        addUniversalOre("Rune", OreRarity.RARE);
        addUniversalOre("Solar", OreRarity.RARE);
        addUniversalOre("Virox", OreRarity.RARE);

        // ---- Epic / high-tier metals ------------------------------------------------------------------------------
        addUniversalOre("Iridium", OreRarity.EPIC);
        // Iridium is a meteorite metal on Earth, so it belongs to the scarred, lifeless ground and to the End.
        setVeins(4, 24, 3, 1, 15);
        setBiomes("type:MESA", "type:WASTELAND", "type:END");
        setEndHeight(40, 75);
        addUniversalOre("Mithril", OreRarity.EPIC);
        addAlias("Mythril");
        addUniversalOre("Orichalcum", OreRarity.EPIC);
        addAlias("Orichalcium");
        addUniversalOre("Adamantine", OreRarity.EPIC);
        addAlias("Adamantite");
        addUniversalOre("Sanguinite", OreRarity.EPIC);
        addUniversalOre("Starsteel", OreRarity.EPIC);
        addAlias("StarSteel");
        addUniversalOre("AstralStarmetal", OreRarity.EPIC);
        addAlias("Starmetal");
        addUniversalOre("Draconium", OreRarity.EPIC);
        addAlias("DraconiumEnd");
        // Progression gate rather than flavour, so no biome rule - it is scarce (a vein about every fourth chunk, deep)
        // but reachable everywhere, and one block is worth mining for the 2-8 chunks it pays out.
        setVeins(4, 28, 6, 1, 25);
        setDrops(2, 8);
        setEndHeight(40, 75); // Draconic Evolution's own draconium is an End ore too
        addUniversalOre("Yellorium", OreRarity.EPIC);
        addAlias("Yellorite");

        // ---- AbyssalCraft coralium tiers --------------------------------------------------------------------------
        addUniversalOre("Coralium", OreRarity.RARE);
        addUniversalOre("CoraliumPearl", OreRarity.EPIC);
        addUniversalOre("PearlescentCoralium", OreRarity.EPIC);
        addUniversalOre("LiquifiedCoralium", OreRarity.EPIC);

        // ---- Gems -------------------------------------------------------------------------------------------------
        addUniversalOre("Emerald", OreRarity.RARE);
        // Vanilla emerald ore drops a finished emerald item, so it is matched by block instance (like coal/diamond) in
        // addition to the ore-dictionary matching above; mining it yields the emerald chunk.
        addVanillaBlock(Blocks.emerald_ore);
        // Kept to the mountains vanilla puts it in, and in single blocks rather than veins: 3-8 of them per chunk.
        setVeins(4, 31, 1, 6, 100);
        setBiomes("type:MOUNTAIN");
        setOverworldOnly();
        addUniversalOre("Ruby", OreRarity.RARE);
        // The gems are coloured by where they come from: red for heat and dry stone...
        setVeins(4, 32, 4, 1, 40);
        setBiomes("type:HOT", "type:MESA", "type:SANDY");
        addUniversalOre("Sapphire", OreRarity.RARE);
        // ...blue for cold and water...
        setVeins(4, 32, 4, 1, 40);
        setBiomes("type:COLD", "type:SNOWY", "type:WATER");
        addUniversalOre("Peridot", OreRarity.RARE);
        addAlias("Olivine");
        // ...and green for everything that grows.
        setVeins(4, 32, 4, 1, 40);
        setBiomes("type:FOREST", "type:JUNGLE", "type:SWAMP");
        addUniversalOre("Amethyst", OreRarity.RARE);
        addUniversalOre("Aquamarine", OreRarity.RARE);
        addUniversalOre("Onyx", OreRarity.RARE);
        addUniversalOre("Anglesite", OreRarity.RARE);
        addUniversalOre("Benitoite", OreRarity.RARE);
        // Applied Energistics 2's two quartzes. Both drop 2-4 chunks and generate from bedrock up to y=40 in every
        // dimension; plain certus is the common one (4-8 blocks a vein, many veins), charged is the rare counterpart
        // (1-2 blocks a vein, and most rolls place nothing at all). AE2 does ore-dict both ore blocks, but its charged
        // ore drops a finished crystal rather than an ItemBlock, so the blocks are pinned down by registry id as well -
        // ignored when AE2 is absent. A chunk smelts back into AE2's crystal, falling back to the usual
        // ingot/gem/dust lookup when some other mod provides the material.
        addUniversalOre("CertusQuartz", OreRarity.RARE, "crystalCertusQuartz");
        addForeignBlock("appliedenergistics2:tile.OreQuartz");
        setDrops(2, 4);
        setVeins(0, 40, 8, 2, 90);
        addUniversalOre("ChargedCertusQuartz", OreRarity.RARE, "crystalChargedCertusQuartz");
        addForeignBlock("appliedenergistics2:tile.OreQuartzCharged");
        setDrops(1, 2);
        setVeins(0, 40, 3, 1, 25);
        addUniversalOre("ArcaneCrystal", OreRarity.RARE);
        addUniversalOre("RockCrystal", OreRarity.RARE);

        // ---- Vanilla ores (drop a finished item, matched by block instead of ore dictionary) ----------------------
        // Drops, mining XP and world generation are vanilla's own; Fortune on redstone stops at 8, close to vanilla's
        // smaller bonus. A drop smelts 1:1.
        // Trailing args after smeltCount: xpDropMin, xpDropMax, minY, maxY, veinSize, veinsPerChunk, harvestLevel,
        // then the vanilla block(s).
        addVanillaOre("Coal", new ItemStack(Items.coal), 0.1f, 1, 1, 1, 0, 2, 0, 127, 16, 20, 0, Blocks.coal_ore);
        setOverworldOnly();
        addVanillaOre("Diamond", new ItemStack(Items.diamond), 0.5f, 1, 1, 1, 3, 7, 0, 15, 7, 1, 2, Blocks.diamond_ore);
        setOverworldOnly();
        addVanillaOre(
            "Redstone",
            new ItemStack(Items.redstone),
            0.1f,
            4,
            5,
            1,
            1,
            5,
            0,
            15,
            7,
            8,
            2,
            Blocks.redstone_ore,
            Blocks.lit_redstone_ore);
        ores.get(nextMeta - 1).maxDropWithFortune = 8;
        setOverworldOnly();
        addVanillaOre("Lapis", new ItemStack(Items.dye, 1, 4), 0.1f, 4, 8, 1, 2, 5, 0, 30, 6, 1, 1, Blocks.lapis_ore);
        setOverworldOnly();

        // ---- Later additions (always append; inserting mid-list would shift existing chunk metadata) ---------------
        addUniversalOre("Topaz", OreRarity.RARE); // Ruby/Sapphire/Emerald already exist above
        // Golden gem: the dry, sun-bleached biomes.
        setVeins(4, 32, 4, 1, 40);
        setBiomes("type:SANDY", "type:MESA", "type:SAVANNA");

        // Biomes O' Plenty gems (ore/gem dictionary: oreMalachite/gemMalachite, oreTanzanite/gemTanzanite).
        addUniversalOre("Malachite", OreRarity.RARE);
        // Weathered copper carbonate - it needs water working on the rock, so the wet biomes.
        setVeins(4, 36, 5, 1, 45);
        setBiomes("type:SWAMP", "type:WET", "type:JUNGLE");
        addUniversalOre("Tanzanite", OreRarity.RARE);
        // Named after the one place on Earth it occurs, in the shadow of a mountain.
        setVeins(4, 32, 4, 1, 40);
        setBiomes("type:MOUNTAIN", "type:HILLS", "type:SAVANNA");
        // Tainted Magic Shadow Ore. Expected ore-dict "oreShadow"; smelt result is matched as gem/dust/ingot Shadow.
        // If that mod uses a different ore-dictionary name, nothing breaks - the chunk simply won't match until the
        // name is added here (see addOreName/addSmeltName below).
        // "gemShadow" needs no listing here - it is one of the names derived from the ore's own name.
        addUniversalOre("Shadow", OreRarity.EPIC, "ingotShadowmetal");
        // Draconium (Draconic Evolution) already exists above as an ore-dicted chunk; only its world-gen block is new.

        // Nether quartz with vanilla's own drop, XP and generation. Args as above.
        addVanillaOre(
            "Quartz",
            new ItemStack(Items.quartz),
            0.2f,
            1,
            1,
            1,
            2,
            5,
            10,
            117,
            13,
            16,
            0,
            Blocks.quartz_ore);
        // Nether quartz stays a Nether material; the biome rule also catches modded Nether-tagged biomes, and it keeps
        // the ore out of the End, which SpawnInNether alone would not.
        setBiomes("type:NETHER");

        // ---- Thaumcraft infused ores (one per primal aspect) -------------------------------------------------------
        // Thaumcraft has no ore-dictionary name for these, so "oreInfusedAir" and friends are this mod's own; the six
        // ore blocks register under them, which also lets scanning mods find them. Thaumcraft's own infused stone is
        // metadata 1-6 of the blockCustomOre this file already pins cinnabar (0) and amber (7) down by, in aspect order
        // air, fire, water, earth, order, entropy - each drops the matching primal shard, which is what a chunk smelts
        // back into ("shardAir", ...), with the usual ingot/gem/dust lookup behind it. They all drop 2-3 shards, and
        // generate up to y=30 in every dimension.
        // Each aspect is also keyed to the ground that aspect belongs to, so a thaumaturge has to travel for a full set
        // of primal shards rather than strip-mine one hill.
        addUniversalOre("InfusedAir", OreRarity.RARE, "shardAir");
        addForeignBlock("Thaumcraft:blockCustomOre:1");
        setDrops(2, 3);
        setVeins(0, 30, 4, 1, 35);
        setBiomes("type:MOUNTAIN", "type:HILLS", "type:PLAINS");
        addUniversalOre("InfusedFire", OreRarity.RARE, "shardFire");
        addForeignBlock("Thaumcraft:blockCustomOre:2");
        setDrops(2, 3);
        setVeins(0, 30, 4, 1, 35);
        setBiomes("type:HOT", "type:NETHER", "type:MESA", "type:SANDY");
        setNetherHeight(32, 110);
        addUniversalOre("InfusedWater", OreRarity.RARE, "shardWater");
        addForeignBlock("Thaumcraft:blockCustomOre:3");
        setDrops(2, 3);
        setVeins(0, 30, 4, 1, 35);
        setBiomes("type:WATER", "type:SWAMP", "type:BEACH", "type:WET");
        addUniversalOre("InfusedEarth", OreRarity.RARE, "shardEarth");
        addForeignBlock("Thaumcraft:blockCustomOre:4");
        setDrops(2, 3);
        setVeins(0, 30, 4, 1, 35);
        setBiomes("type:FOREST", "type:JUNGLE", "type:DENSE", "type:MUSHROOM");
        addUniversalOre("InfusedOrder", OreRarity.RARE, "shardOrder");
        addForeignBlock("Thaumcraft:blockCustomOre:5");
        setDrops(2, 3);
        setVeins(0, 30, 4, 1, 35);
        setBiomes("type:MAGICAL", "type:SNOWY", "type:COLD", "type:MUSHROOM");
        addUniversalOre("InfusedEntropy", OreRarity.RARE, "shardEntropy");
        addForeignBlock("Thaumcraft:blockCustomOre:6");
        setDrops(2, 3);
        setVeins(0, 30, 4, 1, 35);
        setBiomes("type:WASTELAND", "type:DEAD", "type:SPOOKY", "type:END");
        setEndHeight(40, 75);
    }

    /** Ores that hold a finished gem, crystal or dust and give it up without a furnace, like vanilla's own. */
    private void setupFinishedDrops() {
        for (String name : new String[] { "Coal", "Diamond", "Redstone", "Lapis", "Quartz", "Emerald", "Ruby",
            "Sapphire", "Peridot", "Amethyst", "Aquamarine", "Onyx", "Anglesite", "Benitoite", "CertusQuartz",
            "ChargedCertusQuartz", "ArcaneCrystal", "RockCrystal", "Topaz", "Malachite", "Tanzanite", "Amber",
            "Crystal", "InfusedAir", "InfusedFire", "InfusedWater", "InfusedEarth", "InfusedOrder", "InfusedEntropy",
            "Dilithium", "Apatite", "Ambrosium", "Zanite", "CoraliumPearl" }) {
            find(name).dropFinishedItem = true;
        }
    }

    /** Every ore drops raw ore, except those that give up a finished item. */
    private void setupRawOre() {
        for (Ore ore : ores) ore.enableRawOre = !ore.dropFinishedItem;
    }

    /** Precious stones pay the experience of vanilla emerald and diamond. */
    private void setupGemXp() {
        for (String name : new String[] { "Emerald", "Ruby", "Sapphire", "Peridot", "Amethyst", "Aquamarine", "Onyx",
            "Benitoite", "Topaz", "Malachite", "Tanzanite" }) {
            Ore ore = find(name);
            ore.xpDropMin = 3;
            ore.xpDropMax = 7;
        }
    }

    /**
     * Weight, size, density and height of the Greg veins, taken from the ore layers of GregTech 5 whose primary ore
     * this is. Ores GregTech has no layer for, or only one above the terrain of 1.7.10, keep the values of their rarity
     * and their own height band.
     */
    private void setupGregVeins() {
        greg("Copper", 80, 24, 3, 5, 60);
        greg("Iron", 120, 24, 3, 10, 40);
        greg("Tin", 50, 24, 4);
        greg("Lead", 40, 16, 4, 5, 45);
        greg("Osmium", 10, 16, 2, 5, 30);
        greg("Aluminum", 80, 24, 3, 10, 80);
        greg("Bauxite", 80, 24, 3, 10, 80);
        greg("Silver", 40, 16, 4, 5, 45);
        greg("Nickel", 40, 16, 2, 10, 40);
        greg("Manganese", 20, 16, 2, 20, 30);
        greg("Apatite", 60, 16, 2, 40, 60);
        greg("Saltpeter", 40, 16, 3, 5, 45);
        greg("Gold", 160, 32, 2, 30, 60);
        greg("Platinum", 5, 16, 2, 40, 50);
        greg("Titanium", 16, 16, 2, 10, 70);
        greg("Tungsten", 16, 30, 2, 5, 25);
        greg("Thorium", 30, 24, 2, 10, 60);
        greg("Uranium", 20, 16, 2, 20, 30);
        greg("Desh", 30, 16, 2, 5, 40);
        greg("Iridium", 10, 16, 2, 15, 40);
        greg("Draconium", 40, 16, 1, 20, 40);
        greg("Emerald", 30, 16, 2, 5, 30);
        greg("Sapphire", 60, 16, 2, 10, 40);
        greg("Ruby", 60, 16, 2, 10, 40);
        greg("Peridot", 60, 16, 2, 10, 40);
        greg("Coal", 80, 32, 5, 30, 80);
        greg("Diamond", 40, 16, 1, 5, 20);
        greg("Redstone", 60, 24, 2, 5, 40);
        greg("Lapis", 40, 16, 4, 20, 50);
        greg("Quartz", 80, 24, 4, 40, 80);
        greg("InfusedAir", 16, 16, 2, 5, 35);
        greg("InfusedFire", 16, 16, 2, 5, 35);
        greg("InfusedWater", 16, 16, 2, 5, 35);
        greg("InfusedEarth", 16, 16, 2, 5, 35);
        greg("InfusedOrder", 16, 16, 2, 5, 35);
        greg("InfusedEntropy", 16, 16, 2, 5, 35);
    }

    private void greg(String name, int weight, int size, int density) {
        Ore ore = find(name);
        ore.gregVeinWeight = weight;
        ore.gregVeinSize = size;
        ore.gregVeinDensity = density;
    }

    private void greg(String name, int weight, int size, int density, int minY, int maxY) {
        greg(name, weight, size, density);
        Ore ore = find(name);
        ore.gregMinY = minY;
        ore.gregMaxY = maxY;
    }

    private Ore find(String name) {
        for (Ore ore : ores) {
            if (ore.name.equals(name)) return ore;
        }
        throw new IllegalArgumentException("Unknown ore " + name);
    }

}
