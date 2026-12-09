// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

/**
 * Built-in particle presets. Each preset defines a shape generator plus sane defaults.
 */
public enum PresetKind {
    SPHERE("sphere", "球体", "Sphere", 3.0, 400, 90),
    RING("ring", "圆环", "Ring", 3.0, 260, 100),
    HELIX("helix", "双螺旋", "Helix", 3.0, 420, 120),
    HEART("heart", "心形", "Heart", 2.2, 420, 120),
    STAR("star", "星芒", "Starburst", 3.0, 360, 100),
    GALAXY("galaxy", "银河", "Galaxy", 4.0, 700, 140),
    FIREWORK("firework", "烟花", "Firework", 3.0, 260, 60),
    SNOWFLAKE("snowflake", "雪花", "Snowflake", 3.0, 600, 120),
    DNA("dna", "DNA 双螺旋", "DNA", 2.4, 420, 120),
    CUBE("cube", "立方体", "Cube", 3.0, 300, 100),
    WAVE("wave", "波浪", "Wave", 4.0, 520, 110),
    TORNADO("tornado", "龙卷风", "Tornado", 2.6, 560, 130),
    VORTEX("vortex", "漩涡", "Vortex", 3.0, 520, 100),
    ORBIT("orbit", "行星轨道", "Orbits", 3.0, 420, 120);

    public final String id;
    public final String zh;
    public final String en;
    public final double scale;
    public final int count;
    public final int life;

    PresetKind(String id, String zh, String en, double scale, int count, int life) {
        this.id = id;
        this.zh = zh;
        this.en = en;
        this.scale = scale;
        this.count = count;
        this.life = life;
    }

    public String display() {
        return this.zh;
    }

    public static PresetKind byId(String id) {
        for (PresetKind kind : values()) {
            if (kind.id.equals(id)) {
                return kind;
            }
        }
        return SPHERE;
    }

    public static PresetKind byIndex(int index) {
        PresetKind[] values = values();
        if (index < 0 || index >= values.length) {
            return SPHERE;
        }
        return values[index];
    }
}
