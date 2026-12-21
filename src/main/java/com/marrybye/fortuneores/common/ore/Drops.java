package com.marrybye.fortuneores.common.ore;

import java.util.List;
import java.util.Random;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.marrybye.fortuneores.common.world.OreSwapper;

/**
 * Shared drop-count maths so the harvest-drop swapper ({@link OreSwapper}) and the mod's own ore blocks
 * ({@link BlockFortuneOre}) roll chunk amounts identically.
 */
public final class Drops {

    private Drops() {}

    /** Rolls a uniform amount in [min, max]; returns min when the range is empty or inverted. */
    public static int randomInRange(int min, int max, Random rand) {
        if (max <= min) return min;
        return min + rand.nextInt(max - min + 1);
    }

    /**
     * Applies the mod's Fortune curve to a base amount (same behaviour vanilla uses for ore drops), honouring the
     * ore's Fortune switch and optional cap.
     */
    public static int applyFortune(int baseCount, int fortuneLevel, Random rand, Ore ore) {
        int result = Math.max(0, baseCount);
        if (ore != null && ore.enableFortune && fortuneLevel > 0) {
            int j = rand.nextInt(fortuneLevel + 2) - 1;
            if (j < 0) j = 0;
            result *= j + 1;
            if (ore.maxDropWithFortune > 0) {
                result = Math.min(result, ore.maxDropWithFortune);
            }
        }
        return result;
    }

    /** Rolls the number of chunks an ore should drop: a random amount in its configured range, boosted by Fortune. */
    public static int rollChunks(Ore ore, int fortuneLevel, Random rand) {
        int base = randomInRange(ore.dropCount, Math.max(ore.dropCount, ore.dropCountMax), rand);
        return applyFortune(base, fortuneLevel, rand, ore);
    }

    /** Rolls the configured mining experience for an ore, or 0 when the ore's experience drop is disabled. */
    public static int rollXp(Ore ore, Random rand) {
        if (ore == null || !ore.enableXpDrop) return 0;
        int min = Math.max(0, ore.xpDropMin);
        int max = Math.max(min, ore.xpDropMax);
        if (max == 0) return 0;
        return randomInRange(min, max, rand);
    }

    /** Adds {@code count} items to {@code drops} in stacks of up to 64. */
    public static void addStackedDrops(List<ItemStack> drops, Item item, int meta, int count) {
        if (drops == null || item == null || count <= 0) return;
        int remaining = count;
        while (remaining > 0) {
            int size = Math.min(64, remaining);
            drops.add(new ItemStack(item, size, meta));
            remaining -= size;
        }
    }
}
