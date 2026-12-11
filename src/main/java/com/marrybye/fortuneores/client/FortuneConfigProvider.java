package com.marrybye.fortuneores.client;

import com.marrybye.configui.api.ConfigCategory;
import com.marrybye.configui.api.ConfigScreenBuilder;
import com.marrybye.configui.api.ConfigScreenProvider;
import com.marrybye.configui.ui.UiIcons;
import com.marrybye.fortuneores.Config;
import com.marrybye.fortuneores.FortuneOres;

public class FortuneConfigProvider implements ConfigScreenProvider {

    @Override
    public String getModId() {
        return FortuneOres.MODID;
    }

    @Override
    public String getTitleKey() {
        return "config.fortuneores.title";
    }

    @Override
    public void build(ConfigScreenBuilder builder) {
        ConfigCategory general = builder
            .category("general", "config.fortuneores.category.general", UiIcons.DIAMOND_ORE);
        builder.bool(
            general,
            "config.fortuneores.allowProcessing",
            "config.fortuneores.allowProcessing.tooltip",
            () -> FortuneOres.allowProcessing,
            value -> FortuneOres.allowProcessing = value,
            true);
        builder.bool(
            general,
            "config.fortuneores.requireRegisteredMaterial",
            "config.fortuneores.requireRegisteredMaterial.tooltip",
            () -> FortuneOres.requireRegisteredMaterial,
            value -> FortuneOres.requireRegisteredMaterial = value,
            true);
        builder.bool(
            general,
            "config.fortuneores.strictOreGenSuppression",
            "config.fortuneores.strictOreGenSuppression.tooltip",
            () -> FortuneOres.strictOreGenSuppression,
            value -> FortuneOres.strictOreGenSuppression = value,
            true);
        builder.string(
            general,
            "config.fortuneores.deepslateBlockId",
            "config.fortuneores.deepslateBlockId.tooltip",
            () -> FortuneOres.deepslateBlockId,
            value -> FortuneOres.deepslateBlockId = value,
            "etfuturum:deepslate");
        builder.integer(
            general,
            "config.fortuneores.deepslateMaxY",
            "config.fortuneores.deepslateMaxY.tooltip",
            () -> FortuneOres.deepslateMaxY,
            value -> FortuneOres.deepslateMaxY = value,
            22,
            0,
            255);

        ConfigCategory integration = builder
            .category("integration", "config.fortuneores.category.integration", UiIcons.HOPPER);
        builder.bool(
            integration,
            "config.fortuneores.techModIntegration",
            "config.fortuneores.techModIntegration.tooltip",
            () -> FortuneOres.techModIntegration,
            value -> FortuneOres.techModIntegration = value,
            true);
        builder.integer(
            integration,
            "config.fortuneores.machineOutputMultiplier",
            "config.fortuneores.machineOutputMultiplier.tooltip",
            () -> FortuneOres.machineOutputMultiplier,
            value -> FortuneOres.machineOutputMultiplier = value,
            1,
            1,
            16);
        builder.bool(
            integration,
            "config.fortuneores.tinkersIntegration",
            "config.fortuneores.tinkersIntegration.tooltip",
            () -> FortuneOres.tinkersIntegration,
            value -> FortuneOres.tinkersIntegration = value,
            true);
        builder.bool(
            integration,
            "config.fortuneores.thaumcraftIntegration",
            "config.fortuneores.thaumcraftIntegration.tooltip",
            () -> FortuneOres.thaumcraftIntegration,
            value -> FortuneOres.thaumcraftIntegration = value,
            true);
        builder.bool(
            integration,
            "config.fortuneores.oreDictTooltips",
            "config.fortuneores.oreDictTooltips.tooltip",
            () -> FortuneOres.oreDictTooltips,
            value -> FortuneOres.oreDictTooltips = value,
            true);

        builder.onSave(Config::save);
    }
}
