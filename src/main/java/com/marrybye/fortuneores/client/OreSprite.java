package com.marrybye.fortuneores.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.data.AnimationFrame;
import net.minecraft.client.resources.data.AnimationMetadataSection;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.ResourceLocation;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.config.PatternAnimation;
import com.marrybye.fortuneores.common.ore.Ore;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A sprite put together from an ore's tinted pattern, and for ore blocks a rock texture, instead of read from a file.
 */
@SideOnly(Side.CLIENT)
public class OreSprite extends TextureAtlasSprite {

    private static final int TICKS_PER_FRAME = 3;
    private static final ResourceLocation STONE = new ResourceLocation("textures/blocks/stone.png");

    /** Null for the raw ore item. */
    private final ResourceLocation rock;
    private final Ore ore;

    /** Sprite of an ore block; {@code rockIcon} is the icon name of the rock behind the pattern. */
    static OreSprite block(String name, String rockIcon, Ore ore) {
        ResourceLocation icon = new ResourceLocation(rockIcon);
        return new OreSprite(
            name,
            new ResourceLocation(icon.getResourceDomain(), "textures/blocks/" + icon.getResourcePath() + ".png"),
            ore);
    }

    /** Sprite of a raw ore item. */
    static OreSprite raw(String name, Ore ore) {
        return new OreSprite(name, null, ore);
    }

    private OreSprite(String name, ResourceLocation rock, Ore ore) {
        super(name);
        this.rock = rock;
        this.ore = ore;
    }

    @Override
    public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
        return true;
    }

    /** Returns false, which asks the atlas to stitch this sprite like any other. */
    @Override
    public boolean load(IResourceManager manager, ResourceLocation location) {
        BufferedImage image;
        try {
            String file = rock == null ? "textures/items/raw_" + ore.rawTexturePattern
                : "textures/blocks/pattern_" + ore.texturePattern;
            BufferedImage pattern = read(manager, new ResourceLocation(FortuneOres.MODID, file + ".png"));
            image = OreTextureComposer
                .compose(rock == null ? null : readRock(manager), pattern, ore.textureColor, ore.textureAnimation);
        } catch (IOException e) {
            FMLLog.warning("[FortuneOres] Could not build the texture of %s ore: %s", ore.name, e);
            image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        }

        AnimationMetadataSection animation = ore.textureAnimation == PatternAnimation.NONE ? null
            : new AnimationMetadataSection(new ArrayList<AnimationFrame>(), 0, 0, TICKS_PER_FRAME);
        // Only the block atlas has mipmaps and anisotropic filtering.
        GameSettings settings = Minecraft.getMinecraft().gameSettings;
        BufferedImage[] levels = new BufferedImage[rock == null ? 1 : 1 + settings.mipmapLevels];
        levels[0] = image;
        loadSprite(levels, animation, rock != null && settings.anisotropicFiltering > 1);
        return false;
    }

    private BufferedImage readRock(IResourceManager manager) throws IOException {
        try {
            return read(manager, rock);
        } catch (IOException e) {
            // Rocks drawn by code of their own have no file to read.
            FortuneOres.debug("No texture %s for %s ore; using stone.", rock, ore.name);
            return read(manager, STONE);
        }
    }

    private static BufferedImage read(IResourceManager manager, ResourceLocation location) throws IOException {
        InputStream stream = manager.getResource(location)
            .getInputStream();
        try {
            BufferedImage image = ImageIO.read(stream);
            if (image == null) throw new IOException("Unreadable image " + location);
            return image;
        } finally {
            stream.close();
        }
    }
}
