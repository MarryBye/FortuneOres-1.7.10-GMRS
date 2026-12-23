package com.marrybye.fortuneores.client;

import java.awt.image.BufferedImage;

import com.marrybye.fortuneores.common.config.PatternAnimation;

/**
 * Tints a colourless ore pattern and paints it over a rock texture, or over nothing for raw ore. Plain image maths,
 * independent of the game.
 */
public final class OreTextureComposer {

    private static final int FRAMES = 16;
    /** How far the brightest frame moves a pixel towards white. */
    private static final double GLOW = 0.55D;
    /** How far the brightest pixel of a pattern moves the ore's colour towards white. */
    private static final double HIGHLIGHT = 0.75D;

    private OreTextureComposer() {}

    /**
     * Returns the finished texture: one square frame, or a vertical strip of frames when the pattern is animated. Of an
     * animated rock only the first frame is used; without a rock the background stays transparent. Textures of
     * different resolution are brought to the larger one.
     */
    public static BufferedImage compose(BufferedImage rock, BufferedImage pattern, int color,
        PatternAnimation animation) {
        int size = rock == null ? pattern.getWidth() : Math.max(rock.getWidth(), pattern.getWidth());
        int frames = animation == PatternAnimation.NONE ? 1 : FRAMES;
        BufferedImage result = new BufferedImage(size, size * frames, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int base = rock == null ? 0 : sample(rock, x, y, size);
                int shade = sample(pattern, x, y, size);
                int alpha = shade >>> 24;
                int ore = tint(shade & 0xFF, color);
                for (int frame = 0; frame < frames; frame++) {
                    double glow = GLOW * glow(animation, frame, (x + y) / (2.0D * size));
                    int pixel = lighten(ore, glow);
                    result.setRGB(x, y + frame * size, rock == null ? alpha << 24 | pixel : blend(base, pixel, alpha));
                }
            }
        }
        return result;
    }

    /** Brightness of a pixel in a frame, 0-1; {@code diagonal} is its position between two opposite corners, 0-1. */
    private static double glow(PatternAnimation animation, int frame, double diagonal) {
        double phase = (double) frame / FRAMES;
        switch (animation) {
            case PULSE:
                return 0.5D - 0.5D * Math.cos(2.0D * Math.PI * phase);
            case SHIMMER:
                // The glint enters and leaves fully outside the texture, so the loop has no jump.
                double distance = (phase * 1.6D - 0.3D - diagonal) / 0.15D;
                return Math.exp(-distance * distance);
            default:
                return 0.0D;
        }
    }

    /** A pattern brightness of 128 is the colour itself, darker shades it and brighter moves it towards white. */
    private static int tint(int gray, int color) {
        if (gray >= 128) return lighten(color, HIGHLIGHT * (gray - 128) / 127.0D);
        double factor = gray / 128.0D;
        return rgb((color >> 16 & 255) * factor, (color >> 8 & 255) * factor, (color & 255) * factor);
    }

    private static int lighten(int color, double amount) {
        int r = color >> 16 & 255;
        int g = color >> 8 & 255;
        int b = color & 255;
        return rgb(r + (255 - r) * amount, g + (255 - g) * amount, b + (255 - b) * amount);
    }

    private static int blend(int base, int over, int alpha) {
        double a = alpha / 255.0D;
        return rgb(
            (base >> 16 & 255) * (1 - a) + (over >> 16 & 255) * a,
            (base >> 8 & 255) * (1 - a) + (over >> 8 & 255) * a,
            (base & 255) * (1 - a) + (over & 255) * a) | 0xFF000000;
    }

    private static int rgb(double r, double g, double b) {
        return (int) Math.round(r) << 16 | (int) Math.round(g) << 8 | (int) Math.round(b);
    }

    /** Reads the first square frame of an image as if it were {@code size} pixels wide. */
    private static int sample(BufferedImage image, int x, int y, int size) {
        int width = image.getWidth();
        return image.getRGB(x * width / size, Math.min(y * width / size, image.getHeight() - 1));
    }
}
