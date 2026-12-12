// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

/**
 * Shared pyrotechnic ballistics and visual profile for each {@link FireworkFamily}.
 * Used identically by {@link FireworkPhysicsEngine}, {@link com.particlepanel.ui.PresetPreviewAtlas},
 * and {@link com.particlepanel.ui.InteractivePresetPreview} so previews accurately depict in-game physics.
 *
 * <p>Pyrotechnic physics &amp; realistic effect design inspired by
 * <a href="https://github.com/TianKong-y/DynFirework">TianKong-y/DynFirework</a> (GNU GPL-3.0),
 * implemented cleanly in native Java.</p>
 */
public final class FireworkPhysicsProfile {
    public enum Behavior {
        STANDARD,
        WILLOW,
        CROSSETTE,
        CRACKLE,
        STROBE,
        SWIRL_BEE,
        MULTI_BREAK,
        PISTIL,
        GROUND_JET,
        WATERFALL,
        PARACHUTE,
        FLAT_PATTERN,
        ROCKET_STREAK
    }

    public final double burstSpeed;
    public final double linearDrag;
    public final double quadDrag;
    public final double gravity;
    public final int starLife;
    public final int starCount;
    public final double trailRate;
    public final int trailLife;
    public final boolean trailWarmGold;
    public final double flashIntensity;
    public final double starSize;
    public final Behavior behavior;

    private FireworkPhysicsProfile(double burstSpeed, double linearDrag, double quadDrag, double gravity,
            int starLife, int starCount, double trailRate, int trailLife, boolean trailWarmGold,
            double flashIntensity, double starSize, Behavior behavior) {
        this.burstSpeed = burstSpeed;
        this.linearDrag = linearDrag;
        this.quadDrag = quadDrag;
        this.gravity = gravity;
        this.starLife = starLife;
        this.starCount = starCount;
        this.trailRate = trailRate;
        this.trailLife = trailLife;
        this.trailWarmGold = trailWarmGold;
        this.flashIntensity = flashIntensity;
        this.starSize = starSize;
        this.behavior = behavior;
    }

    public double terminalVelocity() {
        return this.gravity / Math.max(0.015, 1.0 - this.linearDrag);
    }

    public static FireworkPhysicsProfile of(FireworkFamily family) {
        if (family == null) {
            family = FireworkFamily.PEONY;
        }
        return switch (family) {
            case PEONY -> new FireworkPhysicsProfile(1.56, 0.922, 0.034, 0.016, 56, 170, 0.16, 8, false, 1.25, 2.20, Behavior.STANDARD);
            case CHRYSANTHEMUM -> new FireworkPhysicsProfile(1.68, 0.930, 0.028, 0.020, 68, 165, 0.96, 18, false, 1.35, 2.30, Behavior.STANDARD);
            case WILLOW -> new FireworkPhysicsProfile(1.48, 0.946, 0.024, 0.028, 96, 150, 1.00, 26, true, 1.15, 2.35, Behavior.WILLOW);
            case HORSETAIL -> new FireworkPhysicsProfile(1.38, 0.948, 0.024, 0.032, 92, 135, 1.00, 25, true, 1.10, 2.30, Behavior.WILLOW);
            case CROWN -> new FireworkPhysicsProfile(1.62, 0.936, 0.026, 0.021, 80, 140, 0.92, 22, true, 1.30, 2.25, Behavior.WILLOW);
            case NEBULA -> new FireworkPhysicsProfile(1.74, 0.926, 0.032, 0.016, 66, 190, 0.45, 12, false, 1.35, 2.25, Behavior.STANDARD);
            case BEES -> new FireworkPhysicsProfile(1.32, 0.938, 0.030, 0.018, 68, 110, 0.65, 12, false, 1.05, 1.95, Behavior.SWIRL_BEE);
            case DANDELION -> new FireworkPhysicsProfile(1.36, 0.940, 0.028, 0.014, 82, 145, 0.85, 20, true, 1.10, 2.15, Behavior.STANDARD);
            case STROBE -> new FireworkPhysicsProfile(1.52, 0.928, 0.030, 0.017, 78, 150, 0.25, 10, false, 1.30, 2.30, Behavior.STROBE);
            case CRACKLE -> new FireworkPhysicsProfile(1.48, 0.924, 0.032, 0.018, 58, 145, 0.55, 12, true, 1.30, 2.20, Behavior.CRACKLE);
            case COLOR_CHANGE -> new FireworkPhysicsProfile(1.58, 0.926, 0.030, 0.017, 68, 165, 0.50, 13, false, 1.25, 2.30, Behavior.STANDARD);
            case JELLYFISH -> new FireworkPhysicsProfile(1.24, 0.938, 0.030, 0.018, 84, 150, 0.60, 18, false, 1.05, 2.10, Behavior.WATERFALL);
            case GLITTER -> new FireworkPhysicsProfile(1.54, 0.934, 0.028, 0.017, 82, 165, 0.80, 18, true, 1.30, 2.25, Behavior.STROBE);
            case SWARM -> new FireworkPhysicsProfile(1.28, 0.940, 0.030, 0.018, 76, 130, 0.55, 12, true, 1.05, 2.10, Behavior.SWIRL_BEE);

            case PISTIL -> new FireworkPhysicsProfile(1.62, 0.926, 0.030, 0.017, 62, 165, 0.55, 13, false, 1.35, 2.25, Behavior.PISTIL);
            case RING, TILT_RING -> new FireworkPhysicsProfile(1.54, 0.924, 0.032, 0.016, 60, 135, 0.45, 12, false, 1.25, 2.25, Behavior.STANDARD);
            case DOUBLE_RING -> new FireworkPhysicsProfile(1.60, 0.926, 0.030, 0.016, 64, 175, 0.50, 13, false, 1.30, 2.25, Behavior.PISTIL);
            case TRIPLE_RING -> new FireworkPhysicsProfile(1.64, 0.928, 0.030, 0.016, 66, 200, 0.55, 13, false, 1.35, 2.20, Behavior.PISTIL);
            case SATURN -> new FireworkPhysicsProfile(1.56, 0.926, 0.030, 0.016, 62, 175, 0.50, 12, false, 1.30, 2.20, Behavior.PISTIL);

            case HEART, STAR5, STAR6, CROSS, X_CROSS, SNOWFLAKE, SMILEY, BUTTERFLY, ROSE, LOTUS, CUBE, DIAMOND, TRIANGLE, NOTE, TEXT ->
                    new FireworkPhysicsProfile(1.38, 0.916, 0.036, 0.011, 64, 150, 0.25, 9, false, 1.20, 2.20, Behavior.FLAT_PATTERN);
            case GALAXY, SPIRAL -> new FireworkPhysicsProfile(1.48, 0.924, 0.032, 0.012, 70, 175, 0.65, 14, false, 1.25, 2.15, Behavior.FLAT_PATTERN);

            case PALM -> new FireworkPhysicsProfile(1.68, 0.942, 0.022, 0.026, 76, 18, 1.00, 24, true, 1.40, 2.85, Behavior.WILLOW);
            case WATERFALL -> new FireworkPhysicsProfile(1.05, 0.945, 0.025, 0.026, 86, 140, 0.85, 20, true, 0.90, 2.25, Behavior.WATERFALL);
            case PEACOCK, FAN -> new FireworkPhysicsProfile(1.62, 0.928, 0.028, 0.018, 64, 140, 0.82, 16, false, 1.25, 2.20, Behavior.STANDARD);
            case PINWHEEL, TORNADO -> new FireworkPhysicsProfile(1.48, 0.928, 0.030, 0.015, 70, 145, 0.72, 14, false, 1.20, 2.15, Behavior.SWIRL_BEE);
            case WAVE -> new FireworkPhysicsProfile(1.44, 0.922, 0.032, 0.013, 62, 145, 0.45, 11, false, 1.15, 2.15, Behavior.FLAT_PATTERN);
            case CROSSETTE -> new FireworkPhysicsProfile(1.46, 0.932, 0.028, 0.016, 62, 46, 0.85, 16, false, 1.35, 2.55, Behavior.CROSSETTE);
            case FISH, SERPENT -> new FireworkPhysicsProfile(1.30, 0.938, 0.030, 0.016, 72, 105, 0.78, 14, true, 1.10, 2.05, Behavior.SWIRL_BEE);
            case GHOST -> new FireworkPhysicsProfile(1.34, 0.926, 0.032, 0.012, 68, 130, 0.35, 10, false, 1.10, 2.15, Behavior.STROBE);
            case PARACHUTE -> new FireworkPhysicsProfile(1.18, 0.944, 0.026, 0.022, 92, 120, 0.75, 18, true, 1.00, 2.15, Behavior.PARACHUTE);

            case BALL_IN_BALL -> new FireworkPhysicsProfile(1.66, 0.928, 0.030, 0.018, 66, 185, 0.72, 15, false, 1.40, 2.25, Behavior.PISTIL);
            case DOUBLE_BURST -> new FireworkPhysicsProfile(1.62, 0.928, 0.030, 0.018, 64, 150, 0.72, 15, false, 1.40, 2.25, Behavior.MULTI_BREAK);
            case TRIPLE_BURST, MULTI_BREAK -> new FireworkPhysicsProfile(1.66, 0.930, 0.028, 0.018, 66, 140, 0.78, 16, false, 1.45, 2.25, Behavior.MULTI_BREAK);

            case VOLCANO -> new FireworkPhysicsProfile(1.42, 0.946, 0.026, 0.028, 72, 150, 0.90, 16, true, 1.05, 2.30, Behavior.GROUND_JET);
            case FOUNTAIN -> new FireworkPhysicsProfile(1.26, 0.946, 0.026, 0.025, 70, 145, 0.85, 15, true, 0.95, 2.20, Behavior.GROUND_JET);
            case MINE -> new FireworkPhysicsProfile(1.56, 0.942, 0.028, 0.026, 56, 130, 0.85, 14, true, 1.30, 2.30, Behavior.GROUND_JET);

            case COMET, METEOR, ROCKET -> new FireworkPhysicsProfile(1.75, 0.948, 0.022, 0.018, 54, 42, 1.00, 22, true, 1.25, 2.55, Behavior.ROCKET_STREAK);
        };
    }
}
