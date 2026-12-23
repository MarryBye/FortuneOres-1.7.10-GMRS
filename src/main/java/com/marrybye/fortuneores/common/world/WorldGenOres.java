package com.marrybye.fortuneores.common.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.config.Config;
import com.marrybye.fortuneores.common.config.VeinType;
import com.marrybye.fortuneores.common.ore.HostRock;
import com.marrybye.fortuneores.common.ore.Ore;

import cpw.mods.fml.common.IWorldGenerator;

/**
 * Generates the mod's ore blocks in every dimension, either in small veins like Minecraft's own or in the huge layered
 * veins of {@link GregVeins}. Every placed block takes the look of the rock it replaces. Writes are limited to the 2x2
 * chunks that are loaded around the populating chunk, which prevents cascading world generation.
 */
public class WorldGenOres implements IWorldGenerator {

    private static volatile List<Ore> vanillaVeinOres;
    private static volatile List<Ore> gregVeinOres;

    /** Rebuilds the cached lists of ores that generate their own veins. */
    public static synchronized void refreshOreCache() {
        List<Ore> vanilla = new ArrayList<Ore>();
        List<Ore> greg = new ArrayList<Ore>();
        for (Ore ore : FortuneOres.oreStorage) {
            if (ore.generatesVeins()) (ore.effectiveVeinType() == VeinType.GREG ? greg : vanilla).add(ore);
        }
        gregVeinOres = greg;
        vanillaVeinOres = vanilla;
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator,
        IChunkProvider chunkProvider) {
        if (vanillaVeinOres == null) refreshOreCache();
        int dim = world.provider.dimensionId;

        for (Ore ore : vanillaVeinOres) {
            if (ore.allowsDimension(dim)) generateVanillaVeins(world, random, ore, dim, chunkX, chunkZ);
        }
        List<Ore> greg = gregVeinOres;
        if (!greg.isEmpty()) GregVeins.generate(world, greg, chunkX, chunkZ);
        RockMatcher.match(world, chunkX, chunkZ);
    }

    private static void generateVanillaVeins(World world, Random random, Ore ore, int dim, int chunkX, int chunkZ) {
        int minY = ore.minYFor(dim);
        int span = ore.maxYFor(dim) - minY + 1;
        for (int i = 0; i < ore.veinsPerChunk; i++) {
            // Rarity beyond "one vein per chunk": most attempts of a rare ore place nothing at all.
            if (ore.veinChance < 100 && random.nextInt(100) >= ore.veinChance) continue;

            int x = chunkX * 16 + random.nextInt(16);
            int z = chunkZ * 16 + random.nextInt(16);
            if (!allowedInBiome(ore, world, x + 8, z + 8)) continue;

            int y = minY + random.nextInt(span);
            int placed = generateVein(world, random, x, y, z, ore, chunkX, chunkZ);
            if (placed > 0 && Config.debugLogging) {
                FortuneOres.debug(
                    "Generated %s vein in dimension %d at (%d, %d, %d): %d blocks.",
                    ore.name,
                    dim,
                    x,
                    y,
                    z,
                    placed);
            }
        }
    }

    /**
     * Whether this column sits in a biome the ore accepts. The biome comes from the world's chunk manager rather than
     * {@code World#getBiomeGenForCoords}: the manager answers straight from the biome generator, without needing the
     * chunk at that position to be loaded. A null manager or biome is treated as unrestricted.
     */
    static boolean allowedInBiome(Ore ore, World world, int x, int z) {
        if (ore.biomes.isUnrestricted()) return true;

        BiomeGenBase biome = null;
        WorldChunkManager manager = world.getWorldChunkManager();
        if (manager != null) {
            biome = manager.getBiomeGenAt(x, z);
        } else if (world.blockExists(x, 0, z)) {
            biome = world.getBiomeGenForCoords(x, z);
        }
        return ore.biomes.matches(biome);
    }

    /** Replaces the rock at this position with the ore; false when there is no rock to replace. */
    static boolean place(World world, int x, int y, int z, Ore ore) {
        if (y < 0 || y >= world.getActualHeight() || !world.blockExists(x, y, z)) return false;

        int rock = HostRock.at(world, x, y, z);
        if (rock < 0) return false;
        if (!world.setBlock(x, y, z, ore.blockFor(rock), rock % HostRock.PAGE_SIZE, 2)) return false;
        RockMatcher.remember(world, x, y, z);
        return true;
    }

    /** Places one vein with the ellipsoid shape of vanilla {@code WorldGenMinable}, clipped to the loaded chunks. */
    private static int generateVein(World world, Random rand, int x, int y, int z, Ore ore, int chunkX, int chunkZ) {
        int veinSize = ore.veinSize;
        // Vanilla's ellipsoid is too thin to reach a single block centre below size 3; vanilla places emerald directly.
        if (veinSize < 3) {
            int single = 0;
            for (int i = 0; i < veinSize; i++) if (place(world, x + 8, y + i, z + 8, ore)) single++;
            return single;
        }
        int safeMinX = chunkX * 16;
        int safeMaxX = chunkX * 16 + 31;
        int safeMinZ = chunkZ * 16;
        int safeMaxZ = chunkZ * 16 + 31;
        float f = rand.nextFloat() * (float) Math.PI;
        double d0 = (x + 8) + MathHelper.sin(f) * veinSize / 8.0F;
        double d1 = (x + 8) - MathHelper.sin(f) * veinSize / 8.0F;
        double d2 = (z + 8) + MathHelper.cos(f) * veinSize / 8.0F;
        double d3 = (z + 8) - MathHelper.cos(f) * veinSize / 8.0F;
        double d4 = y + rand.nextInt(3) - 2;
        double d5 = y + rand.nextInt(3) - 2;
        int placed = 0;

        for (int l = 0; l <= veinSize; ++l) {
            double d6 = d0 + (d1 - d0) * l / veinSize;
            double d7 = d4 + (d5 - d4) * l / veinSize;
            double d8 = d2 + (d3 - d2) * l / veinSize;
            double d9 = rand.nextDouble() * veinSize / 16.0D;
            double radius = ((MathHelper.sin((float) (l * Math.PI / veinSize)) + 1.0F) * d9 + 1.0D) / 2.0D;

            int minX = Math.max(safeMinX, MathHelper.floor_double(d6 - radius));
            int minY = MathHelper.floor_double(d7 - radius);
            int minZ = Math.max(safeMinZ, MathHelper.floor_double(d8 - radius));
            int maxX = Math.min(safeMaxX, MathHelper.floor_double(d6 + radius));
            int maxY = MathHelper.floor_double(d7 + radius);
            int maxZ = Math.min(safeMaxZ, MathHelper.floor_double(d8 + radius));

            for (int bx = minX; bx <= maxX; ++bx) {
                double dx = (bx + 0.5D - d6) / radius;
                if (dx * dx >= 1.0D) continue;

                for (int by = minY; by <= maxY; ++by) {
                    double dy = (by + 0.5D - d7) / radius;
                    if (dx * dx + dy * dy >= 1.0D) continue;

                    for (int bz = minZ; bz <= maxZ; ++bz) {
                        double dz = (bz + 0.5D - d8) / radius;
                        if (dx * dx + dy * dy + dz * dz < 1.0D && place(world, bx, by, bz, ore)) placed++;
                    }
                }
            }
        }
        return placed;
    }
}
