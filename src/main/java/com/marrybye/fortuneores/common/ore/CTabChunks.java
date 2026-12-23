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
            for (Ore ore : FortuneOres.oreStorage) {
                if (ore.generates()) {
                    tabLabel = ore.blockStack(0);
                    break;
                }
                if (tabLabel == null && ore.hasChunk()) tabLabel = new ItemStack(FortuneOres.itemChunk, 1, ore.meta);
            }
            if (tabLabel == null) tabLabel = new ItemStack(FortuneOres.itemChunk);
        }
        return tabLabel;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public Item getTabIconItem() {
        return FortuneOres.itemChunk;
    }
}
