// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Registry of all built-in fireworks (150 shells across 7 categories). */
public final class FireworkRegistry {
    public record Theme(String id, String zh, String en, int c1, int c2, ColorMode mode) {
    }

    private static final Theme RED = new Theme("red", "红", "Red", 0xFF3355, 0xFF3355, ColorMode.SOLID);
    private static final Theme GOLD = new Theme("gold", "金", "Gold", 0xFFD700, 0xFFB000, ColorMode.GRADIENT);
    private static final Theme BLUE = new Theme("blue", "蓝", "Blue", 0x3399FF, 0x66CCFF, ColorMode.GRADIENT);
    private static final Theme PURPLE = new Theme("purple", "紫", "Purple", 0xAA66FF, 0xFF66CC, ColorMode.GRADIENT);
    private static final Theme CYAN = new Theme("cyan", "青", "Cyan", 0x33FFCC, 0x33AAFF, ColorMode.GRADIENT);
    private static final Theme GREEN = new Theme("green", "绿", "Green", 0x33FF66, 0xAAFF66, ColorMode.GRADIENT);
    private static final Theme PINK = new Theme("pink", "粉", "Pink", 0xFF66CC, 0xFFFFFF, ColorMode.GRADIENT);
    private static final Theme WHITE = new Theme("white", "白", "White", 0xFFFFFF, 0xFFFFFF, ColorMode.SOLID);
    private static final Theme SILVER = new Theme("silver", "银", "Silver", 0xCCDDFF, 0xFFFFFF, ColorMode.GRADIENT);
    private static final Theme RAINBOW = new Theme("rainbow", "彩", "Rainbow", 0xFFFFFF, 0x66CCFF, ColorMode.RAINBOW);
    private static final Theme RED_GOLD = new Theme("red_gold", "红金", "Red Gold", 0xFF3355, 0xFFD700, ColorMode.GRADIENT);
    private static final Theme BLUE_WHITE = new Theme("blue_white", "蓝白", "Blue White", 0x3399FF, 0xFFFFFF, ColorMode.GRADIENT);
    private static final Theme PURPLE_CYAN = new Theme("purple_cyan", "紫青", "Purple Cyan", 0xAA66FF, 0x33FFCC, ColorMode.GRADIENT);
    private static final Theme GREEN_PINK = new Theme("green_pink", "绿粉", "Green Pink", 0x33FF66, 0xFF66CC, ColorMode.GRADIENT);
    private static final Theme GOLD_PURPLE = new Theme("gold_purple", "金紫", "Gold Purple", 0xFFD700, 0xAA66FF, ColorMode.GRADIENT);
    private static final Theme CYAN_PINK = new Theme("cyan_pink", "青粉", "Cyan Pink", 0x33FFCC, 0xFF66CC, ColorMode.GRADIENT);
    private static final Theme RED_BLUE = new Theme("red_blue", "红蓝", "Red Blue", 0xFF3355, 0x3399FF, ColorMode.GRADIENT);
    private static final Theme ORANGE = new Theme("orange", "橙", "Orange", 0xFF8800, 0xFFD700, ColorMode.GRADIENT);

    private static final List<FireworkPreset> PRESETS = new ArrayList<>();
    private static final Map<String, FireworkPreset> BY_ID = new HashMap<>();

    static {
        // ---- 球形 ----
        theme(FireworkFamily.PEONY, RED, GOLD, BLUE, PURPLE, RAINBOW);
        theme(FireworkFamily.CHRYSANTHEMUM, GOLD, SILVER, RED, RAINBOW);
        theme(FireworkFamily.WILLOW, GOLD, ORANGE, SILVER);
        theme(FireworkFamily.CROWN, SILVER, GOLD, WHITE, RAINBOW);
        theme(FireworkFamily.NEBULA, PURPLE_CYAN, BLUE_WHITE, RED_GOLD, RAINBOW);
        theme(FireworkFamily.BEES, GOLD, ORANGE, GREEN);
        theme(FireworkFamily.DANDELION, WHITE, GOLD, CYAN);
        theme(FireworkFamily.STROBE, WHITE, RAINBOW, GOLD);
        theme(FireworkFamily.CRACKLE, GOLD, WHITE, RAINBOW);
        theme(FireworkFamily.COLOR_CHANGE, RED_GOLD, BLUE_WHITE, GREEN_PINK, PURPLE_CYAN);
        theme(FireworkFamily.JELLYFISH, PURPLE_CYAN, BLUE_WHITE, WHITE);

        // ---- 环形 ----
        theme(FireworkFamily.PISTIL, RED_GOLD, BLUE_WHITE, PURPLE_CYAN);
        theme(FireworkFamily.RING, RED, GOLD, BLUE, CYAN, RAINBOW);
        theme(FireworkFamily.DOUBLE_RING, RED_BLUE, GOLD_PURPLE, CYAN_PINK, GREEN_PINK);
        theme(FireworkFamily.TRIPLE_RING, RED_GOLD, CYAN_PINK, RAINBOW);
        theme(FireworkFamily.SATURN, GOLD, SILVER, BLUE_WHITE, RAINBOW);

        // ---- 图案 ----
        theme(FireworkFamily.HEART, RED, PINK, WHITE, RAINBOW);
        theme(FireworkFamily.STAR5, GOLD, WHITE, BLUE, RAINBOW);
        theme(FireworkFamily.STAR6, CYAN, WHITE, PURPLE, RAINBOW);
        theme(FireworkFamily.CROSS, WHITE, GOLD, BLUE);
        theme(FireworkFamily.X_CROSS, RED, CYAN, PURPLE);
        theme(FireworkFamily.SNOWFLAKE, WHITE, CYAN, RAINBOW);
        theme(FireworkFamily.SMILEY, GOLD, WHITE);
        theme(FireworkFamily.BUTTERFLY, CYAN_PINK, PURPLE_CYAN, RAINBOW);
        theme(FireworkFamily.ROSE, RED, PINK, WHITE);
        theme(FireworkFamily.LOTUS, PINK, WHITE, GOLD);
        theme(FireworkFamily.CUBE, CYAN, PURPLE, WHITE);
        theme(FireworkFamily.GALAXY, PURPLE_CYAN, GOLD, GREEN, RAINBOW);
        theme(FireworkFamily.SPIRAL, BLUE, PURPLE, RAINBOW);

        // ---- 特效 ----
        theme(FireworkFamily.PALM, GOLD, ORANGE, SILVER);
        theme(FireworkFamily.WATERFALL, BLUE_WHITE, SILVER, CYAN);
        theme(FireworkFamily.PEACOCK, CYAN, GOLD_PURPLE, RAINBOW);
        theme(FireworkFamily.FAN, RED_GOLD, BLUE_WHITE, RAINBOW);
        theme(FireworkFamily.PINWHEEL, RED, CYAN, RAINBOW);
        theme(FireworkFamily.WAVE, CYAN, BLUE, WHITE);
        theme(FireworkFamily.TORNADO, SILVER, GOLD, CYAN);

        // ---- 组合 ----
        theme(FireworkFamily.BALL_IN_BALL, RED_GOLD, BLUE_WHITE, PURPLE_CYAN, RAINBOW);
        theme(FireworkFamily.DOUBLE_BURST, RED_GOLD, BLUE_WHITE, PURPLE_CYAN, GREEN_PINK);
        theme(FireworkFamily.TRIPLE_BURST, RED_GOLD, CYAN_PINK, RAINBOW);

        // ---- 地面 ----
        theme(FireworkFamily.VOLCANO, ORANGE, GOLD, RED);
        theme(FireworkFamily.FOUNTAIN, GOLD, SILVER, BLUE);

        // ---- 火箭 ----
        theme(FireworkFamily.COMET, BLUE_WHITE, GOLD, RED);
        theme(FireworkFamily.METEOR, CYAN, GOLD_PURPLE, PURPLE);
        theme(FireworkFamily.ROCKET, WHITE, GOLD, RAINBOW);

        // ---- 新真实弹种 ----
        theme(FireworkFamily.CROSSETTE, RED_GOLD, BLUE_WHITE, RAINBOW);
        theme(FireworkFamily.FISH, CYAN, GOLD, BLUE_WHITE);
        theme(FireworkFamily.HORSETAIL, GOLD, SILVER, ORANGE);
        theme(FireworkFamily.DIAMOND, WHITE, CYAN, GOLD);
        theme(FireworkFamily.TRIANGLE, RED, GOLD, CYAN);
        theme(FireworkFamily.NOTE, PURPLE_CYAN, GOLD, RAINBOW);
        theme(FireworkFamily.GHOST, WHITE, GREEN_PINK, PURPLE_CYAN);
        theme(FireworkFamily.PARACHUTE, WHITE, SILVER, BLUE_WHITE);
        theme(FireworkFamily.SERPENT, SILVER, GOLD, CYAN);
        theme(FireworkFamily.MINE, ORANGE, GOLD, RED);
        theme(FireworkFamily.MULTI_BREAK, RED_GOLD, BLUE_WHITE, RAINBOW);
        theme(FireworkFamily.GLITTER, GOLD, SILVER, RAINBOW);
        theme(FireworkFamily.TILT_RING, RED_BLUE, GOLD_PURPLE, CYAN_PINK);
        theme(FireworkFamily.SWARM, GOLD, CYAN, PURPLE_CYAN);

        // ---- 文字 ----
        register(new FireworkPreset(FireworkFamily.TEXT, "love", "LOVE", "Love",
                0xFF3355, 0xFFD700, ColorMode.GRADIENT, "LOVE", 1.0, 1.0));
        register(new FireworkPreset(FireworkFamily.TEXT, "year", "2026", "2026",
                0x33FFCC, 0x3399FF, ColorMode.GRADIENT, "2026", 1.0, 1.0));
        register(new FireworkPreset(FireworkFamily.TEXT, "hello", "你好", "Hello",
                0xFFD700, 0xFF66CC, ColorMode.GRADIENT, "你好", 1.0, 1.0));
        register(new FireworkPreset(FireworkFamily.TEXT, "newyear", "新年快乐", "Happy New Year",
                0xFF3355, 0xFFD700, ColorMode.GRADIENT, "新年快乐", 1.0, 1.0));
        register(new FireworkPreset(FireworkFamily.TEXT, "custom", "自定义", "Custom",
                0xFFFFFF, 0x66CCFF, ColorMode.RAINBOW, "MC", 1.0, 1.0));

        FestivalPresets.register(PRESETS);
        for (FireworkPreset preset : PRESETS) {
            BY_ID.put(preset.id, preset);
        }
    }

    private FireworkRegistry() {
    }

    private static void register(FireworkPreset preset) {
        PRESETS.add(preset);
    }

    private static void theme(FireworkFamily family, Theme... themes) {
        for (Theme theme : themes) {
            FireworkPreset preset = new FireworkPreset(family, theme.id, theme.zh, theme.en,
                    theme.c1, theme.c2, theme.mode, 1.0, 1.0);
            PRESETS.add(preset);
        }
    }

    public static List<FireworkPreset> all() {
        return Collections.unmodifiableList(PRESETS);
    }

    public static FireworkPreset byId(String id) {
        return BY_ID.get(id);
    }

    public static List<FireworkPreset> byCategory(String category) {
        List<FireworkPreset> out = new ArrayList<>();
        if ("节日".equals(category)) {
            for (FireworkPreset preset : PRESETS) {
                if (preset.festival != null) {
                    out.add(preset);
                }
            }
            return out;
        }
        for (FireworkPreset preset : PRESETS) {
            if (preset.category.equals(category)) {
                out.add(preset);
            }
        }
        return out;
    }

    public static List<Festival> festivals() {
        return Festival.ALL;
    }

    public static List<FireworkPreset> byFestival(String festivalId) {
        List<FireworkPreset> out = new ArrayList<>();
        for (FireworkPreset preset : PRESETS) {
            if (festivalId != null && festivalId.equals(preset.festival)) {
                out.add(preset);
            }
        }
        return out;
    }

    public static int count() {
        return PRESETS.size();
    }

    public static String[] categories() {
        return FireworkFamily.CATEGORIES;
    }
}
