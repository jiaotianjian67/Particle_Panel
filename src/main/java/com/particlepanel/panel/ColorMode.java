// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

/** How a layer derives its particle colors. */
public enum ColorMode {
    SOLID("solid", "单色", "Solid"),
    GRADIENT("gradient", "渐变", "Gradient"),
    RAINBOW("rainbow", "彩虹", "Rainbow");

    public final String id;
    public final String zh;
    public final String en;

    ColorMode(String id, String zh, String en) {
        this.id = id;
        this.zh = zh;
        this.en = en;
    }

    public String display() {
        return this.zh;
    }

    public ColorMode next() {
        ColorMode[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    public static ColorMode byId(String id) {
        for (ColorMode mode : values()) {
            if (mode.id.equals(id)) {
                return mode;
            }
        }
        return SOLID;
    }
}
