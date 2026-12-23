package com.marrybye.fortuneores.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import com.marrybye.fortuneores.FortuneOres;
import com.marrybye.fortuneores.common.config.Config;
import com.marrybye.fortuneores.common.config.OreGenMode;
import com.marrybye.fortuneores.common.config.OreVeinType;
import com.marrybye.fortuneores.common.config.PatternAnimation;
import com.marrybye.fortuneores.common.config.VeinType;
import com.marrybye.fortuneores.common.ore.HostRock;
import com.marrybye.fortuneores.common.ore.Ore;
import com.marrybye.fortuneores.common.ore.OreLooks;
import com.marrybye.fortuneores.common.world.BiomeFilter;
import com.marrybye.mbui.api.MbConfigCategory;
import com.marrybye.mbui.api.MbConfigScreenBuilder;
import com.marrybye.mbui.api.MbConfigScreenProvider;
import com.marrybye.mbui.ui.UiIcons;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class FortuneConfigProvider implements MbConfigScreenProvider {

    @Override
    public String getModId() {
        return FortuneOres.MODID;
    }

    @Override
    public String getTitleKey() {
        return "config.fortuneores.title";
    }

    @Override
    public void build(MbConfigScreenBuilder builder) {
        MbConfigCategory general = builder
            .category("general", "config.fortuneores.category.general", UiIcons.DIAMOND_ORE);
        builder.bool(
            general,
            "config.fortuneores.allowProcessing",
            "config.fortuneores.allowProcessing.tooltip",
            () -> Config.allowProcessing,
            value -> Config.allowProcessing = value,
            true);
        builder.bool(
            general,
            "config.fortuneores.requireRegisteredMaterial",
            "config.fortuneores.requireRegisteredMaterial.tooltip",
            () -> Config.requireRegisteredMaterial,
            value -> Config.requireRegisteredMaterial = value,
            true);
        builder.bool(
            general,
            "config.fortuneores.strictOreGenSuppression",
            "config.fortuneores.strictOreGenSuppression.tooltip",
            () -> Config.strictOreGenSuppression,
            value -> Config.strictOreGenSuppression = value,
            true);
        builder.enumCycle(
            general,
            "config.fortuneores.genMode",
            "config.fortuneores.genMode.tooltip",
            () -> Config.genMode,
            value -> Config.genMode = value,
            OreGenMode.REPLACE,
            new OreGenMode[] { OreGenMode.VANILLA, OreGenMode.REPLACE, OreGenMode.CUSTOM, OreGenMode.DISABLED });
        builder.bool(
            general,
            "config.fortuneores.rawOreForAll",
            "config.fortuneores.rawOreForAll.tooltip",
            () -> Config.rawOreForAll,
            value -> Config.rawOreForAll = value,
            false);
        builder.enumCycle(
            general,
            "config.fortuneores.veinType",
            "config.fortuneores.veinType.tooltip",
            () -> Config.veinType,
            value -> Config.veinType = value,
            VeinType.VANILLA,
            VeinType.values());
        builder.integer(
            general,
            "config.fortuneores.gregVeinSpacing",
            "config.fortuneores.gregVeinSpacing.tooltip",
            () -> Config.gregVeinSpacing,
            value -> Config.gregVeinSpacing = clamp(value, 1, 32),
            3,
            1,
            32);
        builder.integer(
            general,
            "config.fortuneores.gregVeinChance",
            "config.fortuneores.gregVeinChance.tooltip",
            () -> Config.gregVeinChance,
            value -> Config.gregVeinChance = clamp(value, 1, 100),
            100,
            1,
            100);
        builder.bool(
            general,
            "config.fortuneores.debugLogging",
            "config.fortuneores.debugLogging.tooltip",
            () -> Config.debugLogging,
            value -> Config.debugLogging = value,
            false);

        // One field per rock: the whole list is longer than a text field can hold.
        MbConfigCategory rocks = builder.category("rocks", "config.fortuneores.category.rocks", UiIcons.DIAMOND_ORE);
        for (int i = 0; i < HostRock.MAX_ROCKS; i++) {
            final int index = i;
            builder.string(
                rocks,
                "config.fortuneores.hostRock." + (i + 1),
                "config.fortuneores.hostRock.tooltip",
                () -> rock(Config.hostRocks, index),
                value -> setRock(index, value),
                rock(Config.defaultHostRocks(), index));
        }

        MbConfigCategory ores = builder.category("ores", "config.fortuneores.category.ores", UiIcons.DIAMOND_ORE);
        for (Ore ore : FortuneOres.oreStorage) {
            buildOre(builder, ores, ore);
        }

        MbConfigCategory integration = builder
            .category("integration", "config.fortuneores.category.integration", UiIcons.HOPPER);
        builder.bool(
            integration,
            "config.fortuneores.techModIntegration",
            "config.fortuneores.techModIntegration.tooltip",
            () -> Config.techModIntegration,
            value -> Config.techModIntegration = value,
            true);
        builder.integer(
            integration,
            "config.fortuneores.machineOutputMultiplier",
            "config.fortuneores.machineOutputMultiplier.tooltip",
            () -> Config.machineOutputMultiplier,
            value -> Config.machineOutputMultiplier = clamp(value, 1, 64),
            2,
            1,
            64);
        builder.bool(
            integration,
            "config.fortuneores.tinkersIntegration",
            "config.fortuneores.tinkersIntegration.tooltip",
            () -> Config.tinkersIntegration,
            value -> Config.tinkersIntegration = value,
            true);
        builder.bool(
            integration,
            "config.fortuneores.thaumcraftIntegration",
            "config.fortuneores.thaumcraftIntegration.tooltip",
            () -> Config.thaumcraftIntegration,
            value -> Config.thaumcraftIntegration = value,
            true);
        builder.bool(
            integration,
            "config.fortuneores.oreDictTooltips",
            "config.fortuneores.oreDictTooltips.tooltip",
            () -> Config.oreDictTooltips,
            value -> Config.oreDictTooltips = value,
            false);

        builder.onSave(() -> {
            Config.save();
            OreSprites.reloadIfChanged();
        });
    }

    private void buildOre(MbConfigScreenBuilder builder, MbConfigCategory parent, final Ore ore) {
        Ore.Defaults defaults = ore.defaults;
        String slug = ore.name.toLowerCase(Locale.ROOT);
        MbConfigCategory category = builder.category(parent, "ore." + slug, "tile.fortuneores.ore." + slug + ".name");

        builder.bool(
            category,
            "config.fortuneores.ore.enableRawOre",
            "config.fortuneores.ore.enableRawOre.tooltip",
            () -> ore.enableRawOre,
            value -> ore.enableRawOre = value,
            defaults == null ? ore.enableRawOre : defaults.enableRawOre);
        builder.enumCycle(
            category,
            "config.fortuneores.ore.genMode",
            "config.fortuneores.ore.genMode.tooltip",
            () -> ore.genMode,
            value -> ore.genMode = value,
            defaults == null ? ore.genMode : defaults.genMode,
            OreGenMode.values());
        builder.bool(
            category,
            "config.fortuneores.ore.dropFinishedItem",
            "config.fortuneores.ore.dropFinishedItem.tooltip",
            () -> ore.dropFinishedItem,
            value -> ore.dropFinishedItem = value,
            defaults == null ? ore.dropFinishedItem : defaults.dropFinishedItem);
        builder.integer(
            category,
            "config.fortuneores.ore.texturePattern",
            "config.fortuneores.ore.texturePattern.tooltip",
            () -> ore.texturePattern,
            value -> ore.texturePattern = clamp(value, 1, OreLooks.PATTERN_COUNT),
            defaults == null ? ore.texturePattern : defaults.texturePattern,
            1,
            OreLooks.PATTERN_COUNT);
        builder.integer(
            category,
            "config.fortuneores.ore.rawTexturePattern",
            "config.fortuneores.ore.rawTexturePattern.tooltip",
            () -> ore.rawTexturePattern,
            value -> ore.rawTexturePattern = clamp(value, 1, OreLooks.RAW_PATTERN_COUNT),
            defaults == null ? ore.rawTexturePattern : defaults.rawTexturePattern,
            1,
            OreLooks.RAW_PATTERN_COUNT);
        builder.string(
            category,
            "config.fortuneores.ore.textureColor",
            "config.fortuneores.ore.textureColor.tooltip",
            () -> Config.formatColor(ore.textureColor),
            value -> {
                int color = Config.parseColor(value);
                if (color >= 0) ore.textureColor = color;
            },
            Config.formatColor(defaults == null ? ore.textureColor : defaults.textureColor));
        builder.enumCycle(
            category,
            "config.fortuneores.ore.textureAnimation",
            "config.fortuneores.ore.textureAnimation.tooltip",
            () -> ore.textureAnimation,
            value -> ore.textureAnimation = value,
            defaults == null ? ore.textureAnimation : defaults.textureAnimation,
            PatternAnimation.values());
        builder.enumCycle(
            category,
            "config.fortuneores.ore.veinType",
            "config.fortuneores.ore.veinType.tooltip",
            () -> ore.veinType,
            value -> ore.veinType = value,
            defaults == null ? ore.veinType : defaults.veinType,
            OreVeinType.values());
        builder.integer(
            category,
            "config.fortuneores.ore.gregVeinWeight",
            "config.fortuneores.ore.gregVeinWeight.tooltip",
            () -> ore.gregVeinWeight,
            value -> ore.gregVeinWeight = clamp(value, 0, 1000),
            defaults == null ? ore.gregVeinWeight : defaults.gregVeinWeight,
            0,
            1000);
        builder.integer(
            category,
            "config.fortuneores.ore.gregVeinSize",
            "config.fortuneores.ore.gregVeinSize.tooltip",
            () -> ore.gregVeinSize,
            value -> ore.gregVeinSize = clamp(value, 1, 64),
            defaults == null ? ore.gregVeinSize : defaults.gregVeinSize,
            1,
            64);
        builder.integer(
            category,
            "config.fortuneores.ore.gregVeinDensity",
            "config.fortuneores.ore.gregVeinDensity.tooltip",
            () -> ore.gregVeinDensity,
            value -> ore.gregVeinDensity = clamp(value, 1, 32),
            defaults == null ? ore.gregVeinDensity : defaults.gregVeinDensity,
            1,
            32);
        builder.integer(
            category,
            "config.fortuneores.ore.gregMinY",
            "config.fortuneores.ore.gregMinY.tooltip",
            () -> ore.gregMinY,
            value -> {
                ore.gregMinY = clamp(value, -1, 255);
                if (ore.gregMaxY >= 0 && ore.gregMaxY < ore.gregMinY) ore.gregMaxY = ore.gregMinY;
            },
            defaults == null ? ore.gregMinY : defaults.gregMinY,
            -1,
            255);
        builder.integer(
            category,
            "config.fortuneores.ore.gregMaxY",
            "config.fortuneores.ore.gregMaxY.tooltip",
            () -> ore.gregMaxY,
            value -> {
                int height = clamp(value, -1, 255);
                ore.gregMaxY = height >= 0 && height < ore.gregMinY ? ore.gregMinY : height;
            },
            defaults == null ? ore.gregMaxY : defaults.gregMaxY,
            -1,
            255);
        builder.bool(
            category,
            "config.fortuneores.ore.enableFortune",
            "config.fortuneores.ore.enableFortune.tooltip",
            () -> ore.enableFortune,
            value -> ore.enableFortune = value,
            defaults == null ? ore.enableFortune : defaults.enableFortune);
        builder.integer(
            category,
            "config.fortuneores.ore.maxDropWithFortune",
            "config.fortuneores.ore.maxDropWithFortune.tooltip",
            () -> ore.maxDropWithFortune,
            value -> ore.maxDropWithFortune = clamp(value, 0, 4096),
            defaults == null ? ore.maxDropWithFortune : defaults.maxDropWithFortune,
            0,
            4096);
        builder.bool(
            category,
            "config.fortuneores.ore.enableXpDrop",
            "config.fortuneores.ore.enableXpDrop.tooltip",
            () -> ore.enableXpDrop,
            value -> ore.enableXpDrop = value,
            defaults == null ? ore.enableXpDrop : defaults.enableXpDrop);
        builder.integer(
            category,
            "config.fortuneores.ore.xpDropMin",
            "config.fortuneores.ore.xpDropMin.tooltip",
            () -> ore.xpDropMin,
            value -> {
                ore.xpDropMin = clamp(value, 0, 255);
                if (ore.xpDropMax < ore.xpDropMin) ore.xpDropMax = ore.xpDropMin;
            },
            defaults == null ? ore.xpDropMin : defaults.xpDropMin,
            0,
            255);
        builder.integer(
            category,
            "config.fortuneores.ore.xpDropMax",
            "config.fortuneores.ore.xpDropMax.tooltip",
            () -> ore.xpDropMax,
            value -> ore.xpDropMax = Math.max(ore.xpDropMin, clamp(value, 0, 255)),
            defaults == null ? ore.xpDropMax : defaults.xpDropMax,
            0,
            255);
        builder.integer(
            category,
            "config.fortuneores.ore.baseDrop",
            "config.fortuneores.ore.baseDrop.tooltip",
            () -> ore.dropCount,
            value -> {
                ore.dropCount = clamp(value, 0, 64);
                if (ore.dropCountMax < ore.dropCount) ore.dropCountMax = ore.dropCount;
            },
            defaults == null ? ore.dropCount : defaults.dropCount,
            0,
            64);
        builder.integer(
            category,
            "config.fortuneores.ore.baseDropMax",
            "config.fortuneores.ore.baseDropMax.tooltip",
            () -> ore.dropCountMax,
            value -> ore.dropCountMax = Math.max(ore.dropCount, clamp(value, 0, 64)),
            defaults == null ? ore.dropCountMax : defaults.dropCountMax,
            0,
            64);
        builder.integer(
            category,
            "config.fortuneores.ore.smeltCount",
            "config.fortuneores.ore.smeltCount.tooltip",
            () -> ore.smeltCount,
            value -> ore.smeltCount = clamp(value, 1, 64),
            defaults == null ? ore.smeltCount : defaults.smeltCount,
            1,
            64);
        builder.integer(
            category,
            "config.fortuneores.ore.minY",
            "config.fortuneores.ore.minY.tooltip",
            () -> ore.minY,
            value -> {
                ore.minY = clamp(value, 0, 255);
                if (ore.maxY < ore.minY) ore.maxY = ore.minY;
            },
            defaults == null ? ore.minY : defaults.minY,
            0,
            255);
        builder.integer(
            category,
            "config.fortuneores.ore.maxY",
            "config.fortuneores.ore.maxY.tooltip",
            () -> ore.maxY,
            value -> ore.maxY = Math.max(ore.minY, clamp(value, 0, 255)),
            defaults == null ? ore.maxY : defaults.maxY,
            0,
            255);
        builder.integer(
            category,
            "config.fortuneores.ore.veinSize",
            "config.fortuneores.ore.veinSize.tooltip",
            () -> ore.veinSize,
            value -> ore.veinSize = clamp(value, 1, 64),
            defaults == null ? ore.veinSize : defaults.veinSize,
            1,
            64);
        builder.integer(
            category,
            "config.fortuneores.ore.veinsPerChunk",
            "config.fortuneores.ore.veinsPerChunk.tooltip",
            () -> ore.veinsPerChunk,
            value -> ore.veinsPerChunk = clamp(value, 0, 64),
            defaults == null ? ore.veinsPerChunk : defaults.veinsPerChunk,
            0,
            64);
        builder.integer(
            category,
            "config.fortuneores.ore.veinChance",
            "config.fortuneores.ore.veinChance.tooltip",
            () -> ore.veinChance,
            value -> ore.veinChance = clamp(value, 1, 100),
            defaults == null ? ore.veinChance : defaults.veinChance,
            1,
            100);
        builder.integer(
            category,
            "config.fortuneores.ore.harvestLevel",
            "config.fortuneores.ore.harvestLevel.tooltip",
            () -> ore.harvestLevel,
            value -> ore.harvestLevel = clamp(value, 0, 3),
            defaults == null ? ore.harvestLevel : defaults.harvestLevel,
            0,
            3);
        builder.bool(
            category,
            "config.fortuneores.ore.spawnOverworld",
            "config.fortuneores.ore.spawnOverworld.tooltip",
            () -> ore.spawnOverworld,
            value -> ore.spawnOverworld = value,
            defaults == null ? ore.spawnOverworld : defaults.spawnOverworld);
        builder.bool(
            category,
            "config.fortuneores.ore.spawnNether",
            "config.fortuneores.ore.spawnNether.tooltip",
            () -> ore.spawnNether,
            value -> ore.spawnNether = value,
            defaults == null ? ore.spawnNether : defaults.spawnNether);
        builder.bool(
            category,
            "config.fortuneores.ore.spawnEnd",
            "config.fortuneores.ore.spawnEnd.tooltip",
            () -> ore.spawnEnd,
            value -> ore.spawnEnd = value,
            defaults == null ? ore.spawnEnd : defaults.spawnEnd);
        builder.string(
            category,
            "config.fortuneores.ore.dimensionIds",
            "config.fortuneores.ore.dimensionIds.tooltip",
            () -> joinInts(ore.dimensionIds),
            value -> ore.dimensionIds = parseInts(value),
            defaults == null ? joinInts(ore.dimensionIds) : joinInts(defaults.dimensionIds));
        builder.integer(
            category,
            "config.fortuneores.ore.netherMinY",
            "config.fortuneores.ore.netherMinY.tooltip",
            () -> ore.netherMinY,
            value -> {
                ore.netherMinY = clamp(value, -1, 255);
                if (ore.netherMinY >= 0 && ore.netherMaxY >= 0 && ore.netherMaxY < ore.netherMinY) {
                    ore.netherMaxY = ore.netherMinY;
                }
            },
            defaults == null ? ore.netherMinY : defaults.netherMinY,
            -1,
            255);
        builder.integer(
            category,
            "config.fortuneores.ore.netherMaxY",
            "config.fortuneores.ore.netherMaxY.tooltip",
            () -> ore.netherMaxY,
            value -> {
                int height = clamp(value, -1, 255);
                ore.netherMaxY = height >= 0 && height < ore.netherMinY ? ore.netherMinY : height;
            },
            defaults == null ? ore.netherMaxY : defaults.netherMaxY,
            -1,
            255);
        builder.integer(
            category,
            "config.fortuneores.ore.endMinY",
            "config.fortuneores.ore.endMinY.tooltip",
            () -> ore.endMinY,
            value -> {
                ore.endMinY = clamp(value, -1, 255);
                if (ore.endMinY >= 0 && ore.endMaxY >= 0 && ore.endMaxY < ore.endMinY) {
                    ore.endMaxY = ore.endMinY;
                }
            },
            defaults == null ? ore.endMinY : defaults.endMinY,
            -1,
            255);
        builder.integer(
            category,
            "config.fortuneores.ore.endMaxY",
            "config.fortuneores.ore.endMaxY.tooltip",
            () -> ore.endMaxY,
            value -> {
                int height = clamp(value, -1, 255);
                ore.endMaxY = height >= 0 && height < ore.endMinY ? ore.endMinY : height;
            },
            defaults == null ? ore.endMaxY : defaults.endMaxY,
            -1,
            255);
        builder.string(
            category,
            "config.fortuneores.ore.biomes",
            "config.fortuneores.ore.biomes.tooltip",
            () -> joinRules(ore.biomeRules),
            value -> {
                ore.biomeRules = splitRules(value);
                ore.biomes = BiomeFilter.parse(ore.name, ore.biomeRules);
            },
            defaults == null ? joinRules(ore.biomeRules) : joinRules(defaults.biomeRules));
        // Edited per ore: the whole ForeignOreBlocks list is longer than a text field can hold.
        builder.string(
            category,
            "config.fortuneores.ore.foreignOreBlocks",
            "config.fortuneores.ore.foreignOreBlocks.tooltip",
            () -> joinRules(ore.foreignBlockIds.toArray(new String[0])),
            value -> ore.foreignBlockIds = new ArrayList<String>(Arrays.asList(splitRules(value))),
            defaults == null ? "" : joinRules(defaults.foreignBlockIds));
    }

    private static String rock(String[] rocks, int index) {
        return index < rocks.length && !Config.NO_ROCK.equals(rocks[index]) ? rocks[index] : "";
    }

    private static void setRock(int index, String value) {
        // Config.save() trims the unused numbers at the end again.
        String[] rocks = Arrays.copyOf(Config.hostRocks, Math.max(Config.hostRocks.length, index + 1));
        rocks[index] = value;
        Config.hostRocks = rocks;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String joinInts(int[] values) {
        if (values == null || values.length == 0) return "";
        StringBuilder text = new StringBuilder();
        for (int value : values) {
            if (text.length() > 0) text.append(", ");
            text.append(value);
        }
        return text.toString();
    }

    private static int[] parseInts(String text) {
        if (text == null || text.trim()
            .isEmpty()) {
            return new int[0];
        }

        String[] parts = text.split("[,\\s]+");
        List<Integer> values = new ArrayList<Integer>();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            try {
                values.add(Integer.parseInt(part));
            } catch (NumberFormatException ignored) {
                // A typo must not discard the correctly typed ids around it.
            }
        }

        int[] result = new int[values.size()];
        for (int i = 0; i < values.size(); i++) result[i] = values.get(i);
        return result;
    }

    private static String joinRules(String[] rules) {
        if (rules == null || rules.length == 0) return "";
        StringBuilder text = new StringBuilder();
        for (String rule : rules) {
            if (rule == null || rule.trim()
                .isEmpty()) continue;
            if (text.length() > 0) text.append("; ");
            text.append(rule.trim());
        }
        return text.toString();
    }

    private static String[] splitRules(String text) {
        if (text == null || text.trim()
            .isEmpty()) {
            return new String[0];
        }

        String[] parts = text.split(";");
        List<String> rules = new ArrayList<String>();
        for (String part : parts) {
            String rule = part.trim();
            if (!rule.isEmpty()) rules.add(rule);
        }
        return rules.toArray(new String[0]);
    }
}
