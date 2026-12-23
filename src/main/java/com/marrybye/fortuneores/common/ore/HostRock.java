package com.marrybye.fortuneores.common.ore;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.oredict.OreDictionary;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.config.Config;

/**
 * One rock an ore can sit in. An ore block stores the number of its rock as metadata, and the client paints the ore
 * pattern over that rock's own texture, so a new rock only takes a line in the config. The number is the rock's
 * position in {@link Config#hostRocks}; moving entries around changes the look of the ore already in a world.
 */
public final class HostRock {

    /** Rocks one block can tell apart with its 4 bits of metadata. */
    public static final int PAGE_SIZE = 16;
    /** Two blocks per ore at most: every page costs one block id for each generated ore. */
    public static final int MAX_ROCKS = 2 * PAGE_SIZE;

    private static volatile HostRock[] rocks = new HostRock[0];
    /** Rock number + 1 per block and metadata, 0 where the block is no listed rock. */
    private static volatile Map<Block, int[]> lookup = new HashMap<Block, int[]>();

    /** Blocks registered per ore at startup; rocks added to the config later wait for the next start. */
    private static int registeredPages = MAX_ROCKS / PAGE_SIZE;

    public final int index;
    public final Block block;
    /** Metadata of the block, 0 when the config entry matches all of them. */
    public final int meta;
    public final String id;

    private HostRock(int index, String id, ForeignOreBlock rock) {
        this.index = index;
        this.id = id;
        this.block = rock.block;
        this.meta = rock.meta == OreDictionary.WILDCARD_VALUE ? 0 : rock.meta;
    }

    /** Looks the configured ids up in the block registry. Entries of mods that are not installed stay empty. */
    public static synchronized void resolve() {
        String[] ids = Config.hostRocks;
        HostRock[] found = new HostRock[Math.min(ids.length, registeredPages * PAGE_SIZE)];
        Map<Block, int[]> table = new HashMap<Block, int[]>();

        for (int i = 0; i < found.length; i++) {
            // Several candidates in one entry share a number: the same rock provided by different mods.
            for (String candidate : ids[i].split(",")) {
                ForeignOreBlock rock = ForeignOreBlock.resolve(candidate);
                if (rock == null || rock.block == Blocks.air) continue;

                if (found[i] == null) found[i] = new HostRock(i, candidate.trim(), rock);
                mark(table, rock, i + 1);
            }
        }
        rocks = found;
        lookup = table;
    }

    private static void mark(Map<Block, int[]> table, ForeignOreBlock rock, int value) {
        int[] metas = table.get(rock.block);
        if (metas == null) {
            metas = new int[16];
            table.put(rock.block, metas);
        }
        if (rock.meta != OreDictionary.WILDCARD_VALUE) {
            metas[rock.meta] = value;
            return;
        }
        for (int i = 0; i < metas.length; i++) {
            if (metas[i] == 0) metas[i] = value;
        }
    }

    /** Fixes how many blocks every ore registers for the configured rocks, and returns that number. */
    public static int initPages() {
        int used = Math.max(1, Math.min(Config.hostRocks.length, MAX_ROCKS));
        registeredPages = (used + PAGE_SIZE - 1) / PAGE_SIZE;
        return registeredPages;
    }

    /** Number of configured rock slots, including those whose mod is missing. */
    public static int count() {
        return rocks.length;
    }

    /** The rock with this number, or {@code null} when the pack does not have it. */
    public static HostRock get(int index) {
        HostRock[] current = rocks;
        return index >= 0 && index < current.length ? current[index] : null;
    }

    /** Number of the rock this block is, or -1. */
    public static int indexOf(Block block, int meta) {
        int[] metas = lookup.get(block);
        return metas == null || meta < 0 || meta >= metas.length ? -1 : metas[meta] - 1;
    }

    /**
     * Number of the rock an ore placed here should show, or -1 when the block there is no rock at all. A listed rock is
     * its own answer. Any other rock that accepts ores takes the look of the listed rock most common around it, or of
     * stone.
     */
    public static int at(World world, int x, int y, int z) {
        Block existing = world.getBlock(x, y, z);
        int own = indexOf(existing, world.getBlockMetadata(x, y, z));
        if (own >= 0) return own;

        if (!existing.isReplaceableOreGen(world, x, y, z, Blocks.stone)
            && !existing.isReplaceableOreGen(world, x, y, z, Blocks.netherrack)
            && !existing.isReplaceableOreGen(world, x, y, z, Blocks.end_stone)) return -1;

        int[] votes = new int[count()];
        int best = -1;
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            int nx = x + side.offsetX;
            int ny = y + side.offsetY;
            int nz = z + side.offsetZ;
            if (!world.blockExists(nx, ny, nz)) continue;

            int rock = indexOf(world.getBlock(nx, ny, nz), world.getBlockMetadata(nx, ny, nz));
            if (rock >= 0 && (++votes[rock] > (best < 0 ? 0 : votes[best]))) best = rock;
        }
        return best >= 0 ? best : Math.max(0, indexOf(Blocks.stone, 0));
    }

    /** Whether this is a deepslate, which decides the {@code oreDeepslate*} ore dictionary names. */
    public boolean isDeepslate() {
        return id.endsWith("deepslate");
    }

    /** Writes the rocks the pack really has to the log. */
    public static void log() {
        StringBuilder names = new StringBuilder();
        for (HostRock rock : rocks) {
            if (rock == null) continue;
            if (names.length() > 0) names.append(", ");
            names.append(rock.index + 1)
                .append(" = ")
                .append(rock.id);
        }
        FortuneOres.debug("Host rocks: %s.", names);
    }
}
