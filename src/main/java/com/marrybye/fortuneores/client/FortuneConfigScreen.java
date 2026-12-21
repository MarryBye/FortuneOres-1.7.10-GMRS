package com.marrybye.fortuneores.client;

import net.minecraft.client.gui.GuiScreen;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.mbui.client.MbConfigScreen;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class FortuneConfigScreen extends MbConfigScreen {

    public FortuneConfigScreen(GuiScreen parent) {
        super(parent, FortuneOres.MODID);
    }
}
