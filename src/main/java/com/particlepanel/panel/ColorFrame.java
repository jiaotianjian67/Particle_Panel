// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

/** One colour keyframe of a shot, {@code at} in 0..1 over the particle lifetime. */
public class ColorFrame {
    public float at;
    public int rgb;

    public ColorFrame() {
    }

    public ColorFrame(float at, int rgb) {
        this.at = Math.max(0f, Math.min(1f, at));
        this.rgb = rgb & 0xFFFFFF;
    }

    public ColorFrame copy() {
        return new ColorFrame(this.at, this.rgb);
    }
}
