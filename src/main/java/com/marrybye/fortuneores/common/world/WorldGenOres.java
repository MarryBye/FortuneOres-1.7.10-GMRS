package com.marrybye.fortuneores.common.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.config.Config;
import com.marrybye.fortuneores.common.ore.BlockFortuneOre;
import com.marrybye.fortuneores.common.ore.Ore;
import com.marrybye.fortuneores.common.ore.OreHost;

import cpw.mods.fml.common.IWorldGenerator;

/**
 * Generates the mod's ore blocks in every dimension. Each vein is placed once with a host-aware sphere: for every block
 * it would fill it looks at what is already there and swaps in the matching variant - stone gets the stone-hosted ore,
 * the configured deepslate block the deepslate-hosted ore, netherrack the Nether variant and end stone the End variant.
 * Writes are limited to the safe 2x2 chunk area around the generating chunk and never touch unloaded chunks, which
 * prevents cascading world generation.
 */
public class WorldGenOres implements IWorldGenerator {

    private static volatile List<Ore> generatingOres;

    /** Rebuilds the cached list of ores that generate their own veins. */
    public static synchronized void refreshOreCache() {
        List<Ore> list = new ArrayList<Ore>();
        for (Ore ore : FortuneOres.oreStorage) {
            if (ore.generates()) list.add(ore);
        }
        generatingOres = list;
    }

    private static List<Ore> getGeneratingOres() {
        List<Ore> list = generatingOres;
        if (list == null) {
            refreshOreCache();
            list = generatingOres;
        }
        return list;
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator,
        IChunkProvider chunkProvider) {
        int dim = world.provider.dimensionId;

        for (Ore ore : getGeneratingOres()) {
            if (!ore.generates()) continue;
            if (!ore.allowsDimension(dim)) continue;

            int minY = ore.minYFor(dim);
            int maxY = ore.maxYFor(dim);
            int span = Math.max(1, maxY - minY + 1);
            for (int i = 0; i < ore.veinsPerChunk; i++) {
                // Rarity beyond "one vein per chunk": most attempts of a rare ore place nothing at all.
                if (ore.veinChance < 100 && random.nextInt(100) >= ore.veinChance) continue;

                int x = chunkX * 16 + random.nextInt(16);
                int z = chunkZ * 16 + random.nextInt(16);
                if (!allowedInBiome(ore, world, x + 8, z + 8)) continue;

                int y = minY + random.nextInt(span);
                int placed = generateVein(world, random, x, y, z, ore, ore.veinSize, dim, chunkX, chunkZ);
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
    }

    /**
     * Whether the vein's own column sits in a biome the ore accepts. The biome comes from the world's chunk manager
     * rather than {@code World#getBiomeGenForCoords}: a vein may start near a chunk border and the manager answers
     * straight from the biome generator, without needing the chunk at that position to be loaded. A null manager or
     * biome is treated as unrestricted.
     */
    private boolean allowedInBiome(Ore ore, World world, int centerX, int centerZ) {
        if (ore.biomes.isUnrestricted()) return true;

        BiomeGenBase biome = null;
        WorldChunkManager manager = world.getWorldChunkManager();
        if (manager != null) {
            biome = manager.getBiomeGenAt(centerX, centerZ);
        } else if (world.blockExists(centerX, 0, centerZ)) {
            biome = world.getBiomeGenForCoords(centerX, centerZ);
        }
        return ore.biomes.matches(biome);
    }

    /**
     * Places one ore vein, choosing the block variant per position. Mirrors the ellipsoid shape of vanilla
     * {@code WorldGenMinable}, but clips every position to the safe area of the generating chunk and skips unloaded
     * chunks so populated neighbours are never asked to generate.
     */
    private int generateVein(World world, Random rand, int x, int y, int z, Ore ore, int veinSize, int dim, int chunkX,
        int chunkZ) {
        int offset = ore.meta % BlockFortuneOre.GROUP_SIZE;
        int safeMinX = chunkX * 16;
        int safeMaxX = chunkX * 16 + 31;
        int safeMinZ = chunkZ * 16;
        int safeMaxZ = chunkZ * 16 + 31;
        int maxHeight = world.getActualHeight() - 1;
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
            double d10 = (MathHelper.sin((float) (l * Math.PI / veinSize)) + 1.0F) * d9 + 1.0D;
            double d11 = (MathHelper.sin((float) (l * Math.PI / veinSize)) + 1.0F) * d9 + 1.0D;

            int minX = MathHelper.floor_double(d6 - d10 / 2.0D);
            int minY = MathHelper.floor_double(d7 - d11 / 2.0D);
            int minZ = MathHelper.floor_double(d8 - d10 / 2.0D);
            int maxX = MathHelper.floor_double(d6 + d10 / 2.0D);
            int maxY = MathHelper.floor_double(d7 + d11 / 2.0D);
            int maxZ = MathHelper.floor_double(d8 + d10 / 2.0D);

            for (int bx = minX; bx <= maxX; ++bx) {
                if (bx < safeMinX || bx > safeMaxX) continue;
                double dx = (bx + 0.5D - d6) / (d10 / 2.0D);
                if (dx * dx >= 1.0D) continue;

                for (int by = minY; by <= maxY; ++by) {
                    if (by < 0 || by > maxHeight) continue;
                    double dy = (by + 0.5D - d7) / (d11 / 2.0D);
                    if (dx * dx + dy * dy >= 1.0D) continue;

                    for (int bz = minZ; bz <= maxZ; ++bz) {
                        if (bz < safeMinZ || bz > safeMaxZ) continue;
                        double dz = (bz + 0.5D - d8) / (d10 / 2.0D);
                        if (dx * dx + dy * dy + dz * dz >= 1.0D) continue;
                        if (!world.blockExists(bx, by, bz)) continue;

                        Block existing = world.getBlock(bx, by, bz);
                        OreHost host = hostFor(existing, by, dim, ore);
                        if (host == null || !ore.usesHost(host)) continue;

                        Block oreBlock = host.blockFor(ore);
                        if (oreBlock != null) {
                            world.setBlock(bx, by, bz, oreBlock, offset, 2);
                            placed++;
                        }
                    }
                }
            }
        }
        return placed;
    }

    /**
     * Returns the ore host matching the existing terrain block, or {@code null} when the block is not a host.
     * Netherrack and end stone choose their host in any dimension; ordinary stone only turns into deepslate ore in the
     * Overworld when the configured deepslate host exists and the ore has a deepslate block, never in modded stone
     * dimensions.
     */
    private OreHost hostFor(Block existing, int y, int dim, Ore ore) {
        if (existing == Blocks.netherrack) return OreHost.NETHERRACK;
        if (existing == Blocks.end_stone) return OreHost.ENDSTONE;
        if (FortuneOres.deepslateBlock != null && existing == FortuneOres.deepslateBlock) return OreHost.DEEPSLATE;
        if (existing == Blocks.stone) {
            boolean deepslate = dim == 0 && FortuneOres.deepslateBlock != null && y <= Config.deepslateMaxY;
            if (deepslate && ore.usesHost(OreHost.DEEPSLATE)) return OreHost.DEEPSLATE;
            return OreHost.STONE;
        }
        return null;
    }
}
