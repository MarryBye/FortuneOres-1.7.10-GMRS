package com.marrybye.fortuneores.common.compat;

import java.lang.reflect.Method;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.ore.BlockFortuneOre;
import com.marrybye.fortuneores.common.ore.HostRock;
import com.marrybye.fortuneores.common.ore.Ore;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Keeps Et Futurum Requiem's deepslate pass from replacing this mod's ore blocks.
 *
 * <p>
 * Et Futurum fills its deepslate table from the ore dictionary, so every block tagged {@code oreIron} - this mod's
 * included, whatever rock it shows - would turn into Et Futurum's own deepslate iron ore while the deepslate layer
 * generates. The entries written here take precedence: an ore in stone gets the deepslate look, and every other one
 * stays what it is. The mod is reached reflectively and stays a soft dependency.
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
            int deepslate = HostRock.indexOf(GameRegistry.findBlock(MODID, "deepslate"), 0);
            int mapped = 0;
            for (Ore ore : FortuneOres.oreStorage) {
                for (ItemStack from : ore.blockStacks()) {
                    Block block = Block.getBlockFromItem(from.getItem());
                    HostRock rock = ((BlockFortuneOre) block).rockAt(from.getItemDamage());
                    boolean toDeepslate = deepslate >= 0 && rock != null && rock.block == Blocks.stone;
                    ItemStack to = toDeepslate ? ore.blockStack(deepslate) : from;
                    addOre.invoke(
                        null,
                        block,
                        from.getItemDamage(),
                        Block.getBlockFromItem(to.getItem()),
                        to.getItemDamage());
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
