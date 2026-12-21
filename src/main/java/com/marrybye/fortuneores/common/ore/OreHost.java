package com.marrybye.fortuneores.common.ore;

import net.minecraft.block.Block;

import com.marrybye.fortuneores.FortuneOres;

/**
 * One terrain host the mod's ores can generate in. Each host owns its own {@link BlockFortuneOre} blocks, one per group
 * of 16 materials stored as block metadata, a set of icons ("{@code <infix>_<material>}") and a registry id. The
 * world generator is host-driven: for every block a vein would fill it looks at what terrain is already there and swaps
 * in the matching host variant, so a single code path places stone ore in the overworld, netherrack ore in the Nether
 * and end-stone ore in the End without knowing which dimension it is running in.
 *
 * <p>
 * Order is append-only: {@link #STONE} and {@link #DEEPSLATE} keep their original registry ids
 * ("fortuneOre"/"fortuneDeepslateOre") so existing worlds are unaffected; new hosts are added at the end.
 */
public enum OreHost {

    STONE("ore", "fortuneOre"),
    DEEPSLATE("deepslate_ore", "fortuneDeepslateOre"),
    NETHERRACK("netherrack_ore", "fortuneNetherrackOre"),
    ENDSTONE("endstone_ore", "fortuneEndstoneOre");

    /**
     * Infix shared by the block's unlocalized name ("{@code fortuneores.<infix>}") and its icons
     * ("{@code <infix>_<material>}").
     */
    public final String infix;
    /** GameRegistry block id; must stay stable for existing hosts. */
    public final String registryName;

    /**
     * The blocks registered for this host, one per ore group (16 ores each); assigned in {@link FortuneOres#preInit}.
     * The block holding a given ore is {@code groupBlocks[ore.meta / BlockFortuneOre.GROUP_SIZE]}. Entries are
     * {@code null} for the groups - and the whole array is null-filled for the hosts - that no enabled ore generates
     * in: those blocks are never registered, see {@link FortuneOres#registerOreBlocks()}.
     */
    public Block[] groupBlocks;

    OreHost(String infix, String registryName) {
        this.infix = infix;
        this.registryName = registryName;
    }

    /**
     * The block that carries {@code ore} for this host, or {@code null} when it was never registered - which is the
     * case for every host and group no enabled ore generates in.
     */
    public Block blockFor(Ore ore) {
        if (groupBlocks == null) return null;

        int group = ore.meta / BlockFortuneOre.GROUP_SIZE;
        if (group < 0 || group >= groupBlocks.length) return null;
        return groupBlocks[group];
    }

    /** Icon standing in for the metadata values this host's blocks do not carry; see BlockFortuneOre#getIcon. */
    public String fallbackTexture() {
        switch (this) {
            case NETHERRACK:
                return "netherrack";
            case ENDSTONE:
                return "end_stone";
            default:
                return "stone";
        }
    }

}
