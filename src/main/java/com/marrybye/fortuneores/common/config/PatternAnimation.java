package com.marrybye.fortuneores.common.config;

/** How the ore pattern moves on top of its rock; the rock itself never changes. */
public enum PatternAnimation {
    NONE,
    /** The whole pattern slowly brightens and fades. */
    PULSE,
    /** A diagonal glint runs across the pattern. */
    SHIMMER
}
