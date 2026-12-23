package com.marrybye.fortuneores.client;

import java.util.Arrays;
import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.TextureStitchEvent;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.config.Config;
import com.marrybye.fortuneores.common.ore.BlockFortuneOre;
import com.marrybye.fortuneores.common.ore.HostRock;
import com.marrybye.fortuneores.common.ore.Ore;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Gives every generated ore block its icons. Runs once all blocks have asked for their own icons, because an ore over
 * deepslate needs to know which texture deepslate itself uses on each side.
 */
@SideOnly(Side.CLIENT)
public class OreSprites {

    private static final int SIDES = 6;

    /** {@link #lookHash()} at the time the current atlas was built. */
    private static int stitchedLook;

    @SubscribeEvent
    public void onStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) return;
        stitchedLook = lookHash();

        for (Ore ore : FortuneOres.oreStorage) {
            if (!ore.generates()) continue;
            for (Block block : ore.blocks()) registerIcons(event.map, (BlockFortuneOre) block);
        }
    }

    private static void registerIcons(TextureMap map, BlockFortuneOre block) {
        IIcon[][] icons = new IIcon[HostRock.PAGE_SIZE][];
        for (int meta = 0; meta < icons.length; meta++) {
            HostRock rock = block.rockAt(meta);
            icons[meta] = new IIcon[SIDES];
            for (int side = 0; side < SIDES; side++) {
                // A rock whose mod was removed leaves its ore in the world; that ore shows stone.
                IIcon rockIcon = rock == null ? Blocks.stone.getIcon(side, 0) : rock.block.getIcon(side, rock.meta);
                if (rockIcon != null) icons[meta][side] = sprite(map, block.ore, rockIcon.getIconName());
            }
        }
        block.setIcons(icons);
    }

    /** One sprite per ore and rock texture, shared by every side and rock that looks the same. */
    private static IIcon sprite(TextureMap map, Ore ore, String rockIcon) {
        String name = FortuneOres.MODID + ":ore/"
            + ore.name.toLowerCase(Locale.ROOT)
            + "/"
            + rockIcon.replace(':', '/');
        if (map.getTextureExtry(name) == null) map.setTextureEntry(name, OreSprite.block(name, rockIcon, ore));
        return map.getTextureExtry(name);
    }

    /** Adds the raw ore sprite of this ore to the item atlas. */
    public static IIcon registerRaw(IIconRegister register, Ore ore) {
        TextureMap map = (TextureMap) register;
        String name = FortuneOres.MODID + ":raw/" + ore.name.toLowerCase(Locale.ROOT);
        map.setTextureEntry(name, OreSprite.raw(name, ore));
        return map.getTextureExtry(name);
    }

    /** Rebuilds the atlases if the config screen changed anything the finished textures depend on. */
    static void reloadIfChanged() {
        if (lookHash() != stitchedLook) Minecraft.getMinecraft()
            .refreshResources();
    }

    private static int lookHash() {
        int hash = Arrays.hashCode(Config.hostRocks);
        for (Ore ore : FortuneOres.oreStorage) {
            hash = hash * 31 + ore.texturePattern;
            hash = hash * 31 + ore.rawTexturePattern;
            hash = hash * 31 + ore.textureColor;
            hash = hash * 31 + ore.textureAnimation.ordinal();
        }
        return hash;
    }
}
