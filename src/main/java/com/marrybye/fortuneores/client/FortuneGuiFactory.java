package com.marrybye.fortuneores.client;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.mbui.client.MbUiFactory;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class FortuneGuiFactory extends MbUiFactory {

    public FortuneGuiFactory() {
        super(FortuneOres.MODID, FortuneConfigScreen.class);
    }
}
