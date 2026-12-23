package com.marrybye.fortuneores.common.compat;

import java.lang.reflect.Method;

import net.minecraft.block.Block;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.ore.BlockFortuneOre;
import com.marrybye.fortuneores.common.ore.Ore;
import com.marrybye.fortuneores.common.ore.OreHost;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;

/**
 * Keeps Et Futurum Requiem's deepslate pass from replacing this mod's ore blocks.
 *
 * <p>
 * Et Futurum fills its deepslate table from the ore dictionary, so every block tagged {@code oreIron} - this mod's
 * stone, deepslate and netherrack variants included - would turn into Et Futurum's own deepslate iron ore while the
 * deepslate layer generates. The entries written here take precedence: a stone ore becomes this mod's deepslate ore,
 * and every other variant stays what it is. The mod is reached reflectively and stays a soft dependency.
 */
public final class EtFuturumCompat {

    private static final String MODID = "etfuturum";
    private static final String REGISTRY_CLASS = "ganymedes01.etfuturum.api.DeepslateOreRegistry";

    private EtFuturumCompat() {}

    /** Overrides the deepslate mapping of every generated ore block. Called from {@link FortuneOres#loadComplete}. */
    public static void register() {
        if (!Loader.isModLoaded(MODID)) return;

        try {
            Method addOre = Class.forName(REGISTRY_CLASS)
                .getMethod("addOre", Block.class, int.class, Block.class, int.class);
            int mapped = 0;
            for (Ore ore : FortuneOres.oreStorage) {
                int meta = ore.meta % BlockFortuneOre.GROUP_SIZE;
                for (OreHost host : OreHost.values()) {
                    if (!ore.usesHost(host)) continue;
                    boolean toDeepslate = host == OreHost.STONE && ore.usesHost(OreHost.DEEPSLATE);
                    Block from = host.blockFor(ore);
                    Block to = toDeepslate ? OreHost.DEEPSLATE.blockFor(ore) : from;
                    addOre.invoke(null, from, meta, to, meta);
                    mapped++;
                }
            }
            FortuneOres.debug("Et Futurum Requiem: %d deepslate ore mappings registered.", mapped);
        } catch (Throwable t) {
            FMLLog.warning(
                "[FortuneOres] Et Futurum Requiem's deepslate ore registry could not be reached; it may replace this "
                    + "mod's ores in the deepslate layer: %s",
                t);
        }
    }
}
