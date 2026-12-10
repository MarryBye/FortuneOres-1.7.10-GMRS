package com.marrybye.fortuneores.client;

import com.marrybye.configui.client.ConfigUiFactory;
import com.marrybye.fortuneores.FortuneOres;

public class FortuneGuiFactory extends ConfigUiFactory {

    public FortuneGuiFactory() {
        super(FortuneOres.MODID, FortuneConfigScreen.class);
    }
}
