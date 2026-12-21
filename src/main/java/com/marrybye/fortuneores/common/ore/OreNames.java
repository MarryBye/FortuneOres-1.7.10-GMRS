package com.marrybye.fortuneores.common.ore;

/** Helpers for the ore-dictionary naming conventions used by the mod. */
public final class OreNames {

    private OreNames() {}

    /** True for the legacy "oreNether*" names, which mean "this ore, but paying double". */
    public static boolean isNetherVariant(String oreName) {
        return oreName != null && oreName.startsWith("oreNether");
    }

    /** "oreDiamond" -&gt; "oreDeepslateDiamond", the name Et Futurum Requiem gives a deepslate ore variant. */
    public static String deepslateVariant(String oreName) {
        if (oreName == null || !oreName.startsWith("ore")) return null;
        if (isNetherVariant(oreName) || oreName.startsWith("oreDense")) return null;
        return "oreDeepslate" + oreName.substring("ore".length());
    }
}
