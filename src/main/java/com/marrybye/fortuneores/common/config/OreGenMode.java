package com.marrybye.fortuneores.common.config;

/** How a single ore type handles world generation. */
public enum OreGenMode {

    /** Leave foreign generation untouched and do not generate this mod's own veins. */
    VANILLA,
    /** Generate this mod's own veins and suppress foreign generation of the same ore type. */
    CUSTOM,
    /** Suppress foreign generation of this ore type without generating own veins or registering own blocks. */
    DISABLED
}
