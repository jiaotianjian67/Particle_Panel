// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

/**
 * Built-in UI visual style presets inspired by Axiom / Dear ImGui, Visual Studio,
 * VS Code, Google Material, and Windows Metro Tiles.
 */
public enum UiThemePreset {
    AXIOM(
            "Axiom",
            92, 0, 0,
            0x0E1015, 0x151821, 0x10131A, 0x262C38,
            0x244A78, 0x3A6FA8,
            0xE6EBF5, 0x8C96AA,
            0x62C28E, 0xE0AE5C, 0xD96B78
    ),
    VS(
            "VS",
            96, 0, 0,
            0x1E1E1E, 0x252526, 0x2D2D30, 0x3F3F46,
            0x007ACC, 0x68217A,
            0xE4E4E4, 0x9B9BA0,
            0x56B870, 0xD7BA7D, 0xF14C4C
    ),
    VSCODE(
            "VS Code",
            95, 3, 0,
            0x181818, 0x1F1F1F, 0x262626, 0x2F3136,
            0x0078D4, 0x3794FF,
            0xCCCCCC, 0x8B949E,
            0x4EC9B0, 0xCCA700, 0xF14C4C
    ),
    GOOGLE(
            "Google",
            93, 6, 0,
            0x13161C, 0x1D222C, 0x252B37, 0x364054,
            0x8AB4F8, 0x5B86D6,
            0xE8EAED, 0x9AA0A6,
            0x81C995, 0xFDD663, 0xF28B82
    ),
    WINDOWS_TILE(
            "Win磁贴",
            90, 1, 0,
            0x101216, 0x1A1E27, 0x222834, 0x333C4D,
            0x0078D7, 0x00B7C3,
            0xF0F4FA, 0x98A2B4,
            0x5EC98E, 0xFFB900, 0xE74856
    );

    public final String zh;
    public final int defaultOpacity;
    public final int defaultRadius;
    public final int defaultDensity;
    public final int baseSurfaceRgb;
    public final int elevatedSurfaceRgb;
    public final int inputSurfaceRgb;
    public final int borderRgb;
    public final int defaultPrimaryRgb;
    public final int defaultSecondaryRgb;
    public final int textRgb;
    public final int textDimRgb;
    public final int okRgb;
    public final int warnRgb;
    public final int errRgb;

    UiThemePreset(
            String zh,
            int defaultOpacity,
            int defaultRadius,
            int defaultDensity,
            int baseSurfaceRgb,
            int elevatedSurfaceRgb,
            int inputSurfaceRgb,
            int borderRgb,
            int defaultPrimaryRgb,
            int defaultSecondaryRgb,
            int textRgb,
            int textDimRgb,
            int okRgb,
            int warnRgb,
            int errRgb) {
        this.zh = zh;
        this.defaultOpacity = defaultOpacity;
        this.defaultRadius = defaultRadius;
        this.defaultDensity = defaultDensity;
        this.baseSurfaceRgb = baseSurfaceRgb;
        this.elevatedSurfaceRgb = elevatedSurfaceRgb;
        this.inputSurfaceRgb = inputSurfaceRgb;
        this.borderRgb = borderRgb;
        this.defaultPrimaryRgb = defaultPrimaryRgb;
        this.defaultSecondaryRgb = defaultSecondaryRgb;
        this.textRgb = textRgb;
        this.textDimRgb = textDimRgb;
        this.okRgb = okRgb;
        this.warnRgb = warnRgb;
        this.errRgb = errRgb;
    }

    public static UiThemePreset byName(String name) {
        if (name != null) {
            for (UiThemePreset p : values()) {
                if (p.name().equalsIgnoreCase(name)) {
                    return p;
                }
            }
        }
        return AXIOM;
    }
}
