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
        return ores;
    }

    /**
     * World-gen and reward defaults per tier. Veins are deliberately few per chunk - the mod can have dozens of ores
     * enabled at once, so rarity is expressed through {@code veinChance} (how often an attempt places anything at all)
     * and vein size rather than through stacking veins per chunk.
     */
    public enum OreRarity {

        // xpMin, xpMax, xpSmelt, then world-gen defaults: minY, maxY, veinSize, veinsPerChunk, veinChance,
        // harvestLevel.
        COMMON(1, 4, 0.4f, 0, 80, 12, 2, 100, 1),
        UNCOMMON(2, 5, 0.6f, 0, 64, 9, 2, 70, 1),
        RARE(3, 7, 0.9f, 4, 40, 6, 1, 45, 2),
        EPIC(4, 8, 1.2f, 4, 24, 5, 1, 20, 3);

        public final int xpMin;
        public final int xpMax;
        public final float xpSmelt;
        public final int minY;
        public final int maxY;
        public final int veinSize;
        public final int veinsPerChunk;
        public final int veinChance;
        public final int harvestLevel;

        OreRarity(int xpMin, int xpMax, float xpSmelt, int minY, int maxY, int veinSize, int veinsPerChunk,
            int veinChance, int harvestLevel) {
            this.xpMin = xpMin;
            this.xpMax = xpMax;
            this.xpSmelt = xpSmelt;
            this.minY = minY;
            this.maxY = maxY;
            this.veinSize = veinSize;
            this.veinsPerChunk = veinsPerChunk;
            this.veinChance = veinChance;
            this.harvestLevel = harvestLevel;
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
     * Overrides the texture file used for the last-added ore. Needed when the texture file name differs from the
     * lower-cased ore-dictionary name (e.g. multi-word "certus_quartz" or the intentionally misspelled "mangnanese").
     */
    private void setTexture(String texture) {
        ores.get(nextMeta - 1).texture = texture;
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
     * The mod's ore catalogue. Every entry ships on as a raw ore and off as a world generator (see {@link Config}),
     * and an ore whose material the pack does not provide drops out on its own, which is why every ore carries a full
     * set of world-gen defaults for the day a player switches its generation on.
     *
     * <p>
     * The shipped balance: the ores a modpack's progression is built on (coal, iron, copper, tin, aluminium, osmium,
     * gold, redstone, lapis, diamond, the certus quartzes, draconium) generate in every biome, and only their vein size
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
        setVeins(0, 80, 10, 2, 100);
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
        setTexture("mangnanese"); // texture ships under the misspelled "mangnanese" file name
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
        setVeins(0, 34, 8, 1, 70);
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
        setTexture("crimson_iron");
        addUniversalOre("DeepIron", OreRarity.RARE);
        setTexture("deep_iron");
        addUniversalOre("ShadowIron", OreRarity.RARE);
        setTexture("shadow_iron");
        addUniversalOre("AstralSilver", OreRarity.RARE);
        setTexture("astral_silver");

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
        setTexture("viroxores");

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
        setTexture("astral_starmetal");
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
        setTexture("coralium_pearl");
        addUniversalOre("PearlescentCoralium", OreRarity.EPIC);
        setTexture("pearlescent_coralium");
        addUniversalOre("LiquifiedCoralium", OreRarity.EPIC);
        setTexture("liquified_coralium");

        // ---- Gems -------------------------------------------------------------------------------------------------
        addUniversalOre("Emerald", OreRarity.RARE);
        // Vanilla emerald ore drops a finished emerald item, so it is matched by block instance (like coal/diamond) in
        // addition to the ore-dictionary matching above; mining it yields the emerald chunk.
        addVanillaBlock(Blocks.emerald_ore);
        // Kept to the mountains vanilla puts it in, and in single blocks rather than veins (size 3 lands 1-2).
        setVeins(4, 34, 3, 1, 50);
        setBiomes("type:MOUNTAIN", "type:HILLS");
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
        setTexture("certus_quartz");
        addForeignBlock("appliedenergistics2:tile.OreQuartz");
        setDrops(2, 4);
        setVeins(0, 40, 8, 2, 90);
        addUniversalOre("ChargedCertusQuartz", OreRarity.RARE, "crystalChargedCertusQuartz");
        setTexture("charged_certus_quartz");
        addForeignBlock("appliedenergistics2:tile.OreQuartzCharged");
        setDrops(1, 2);
        setVeins(0, 40, 3, 1, 25);
        addUniversalOre("ArcaneCrystal", OreRarity.RARE);
        setTexture("arcane_crystal");
        addUniversalOre("RockCrystal", OreRarity.RARE);
        setTexture("rock_crystal");

        // ---- Vanilla ores (drop a finished item, matched by block instead of ore dictionary) ----------------------
        // A chunk always smelts 1:1; the "how many" lives on the drop side as a random range, so redstone/lapis get a
        // genuine 4-8 spread (impossible with a fixed furnace recipe) that also scales with Fortune. Diamond and coal
        // drop a single chunk. All four ranges plus a deterministic SmeltCount multiplier are overridable in the
        // config.
        // Trailing args after smeltCount: xpDropMin, xpDropMax, minY, maxY, veinSize, veinsPerChunk, harvestLevel,
        // then the vanilla block(s). Mining XP mirrors vanilla; the vein tuning is the mod's historical world-gen.
        // The vanilla four are the backbone, so they keep vanilla's height bands and stay in every biome; only the vein
        // counts are brought in line with the rest of the mod (few attempts per chunk, rarity through the chance).
        addVanillaOre("Coal", new ItemStack(Items.coal), 0.1f, 1, 1, 1, 0, 2, 0, 128, 12, 2, 0, Blocks.coal_ore);
        addVanillaOre("Diamond", new ItemStack(Items.diamond), 0.5f, 1, 1, 1, 3, 7, 1, 16, 6, 1, 2, Blocks.diamond_ore);
        setVeinChance(60);
        addVanillaOre(
            "Redstone",
            new ItemStack(Items.redstone),
            0.1f,
            2,
            8,
            1,
            1,
            5,
            1,
            16,
            8,
            1,
            2,
            Blocks.redstone_ore,
            Blocks.lit_redstone_ore);
        setVeinChance(80);
        addVanillaOre("Lapis", new ItemStack(Items.dye, 1, 4), 0.1f, 2, 8, 1, 2, 5, 1, 31, 7, 1, 1, Blocks.lapis_ore);
        setVeinChance(60);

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

        // Nether Quartz - the mod's own ore/chunk (overworld, deepslate, nether and end variants, like every ore now).
        // Its chunk drops 1-2 per block before Fortune, grants mining XP and smelts into a single vanilla quartz. It is
        // also matched to the vanilla nether-quartz ore block, so if foreign ore generation is re-enabled, mining that
        // block yields our chunk too. Args after smeltCount: xpDropMin, xpDropMax, minY, maxY, veinSize, veinsPerChunk,
        // harvestLevel, then the vanilla block(s).
        addVanillaOre("Quartz", new ItemStack(Items.quartz), 0.2f, 1, 2, 1, 2, 5, 10, 118, 12, 2, 0, Blocks.quartz_ore);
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
        setTexture("infused_air");
        addForeignBlock("Thaumcraft:blockCustomOre:1");
        setDrops(2, 3);
        setVeins(0, 30, 4, 1, 35);
        setBiomes("type:MOUNTAIN", "type:HILLS", "type:PLAINS");
        addUniversalOre("InfusedFire", OreRarity.RARE, "shardFire");
        setTexture("infused_fire");
        addForeignBlock("Thaumcraft:blockCustomOre:2");
        setDrops(2, 3);
        setVeins(0, 30, 4, 1, 35);
        setBiomes("type:HOT", "type:NETHER", "type:MESA", "type:SANDY");
        setNetherHeight(32, 110);
        addUniversalOre("InfusedWater", OreRarity.RARE, "shardWater");
        setTexture("infused_water");
        addForeignBlock("Thaumcraft:blockCustomOre:3");
        setDrops(2, 3);
        setVeins(0, 30, 4, 1, 35);
        setBiomes("type:WATER", "type:SWAMP", "type:BEACH", "type:WET");
        addUniversalOre("InfusedEarth", OreRarity.RARE, "shardEarth");
        setTexture("infused_earth");
        addForeignBlock("Thaumcraft:blockCustomOre:4");
        setDrops(2, 3);
        setVeins(0, 30, 4, 1, 35);
        setBiomes("type:FOREST", "type:JUNGLE", "type:DENSE", "type:MUSHROOM");
        addUniversalOre("InfusedOrder", OreRarity.RARE, "shardOrder");
        setTexture("infused_order");
        addForeignBlock("Thaumcraft:blockCustomOre:5");
        setDrops(2, 3);
        setVeins(0, 30, 4, 1, 35);
        setBiomes("type:MAGICAL", "type:SNOWY", "type:COLD", "type:MUSHROOM");
        addUniversalOre("InfusedEntropy", OreRarity.RARE, "shardEntropy");
        setTexture("infused_entropy");
        addForeignBlock("Thaumcraft:blockCustomOre:6");
        setDrops(2, 3);
        setVeins(0, 30, 4, 1, 35);
        setBiomes("type:WASTELAND", "type:DEAD", "type:SPOOKY", "type:END");
        setEndHeight(40, 75);

        // Snapshot the shipped values before Config reads the file, so the in-game screen can reset to them.
        for (Ore ore : ores) ore.captureDefaults();
    }

}
