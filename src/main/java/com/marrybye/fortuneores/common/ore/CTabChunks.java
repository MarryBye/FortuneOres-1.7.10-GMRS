package com.marrybye.fortuneores.common.ore;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.marrybye.fortuneores.FortuneOres;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class CTabChunks extends CreativeTabs {

    private ItemStack tabLabel;

    public CTabChunks(int id, String name) {
        super(id, name);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public ItemStack getIconItemStack() {
        if (tabLabel == null) {
            int meta = 0;
            for (Ore ore : FortuneOres.oreStorage) {
                if (ore.isActive()) {
                    meta = ore.meta;
                    break;
                }
            }
            tabLabel = new ItemStack(FortuneOres.itemChunk, 1, meta);
        }
        return tabLabel;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public Item getTabIconItem() {
        return FortuneOres.itemChunk;
    }
}
