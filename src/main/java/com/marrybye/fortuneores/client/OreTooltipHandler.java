package com.marrybye.fortuneores.client;

import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.oredict.OreDictionary;

import com.marrybye.fortuneores.common.config.Config;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Adds an item's ore-dictionary names to its advanced tooltip when the config option is enabled. */
@SideOnly(Side.CLIENT)
public class OreTooltipHandler {

    @SubscribeEvent
    public void onOreDictTooltip(ItemTooltipEvent event) {
        if (!Config.oreDictTooltips) return;
        if (!event.showAdvancedItemTooltips) return;
        if (event.itemStack == null || event.itemStack.getItem() == null) return;

        for (int oreID : OreDictionary.getOreIDs(event.itemStack)) {
            event.toolTip.add(OreDictionary.getOreName(oreID));
        }
    }
}
