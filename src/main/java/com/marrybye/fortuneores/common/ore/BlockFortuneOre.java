package com.marrybye.fortuneores.common.ore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.fortuneores.FortuneOres;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The generated block of one {@link Ore}. Metadata is the number of the {@link HostRock} the ore sits in, which only
 * changes how the block looks. The drop is the ore's chunk, its finished item or the block itself, see
 * {@link Ore#swapsDrops()} and {@link Ore#finishedDrop}.
 */
public class BlockFortuneOre extends Block {

    public final Ore ore;
    /** Rock number of metadata 0; above zero only for the second block of a pack with more than 16 rocks. */
    private final int firstRock;
    /** Icons per metadata and side, filled in by the client while the block atlas is built. */
    @SideOnly(Side.CLIENT)
    private IIcon[][] icons;

    public BlockFortuneOre(Ore ore, int page) {
        super(Material.rock);
        this.ore = ore;
        this.firstRock = page * HostRock.PAGE_SIZE;

        setHardness(3.0F);
        setResistance(5.0F);
        setStepSound(soundTypeStone);
        setCreativeTab(FortuneOres.creativeTab);
        setBlockName("fortuneores.ore." + ore.name.toLowerCase(Locale.ROOT));
        refreshHarvestLevel();
    }

    /** Applies the currently configured harvest level. */
    public void refreshHarvestLevel() {
        setHarvestLevel("pickaxe", ore.harvestLevel);
    }

    /** The rock behind the pattern at this metadata, or {@code null} when the pack does not have it. */
    public HostRock rockAt(int meta) {
        return HostRock.get(firstRock + (meta & 15));
    }

    @Override
    public int damageDropped(int meta) {
        // Read by Silk Touch and pick block, which keep the rock.
        return meta;
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<ItemStack>();
        if (ore.dropsItself()) {
            // Always the first rock's look, or the same ore would fill a stack per rock.
            drops.add(ore.blockStack(0));
            return drops;
        }

        Random rand = world != null ? world.rand : new Random();
        int count = Drops.rollChunks(ore, fortune, rand);
        Drops.rememberRoll(this, meta, count);
        addDrops(drops, count);
        return drops;
    }

    /** Adds {@code count} chunks or finished items, whichever this ore pays out. */
    public void addDrops(List<ItemStack> drops, int count) {
        if (ore.swapsDrops()) {
            Drops.addStackedDrops(drops, FortuneOres.itemChunk, ore.meta, count);
        } else {
            Drops.addStackedDrops(drops, ore.finishedDrop.getItem(), ore.finishedDrop.getItemDamage(), count);
        }
    }

    @Override
    public int getExpDrop(IBlockAccess world, int meta, int fortune) {
        // A block dropping itself could be placed and mined for experience over and over.
        if (ore.dropsItself()) return 0;
        Random rand = world instanceof World ? ((World) world).rand : new Random();
        return Drops.rollXp(ore, rand);
    }

    /** The real icons need the textures of other mods' blocks, so {@code OreSprites} adds them afterwards. */
    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("stone");
        icons = null;
    }

    @SideOnly(Side.CLIENT)
    public void setIcons(IIcon[][] icons) {
        this.icons = icons;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        IIcon[][] current = icons;
        if (current == null) return blockIcon;

        IIcon[] sides = current[meta & 15];
        return sides == null || side < 0 || side >= sides.length || sides[side] == null ? blockIcon : sides[side];
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @SideOnly(Side.CLIENT)
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        // One entry per ore: the other rocks are the same ore with another background.
        if (firstRock == 0 && ore.generates()) list.add(new ItemStack(item, 1, 0));
    }
}
