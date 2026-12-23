package com.marrybye.fortuneores.client;

import net.minecraftforge.common.MinecraftForge;

import com.marrybye.fortuneores.common.CommonProxy;
import com.marrybye.mbui.api.MbUiRegistry;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        MbUiRegistry.register(new FortuneConfigProvider());
        MinecraftForge.EVENT_BUS.register(new OreTooltipHandler());
        MinecraftForge.EVENT_BUS.register(new OreSprites());
    }
}
