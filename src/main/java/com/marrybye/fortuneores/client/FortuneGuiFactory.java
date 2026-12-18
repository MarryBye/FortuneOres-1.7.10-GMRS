package com.marrybye.fortuneores.client;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.mbui.client.MbUiFactory;

public class FortuneGuiFactory extends MbUiFactory {

    public FortuneGuiFactory() {
        super(FortuneOres.MODID, FortuneConfigScreen.class);
    }
}
