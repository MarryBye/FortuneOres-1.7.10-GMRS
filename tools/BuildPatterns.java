import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

/**
 * Turns the coloured ore overlays in tools/texture_input/overlays and the raw ore items in tools/texture_input/raw into
 * the colourless patterns the mod tints at runtime. The mean brightness of a pattern is moved to 128, which is where the mod shows an ore's configured colour
 * unchanged, and the contrast is stretched so that every pattern shades equally well.
 *
 * Run from the repository root: java tools/BuildPatterns.java
 */
public class BuildPatterns {

    /** The position in this list is the pattern number in the config; only ever append. */
    private static final String[] PATTERNS = { "iron", "coal", "copper", "gold", "diamond", "emerald", "lapis",
        "redstone", "quartz", "amethyst", "certus_quartz", "infused_air", "aluminum", "cobalt", "ardite", "tin", "nickel",
        "topaz", "tungsten", "zinc" };

    /** Raw ore items, numbered the same way: 1-8 lumps, 9-19 crystals, 20-22 gems, 23 dust, 24 scrap. */
    private static final String[] RAW_PATTERNS = { "mojang_raw_iron", "mojang_raw_gold", "mojang_raw_copper", "iron",
        "ardite", "abyssalnite", "platinum", "mojang_resin_clump", "diamond", "mojang_quartz", "aquamarine", "cinnabar",
        "redstone", "draconium", "crystal", "arcane_crystal", "mojang_prismarine_crystals", "mojang_amethyst_shard",
        "certus_quartz", "sapphire", "astral_starmetal", "mojang_lapis_lazuli", "mojang_glowstone_dust",
        "mojang_netherite_scrap" };

    private static final double DARKEST = 48;
    private static final double BRIGHTEST = 232;

    public static void main(String[] args) throws IOException {
        build(PATTERNS, "tools/texture_input/overlays", "blocks/pattern_");
        build(RAW_PATTERNS, "tools/texture_input/raw", "items/raw_");
    }

    private static void build(String[] names, String input, String output) throws IOException {
        for (int i = 0; i < names.length; i++) {
            BufferedImage pattern = toPattern(ImageIO.read(new File(input, names[i] + ".png")));
            File file = new File("src/main/resources/assets/fortuneores/textures/" + output + (i + 1) + ".png");
            ImageIO.write(pattern, "png", file);
        }
        System.out.println(names.length + " patterns written to " + output);
    }

    private static BufferedImage toPattern(BufferedImage overlay) {
        int width = overlay.getWidth();
        int height = overlay.getHeight();
        double sum = 0;
        double min = 255;
        double max = 0;
        int pixels = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = overlay.getRGB(x, y);
                if (argb >>> 24 == 0) continue;
                double light = brightness(argb);
                sum += light;
                min = Math.min(min, light);
                max = Math.max(max, light);
                pixels++;
            }
        }
        double mean = sum / pixels;

        BufferedImage pattern = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = overlay.getRGB(x, y);
                if (argb >>> 24 == 0) continue;
                double light = brightness(argb);
                double gray = 128;
                if (light < mean) gray -= (128 - DARKEST) * (mean - light) / (mean - min);
                if (light > mean) gray += (BRIGHTEST - 128) * (light - mean) / (max - mean);
                pattern.setRGB(x, y, argb & 0xFF000000 | (int) Math.round(gray) * 0x010101);
            }
        }
        return pattern;
    }

    private static double brightness(int argb) {
        return 0.299 * (argb >> 16 & 255) + 0.587 * (argb >> 8 & 255) + 0.114 * (argb & 255);
    }
}
