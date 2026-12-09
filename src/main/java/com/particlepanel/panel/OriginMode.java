// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

/** Origin modes for a scene. */
public enum OriginMode {
    PLAYER("player", "面前", "Front"),
    CROSSHAIR("crosshair", "准星", "Crosshair"),
    MANUAL("manual", "自定义", "Manual"),
    FEET("feet", "脚下", "Feet");

    public final String id;
    public final String zh;
    public final String en;

    OriginMode(String id, String zh, String en) {
        this.id = id;
        this.zh = zh;
        this.en = en;
    }

    public String display() {
        return this.zh;
    }

    public static OriginMode byId(String id) {
        for (OriginMode mode : values()) {
            if (mode.id.equals(id)) {
                return mode;
            }
        }
        return PLAYER;
    }
}
