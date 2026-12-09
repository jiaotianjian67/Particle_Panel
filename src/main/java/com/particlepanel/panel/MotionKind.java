// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

/**
 * Extra per-tick motion / color animation applied to every particle of a layer.
 * Each kind maps to a small expression understood by AnotherColorBlock's expression engine.
 */
public enum MotionKind {
    NONE("none", "静止", "Still"),
    SPIN_Y("spin_y", "绕Y轴旋转", "Spin Y"),
    SPIN_Z("spin_z", "绕Z轴旋转", "Spin Z"),
    EXPAND("expand", "向外扩散", "Expand"),
    CONTRACT("contract", "向内收缩", "Contract"),
    RISE("rise", "上升", "Rise"),
    FALL("fall", "下落", "Fall"),
    SWIRL("swirl", "螺旋上升", "Swirl"),
    WAVE("wave", "波浪起伏", "Wave"),
    RAINBOW("rainbow", "彩虹循环", "Rainbow"),
    TWINKLE("twinkle", "闪烁", "Twinkle"),
    ORBIT_TILT("orbit_tilt", "倾斜环绕", "Tilt Orbit");

    public final String id;
    public final String zh;
    public final String en;

    MotionKind(String id, String zh, String en) {
        this.id = id;
        this.zh = zh;
        this.en = en;
    }

    public String display() {
        return this.zh;
    }

    public static MotionKind byId(String id) {
        for (MotionKind kind : values()) {
            if (kind.id.equals(id)) {
                return kind;
            }
        }
        return NONE;
    }

    public MotionKind next() {
        MotionKind[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }
}
