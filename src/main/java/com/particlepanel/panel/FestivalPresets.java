// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.List;

/**
 * Generates 20 themed presets per festival from the existing shell families, giving every
 * holiday its own palette and text shell (22 festivals x 20 = 440 presets).
 */
public final class FestivalPresets {
    private static final FireworkFamily[] FAMILIES = {
            FireworkFamily.PEONY, FireworkFamily.CHRYSANTHEMUM, FireworkFamily.WILLOW,
            FireworkFamily.CROWN, FireworkFamily.NEBULA, FireworkFamily.RING,
            FireworkFamily.TILT_RING, FireworkFamily.HEART, FireworkFamily.STAR5,
            FireworkFamily.STAR6, FireworkFamily.SNOWFLAKE, FireworkFamily.SMILEY,
            FireworkFamily.LOTUS, FireworkFamily.GALAXY, FireworkFamily.GLITTER,
            FireworkFamily.PALM, FireworkFamily.PEACOCK, FireworkFamily.CROSSETTE,
            FireworkFamily.DOUBLE_BURST, FireworkFamily.TEXT
    };

    private FestivalPresets() {
    }

    public static void register(List<FireworkPreset> out) {
        for (Festival festival : Festival.ALL) {
            for (int i = 0; i < FAMILIES.length; i++) {
                FireworkFamily family = FAMILIES[i];
                int c1;
                int c2;
                ColorMode mode;
                switch (i % 4) {
                    case 0 -> {
                        c1 = festival.c1();
                        c2 = festival.c2();
                        mode = ColorMode.GRADIENT;
                    }
                    case 1 -> {
                        c1 = festival.c2();
                        c2 = festival.c3();
                        mode = ColorMode.GRADIENT;
                    }
                    case 2 -> {
                        c1 = festival.c3();
                        c2 = festival.c1();
                        mode = ColorMode.GRADIENT;
                    }
                    default -> {
                        c1 = festival.c1();
                        c2 = festival.c3();
                        mode = ColorMode.RAINBOW;
                    }
                }
                String text = family == FireworkFamily.TEXT ? festival.text() : "";
                FireworkPreset preset = new FireworkPreset(family, "fest_" + festival.id() + "_" + i,
                        festival.zh() + "·" + family.zh, festival.en() + " " + family.en,
                        c1, c2, mode, text, 0.95 + (i % 5) * 0.045, 1.0);
                preset.festival = festival.id();
                preset.zh = festival.zh() + "·" + family.zh + "·" + variantName(i);
                preset.en = festival.en() + " " + family.en + " " + variantName(i);
                out.add(preset);
            }
        }
    }

    private static String variantName(int index) {
        return switch (index % 5) {
            case 0 -> "金";
            case 1 -> "彩";
            case 2 -> "银";
            case 3 -> "红";
            default -> "幻";
        };
    }
}
