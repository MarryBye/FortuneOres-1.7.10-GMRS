package com.marrybye.fortuneores.common.ore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.marrybye.fortuneores.common.config.PatternAnimation;

/**
 * Default patterns, colour and animation of every ore. The patterns are colourless textures shared by all ores
 * ({@code textures/blocks/pattern_<number>.png} and {@code textures/items/raw_<number>.png}, built by
 * {@code tools/BuildPatterns.java}); the colours are the mean
 * colours of the ores' former textures. Every value can be changed in the config.
 */
public final class OreLooks {

    /** Patterns shipped with the mod, numbered from 1. */
    public static final int PATTERN_COUNT = 20;
    /** Raw ore patterns: 1-8 lumps, 9-19 crystals, 20-22 gems, 23 dust, 24 scrap. */
    public static final int RAW_PATTERN_COUNT = 24;

    private final Map<String, Ore> ores = new HashMap<String, Ore>();

    private OreLooks(List<Ore> list) {
        for (Ore ore : list) ores.put(ore.name, ore);
    }

    static void apply(List<Ore> list) {
        new OreLooks(list).apply();
    }

    private void look(String name, int pattern, int rawPattern, int color) {
        look(name, pattern, rawPattern, color, PatternAnimation.NONE);
    }

    private void look(String name, int pattern, int rawPattern, int color, PatternAnimation animation) {
        Ore ore = ores.get(name);
        ore.texturePattern = pattern;
        ore.rawTexturePattern = rawPattern;
        ore.textureColor = color;
        ore.textureAnimation = animation;
    }

    private void apply() {
        look("Copper", 3, 3, 0xE07B4F);
        look("Iron", 1, 1, 0xD8AF93);
        look("Tin", 16, 2, 0x85A9C8);
        look("Lead", 1, 4, 0x7D97AB);
        look("Osmium", 3, 1, 0xA4B8C7);
        look("Aluminum", 13, 1, 0xB66744);
        look("Bauxite", 2, 3, 0xBC713F);
        look("Silicon", 7, 7, 0x646D74);
        look("Cheese", 8, 5, 0xD8A52E);
        look("Fossil", 15, 4, 0xAE977E);
        look("Silver", 4, 7, 0x91B9D6);
        look("Nickel", 17, 3, 0xDACA9A);
        look("Zinc", 20, 1, 0x81937A);
        look("Boron", 20, 1, 0x585E7E);
        look("Lithium", 18, 4, 0xA1A1A1);
        look("Magnesium", 14, 4, 0x70664D);
        look("Manganese", 1, 4, 0xA19FAA);
        look("Cinnabar", 19, 12, 0x581313);
        look("Pyrite", 19, 8, 0xD8B95A);
        look("Apatite", 5, 9, 0x69A9B4);
        look("Saltpeter", 14, 23, 0xEBDBB0);
        look("Potash", 2, 5, 0xEBAD6A);
        look("Amber", 10, 8, 0xDF931E);
        look("Biotite", 7, 5, 0x4C4135);
        look("Linium", 6, 9, 0x68ABD0);
        look("Crystal", 10, 15, 0xC5E1EB);
        look("Dark", 8, 6, 0x4A3E5A);
        look("Gold", 4, 2, 0xD69D24);
        look("Platinum", 4, 7, 0xCAD5DA);
        look("Titanium", 3, 1, 0x547D97);
        look("Tungsten", 19, 7, 0x3A4248);
        look("Cobalt", 14, 6, 0x0C3888);
        look("Ardite", 15, 5, 0x9D812A);
        look("Thorium", 17, 4, 0x734A3C);
        look("Uranium", 6, 2, 0x667A56);
        look("Rutile", 16, 11, 0x8E6D4F);
        look("Dilithium", 10, 18, 0xC4A7A2);
        look("Lutetium", 3, 5, 0xD7CB84);
        look("Adamantium", 3, 15, 0x00A001);
        look("CrimsonIron", 4, 3, 0xD36C7C);
        look("DeepIron", 16, 1, 0x71808B);
        look("ShadowIron", 20, 6, 0x636374);
        look("AstralSilver", 17, 7, 0x70C6E1);
        look("Carmot", 13, 1, 0xCD8E51);
        look("Ignatius", 1, 3, 0xEB8E5B);
        look("Midasium", 3, 2, 0xEBB754);
        look("Kalendrite", 4, 1, 0x8E59B5);
        look("Alduorite", 16, 4, 0x7BCCDB);
        look("Ceruclase", 20, 7, 0x809BBE);
        look("Oureclase", 17, 3, 0x449280);
        look("Infuscolium", 13, 6, 0x8E4A8E);
        look("Eximite", 1, 3, 0x3D887C);
        look("Meutoite", 3, 4, 0x716790);
        look("Rubracium", 4, 4, 0xAA5051);
        look("Promethium", 16, 2, 0x5F9D64);
        look("Pyridium", 20, 1, 0xDB823A);
        look("Vulcanite", 17, 3, 0xE6805A);
        look("Neridium", 13, 6, 0xCF6CB5);
        look("Abyssalnite", 1, 6, 0x5122B2);
        look("Ambrosium", 18, 8, 0xEBC069);
        look("Atlarus", 3, 7, 0xEBC357);
        look("Cincinnasite", 4, 1, 0x8B483B);
        look("Foulite", 16, 5, 0x83A23D);
        look("Lemurite", 20, 10, 0xCFCCA9);
        look("Zanite", 9, 9, 0x9678BE);
        look("Gravitite", 17, 13, 0xC85CE1);
        look("Desh", 13, 4, 0x958A7F);
        look("Resonating", 1, 12, 0xD1585A);
        look("Rune", 15, 21, 0x8769C8);
        look("Solar", 3, 2, 0xEBC249);
        look("Virox", 4, 5, 0x8ABD44);
        look("Iridium", 3, 7, 0xB1B0AB);
        look("Mithril", 4, 2, 0x91A9F0);
        look("Orichalcum", 16, 3, 0x7BAE8F);
        look("Adamantine", 20, 6, 0xCD5154);
        look("Sanguinite", 17, 12, 0xB02E3D);
        look("Starsteel", 13, 7, 0x807783);
        look("AstralStarmetal", 1, 21, 0x1E37B0);
        look("Draconium", 6, 14, 0x7255AC);
        look("Yellorium", 3, 2, 0xEBD13F);
        look("Coralium", 19, 13, 0x529B7A);
        look("CoraliumPearl", 11, 20, 0x4DA78C);
        look("PearlescentCoralium", 14, 17, 0x67E6B8);
        look("LiquifiedCoralium", 2, 8, 0x5CE1BE);
        look("Emerald", 6, 20, 0x27BC54);
        look("Ruby", 7, 13, 0xD11834);
        look("Sapphire", 7, 20, 0x0E39C7);
        look("Peridot", 18, 20, 0x89AC46);
        look("Amethyst", 10, 18, 0xD053FA);
        look("Aquamarine", 5, 11, 0x1D8DEB);
        look("Onyx", 6, 6, 0x63636F);
        look("Anglesite", 10, 10, 0xEBD38A);
        look("Benitoite", 18, 17, 0x5A8ACC);
        look("CertusQuartz", 11, 19, 0xA9C0D9);
        look("ChargedCertusQuartz", 11, 19, 0x90DCF5, PatternAnimation.PULSE);
        look("ArcaneCrystal", 9, 16, 0xD8DDE8);
        look("RockCrystal", 11, 16, 0x99CDDD);
        look("Coal", 2, 4, 0x323330);
        look("Diamond", 5, 9, 0x5DECF5);
        look("Redstone", 8, 13, 0xBF2525);
        look("Lapis", 7, 22, 0x1C45A8);
        look("Topaz", 18, 13, 0xC67535);
        look("Malachite", 8, 20, 0x07AA7A);
        look("Tanzanite", 8, 11, 0x7529BD);
        look("Shadow", 7, 24, 0x655182);
        look("Quartz", 9, 10, 0xB0A18E);
        look("InfusedAir", 12, 15, 0xDFD81D, PatternAnimation.PULSE);
        look("InfusedFire", 12, 15, 0xC10604, PatternAnimation.PULSE);
        look("InfusedWater", 12, 15, 0x004AAE, PatternAnimation.PULSE);
        look("InfusedEarth", 12, 15, 0x0B7703, PatternAnimation.PULSE);
        look("InfusedOrder", 12, 15, 0xAC9BA4, PatternAnimation.PULSE);
        look("InfusedEntropy", 12, 15, 0x4A4550, PatternAnimation.PULSE);
    }
}
