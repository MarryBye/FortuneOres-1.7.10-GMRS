package com.marrybye.fortuneores.common.ore;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** ItemBlock that keeps the rock of a {@link BlockFortuneOre} and names it in the tooltip. */
public class ItemBlockFortuneOre extends ItemBlock {

    public ItemBlockFortuneOre(Block block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int meta) {
        return meta;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        HostRock rock = ((BlockFortuneOre) field_150939_a).rockAt(stack.getItemDamage());
        if (rock == null || rock.index == 0) return;

        Item item = Item.getItemFromBlock(rock.block);
        if (item != null) lines.add(new ItemStack(item, 1, rock.meta).getDisplayName());
    }
}
