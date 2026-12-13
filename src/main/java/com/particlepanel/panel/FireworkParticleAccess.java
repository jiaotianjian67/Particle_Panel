// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

/**
 * Direct Mixin accessor implemented on {@code net.minecraft.client.particle.Particle} so
 * ParticlePanel can drive 20-TPS ballistics and persistent heads without expression parsing,
 * reflection, block-collision checks, or hash map lookups.
 */
public interface FireworkParticleAccess {
    void particlepanel$setFullbright(boolean fullbright);

    boolean particlepanel$isFullbright();

    void particlepanel$enableAirCollisionFastPath();

    void particlepanel$configureBallisticMotion(float drag, float gravity, float windX, float windZ);

    void particlepanel$configureHeadMotion();

    void particlepanel$updateHeadPos(double nx, double ny, double nz);

    void particlepanel$configureSparkMotion(SparkMotion.Kind kind, double vx, double vy, double vz,
            double dx0, double dy0, double dz0, double gravity, float baseAlpha, int life, float opacity);

    boolean particlepanel$isNativeTick();
    void particlepanel$freezePosition();

    void particlepanel$nativeTick();
}
