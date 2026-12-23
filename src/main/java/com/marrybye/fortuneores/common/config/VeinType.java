package com.marrybye.fortuneores.common.config;

/** Vein shape of the ores generated in {@link OreGenMode#CUSTOM}. */
public enum VeinType {
    /** Small ellipsoid veins, several per chunk, like Minecraft's own ores. */
    VANILLA,
    /** GregTech style: huge flat veins, at most one per cell of the vein grid. */
    GREG
}
