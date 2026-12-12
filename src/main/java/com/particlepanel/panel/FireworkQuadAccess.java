// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

/**
 * Direct Mixin accessor implemented on {@code net.minecraft.client.particle.SingleQuadParticle}
 * for zero-allocation blackbody color cooling, alpha fade, and size tapering.
 */
public interface FireworkQuadAccess {
    void particlepanel$configureBallisticVisual(
            float rCool, float gCool, float bCool,
            float rFloor, float gFloor, float bFloor,
            float alphaFadePerTick, float sizeStart, float sizeEnd);

    void particlepanel$setVisuals(float r, float g, float b, float alpha, float size);

    void particlepanel$tickVisuals(int age, int lifetime);

    void particlepanel$tickSparkVisual(byte sparkKind, int t, float baseAlpha, float fade, float opacity);
}
