package com.marrybye.fortuneores.common.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.world.World;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.config.Config;
import com.marrybye.fortuneores.common.ore.Ore;

/**
 * Huge layered veins modelled on GregTech 5's ore layers: the world is split into cells of a few chunks, each cell
 * holds at most one vein, and the vein's ore is drawn by weight from everything allowed there. A vein is a flat slab
 * seven blocks thick that reaches 16-32 blocks past its seed chunk and thins out from its middle axes.
 *
 * <p>
 * GregTech fills a slab with a mix of up to four ores. This mod has no such mixes, so a vein holds a single ore, the
 * way GregTech's own lignite and oilsand veins do.
 *
 * <p>
 * Everything about a vein follows from the world seed and its cell. A populating chunk can therefore draw its own
 * part of a vein without asking for, or loading, the chunks holding the rest.
 */
final class GregVeins {

    private static final int LAYERS = 7;

    private GregVeins() {}

    static void generate(World world, List<Ore> ores, int chunkX, int chunkZ) {
        int reach = 0;
        for (Ore ore : ores) reach = Math.max(reach, ore.gregVeinSize);
        // This chunk fills the 16x16 columns from +8 to +23, like vanilla decoration does.
        int range = (reach + 8 + 15) / 16 + 1;
        int spacing = Config.gregVeinSpacing;

        for (int seedX = chunkX - range; seedX <= chunkX + range; seedX++) {
            if (Math.floorMod(seedX, spacing) != spacing / 2) continue;
            for (int seedZ = chunkZ - range; seedZ <= chunkZ + range; seedZ++) {
                if (Math.floorMod(seedZ, spacing) != spacing / 2) continue;
                generateVein(world, ores, chunkX, chunkZ, seedX, seedZ);
            }
        }
    }

    private static void generateVein(World world, List<Ore> ores, int chunkX, int chunkZ, int seedX, int seedZ) {
        int dim = world.provider.dimensionId;
        Random vein = new Random(mix(mix(mix(world.getSeed(), dim), seedX), seedZ));
        if (vein.nextInt(100) >= Config.gregVeinChance) return;

        Ore ore = pick(world, ores, vein, dim, seedX * 16 + 8, seedZ * 16 + 8);
        if (ore == null) return;

        int minY = ore.gregMinYFor(dim);
        int bottom = minY + vein.nextInt(Math.max(1, ore.gregMaxYFor(dim) - minY - LAYERS + 2));
        int west = seedX * 16 - vein.nextInt(ore.gregVeinSize);
        int east = seedX * 16 + 16 + vein.nextInt(ore.gregVeinSize);
        int north = seedZ * 16 - vein.nextInt(ore.gregVeinSize);
        int south = seedZ * 16 + 16 + vein.nextInt(ore.gregVeinSize);

        int fromX = Math.max(west, chunkX * 16 + 8);
        int toX = Math.min(east, chunkX * 16 + 24);
        int fromZ = Math.max(north, chunkZ * 16 + 8);
        int toZ = Math.min(south, chunkZ * 16 + 24);
        if (fromX >= toX || fromZ >= toZ) return;

        // Thinner the further this chunk is from the seed, exactly as GregTech lowers its local density.
        int awayX = chunkX - seedX;
        int awayZ = chunkZ - seedZ;
        int density = Math.max(1, ore.gregVeinDensity / (int) Math.sqrt(2 + awayX * awayX + awayZ * awayZ));
        Random scatter = new Random(mix(mix(vein.nextLong(), chunkX), chunkZ));
        int placed = 0;
        for (int y = bottom; y < bottom + LAYERS; y++) {
            for (int x = fromX; x < toX; x++) {
                int oddsX = Math.max(1, Math.max(x - west, east - x) / density);
                for (int z = fromZ; z < toZ; z++) {
                    int oddsZ = Math.max(1, Math.max(z - north, south - z) / density);
                    if (scatter.nextInt(oddsZ) != 0 && scatter.nextInt(oddsX) != 0) continue;
                    if (WorldGenOres.place(world, x, y, z, ore)) placed++;
                }
            }
        }
        if (placed > 0 && Config.debugLogging) {
            FortuneOres.debug(
                "Generated %d blocks of the %s Greg vein seeded at chunk (%d, %d) in dimension %d, height %d.",
                placed,
                ore.name,
                seedX,
                seedZ,
                dim,
                bottom);
        }
    }

    /** Draws an ore by weight among those allowed in this dimension and in the biome at the middle of the vein. */
    private static Ore pick(World world, List<Ore> ores, Random random, int dim, int centerX, int centerZ) {
        List<Ore> candidates = new ArrayList<Ore>();
        int total = 0;
        for (Ore ore : ores) {
            if (ore.gregVeinWeight <= 0 || !ore.allowsDimension(dim)) continue;
            if (!WorldGenOres.allowedInBiome(ore, world, centerX, centerZ)) continue;
            candidates.add(ore);
            total += ore.gregVeinWeight;
        }
        if (total == 0) return null;

        int roll = random.nextInt(total);
        for (Ore ore : candidates) {
            roll -= ore.gregVeinWeight;
            if (roll < 0) return ore;
        }
        return null;
    }

    /** SplitMix64 step: neighbouring cells must not get related random numbers. */
    private static long mix(long seed, long value) {
        long h = seed * 0x9E3779B97F4A7C15L + value;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }
}
