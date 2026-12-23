package com.marrybye.fortuneores.common.world;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.fortuneores.common.ore.BlockFortuneOre;
import com.marrybye.fortuneores.common.ore.HostRock;

import gnu.trove.list.array.TIntArrayList;

/**
 * Keeps freshly generated ore in step with its surroundings. Decoration of a chunk reaches into its neighbours, so a
 * blob of granite or a sulfur cave may replace the stone around an ore that was placed a moment earlier. Every
 * populating chunk therefore looks again at the ore recently placed within its reach. Only new ore is ever touched;
 * nothing changes once the area has been generated.
 */
final class RockMatcher {

    /** Chunks remembered per world. A chunk's neighbours normally populate right after it. */
    private static final int MAX_CHUNKS = 512;
    private static final Map<World, Map<Long, TIntArrayList>> RECENT = new WeakHashMap<World, Map<Long, TIntArrayList>>();

    private RockMatcher() {}

    static void remember(World world, int x, int y, int z) {
        Map<Long, TIntArrayList> chunks = RECENT.get(world);
        if (chunks == null) {
            chunks = new LinkedHashMap<Long, TIntArrayList>() {

                @Override
                protected boolean removeEldestEntry(Map.Entry<Long, TIntArrayList> eldest) {
                    return size() > MAX_CHUNKS;
                }
            };
            RECENT.put(world, chunks);
        }
        long key = key(x >> 4, z >> 4);
        TIntArrayList positions = chunks.get(key);
        if (positions == null) {
            positions = new TIntArrayList();
            chunks.put(key, positions);
        }
        positions.add(y << 8 | (z & 15) << 4 | x & 15);
    }

    /**
     * Checks the ore in the 2x2 chunks that the decoration of this chunk may have written to, and in the row before
     * them: generators running after this one, such as a deepslate layer, had no check yet in the previous chunk.
     */
    static void match(World world, int chunkX, int chunkZ) {
        Map<Long, TIntArrayList> chunks = RECENT.get(world);
        if (chunks == null) return;

        int[] votes = new int[HostRock.count()];
        for (int cx = chunkX - 1; cx <= chunkX + 1; cx++) {
            for (int cz = chunkZ - 1; cz <= chunkZ + 1; cz++) {
                TIntArrayList positions = chunks.get(key(cx, cz));
                if (positions == null || !world.blockExists(cx << 4, 0, cz << 4)) continue;

                Chunk chunk = world.getChunkFromChunkCoords(cx, cz);
                for (int i = 0; i < positions.size(); i++) {
                    int packed = positions.get(i);
                    match(world, chunk, packed & 15, packed >> 8, packed >> 4 & 15, votes);
                }
            }
        }
    }

    /** Gives the ore the most common rock next to it if nothing next to it is the rock it shows. */
    private static void match(World world, Chunk chunk, int x, int y, int z, int[] votes) {
        Block block = chunk.getBlock(x, y, z);
        if (!(block instanceof BlockFortuneOre)) return;

        HostRock shown = ((BlockFortuneOre) block).rockAt(chunk.getBlockMetadata(x, y, z));
        Arrays.fill(votes, 0);
        int best = -1;
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            int nx = (chunk.xPosition << 4) + x + side.offsetX;
            int ny = y + side.offsetY;
            int nz = (chunk.zPosition << 4) + z + side.offsetZ;
            if (!world.blockExists(nx, ny, nz)) return;

            int rock = HostRock.indexOf(world.getBlock(nx, ny, nz), world.getBlockMetadata(nx, ny, nz));
            if (rock < 0) continue;
            if (shown != null && rock == shown.index) return;
            if (++votes[rock] > (best < 0 ? 0 : votes[best])) best = rock;
        }
        if (best < 0) return;

        world.setBlock(
            (chunk.xPosition << 4) + x,
            y,
            (chunk.zPosition << 4) + z,
            ((BlockFortuneOre) block).ore.blockFor(best),
            best % HostRock.PAGE_SIZE,
            2);
    }

    private static long key(int chunkX, int chunkZ) {
        return (long) chunkX << 32 | chunkZ & 0xFFFFFFFFL;
    }
}
