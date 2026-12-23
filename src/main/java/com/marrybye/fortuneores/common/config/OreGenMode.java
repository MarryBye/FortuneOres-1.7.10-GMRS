package com.marrybye.fortuneores.common.config;

/** How a single ore type handles world generation. */
public enum OreGenMode {

    /** Follow the general setting; only valid for a single ore. */
    DEFAULT,
    /** Leave foreign generation untouched and do not generate this mod's own ore. */
    VANILLA,
    /** Let the foreign ore generate by its own rules and put this mod's block wherever it would appear. */
    REPLACE,
    /** Generate this mod's own veins and suppress foreign generation of the same ore type. */
    CUSTOM,
    /** Suppress foreign generation of this ore type without generating own veins or registering own blocks. */
    DISABLED;

    /** Whether this mode puts this mod's own ore block into the world. */
    public boolean usesOwnBlock() {
        return this == REPLACE || this == CUSTOM;
    }
}
