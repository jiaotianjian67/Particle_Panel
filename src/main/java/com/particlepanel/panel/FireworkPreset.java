// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * One concrete firework preset: a shell family plus a colour theme.
 *
 * <p>Every layer is built from real star positions plus a vector-physics expression
 * ({@link FireworkExpr}): radial initial velocity, exponential air drag, gravity, colour decay,
 * twinkle and fade. Shells are deliberately large (5-6 block radius) and layered with a bright
 * flash, a lingering sparkle layer and sometimes falling embers for a more spectacular look.</p>
 */
public final class FireworkPreset {
    private static final double SHELL_SPEED = 4.2;
    private static final double SHELL_DRAG = 0.922;
    private static final double SHELL_GRAVITY = 0.016;
    private static final double COLOR_DECAY = 0.9985;

    public final FireworkFamily family;
    public final String id;
    public String zh;
    public String en;
    public final String category;
    public final ColorMode colorMode;
    public final int color1;
    public final int color2;
    public final String defaultText;
    public final double sizeScale;
    public final double densityScale;
    /** Festival id when this preset belongs to a holiday collection. */
    public String festival;
    private EffectParams fx = new EffectParams();
    private long noiseSeed;

    public FireworkPreset(FireworkFamily family, String idSuffix, String zhSuffix, String enSuffix,
                          int color1, int color2, ColorMode colorMode, double sizeScale, double densityScale) {
        this(family, idSuffix, zhSuffix, enSuffix, color1, color2, colorMode, "", sizeScale, densityScale);
    }

    public FireworkPreset(FireworkFamily family, String idSuffix, String zhSuffix, String enSuffix,
                          int color1, int color2, ColorMode colorMode, String defaultText,
                          double sizeScale, double densityScale) {
        this.family = family;
        this.id = family.name().toLowerCase() + "_" + idSuffix;
        this.zh = family.zh + "·" + zhSuffix;
        this.en = family.en + " " + enSuffix;
        this.category = family.category;
        this.colorMode = colorMode;
        this.color1 = color1;
        this.color2 = color2;
        this.defaultText = defaultText == null ? "" : defaultText;
        this.sizeScale = sizeScale;
        this.densityScale = densityScale;
    }

    public Scene buildScene(double scale, double yawDeg) {
        return buildScene(scale, yawDeg, null, null, 1.0, null);
    }

    public Scene buildScene(double scale, double yawDeg, String text, List<ColorFrame> colorFrames, double lifeScale) {
        return buildScene(scale, yawDeg, text, colorFrames, lifeScale, null);
    }

    /**
     * Builds the particle layers for one shot.
     *
     * @param scale       extra size multiplier from the shot
     * @param yawDeg      viewer yaw so flat shells stay face-on
     * @param text        text override (text shells only)
     * @param colorFrames optional custom colour keyframes (0..1 over lifetime)
     * @param lifeScale   lifetime multiplier from the shot duration
     */
    public Scene buildScene(double scale, double yawDeg, String text, List<ColorFrame> colorFrames, double lifeScale,
                            EffectParams effects) {
        this.fx = effects == null ? new EffectParams() : effects;
        Random random = new Random();
        this.noiseSeed = random.nextLong() & 0xFFFFFFFFFFL;
        Scene scene = new Scene();
        scene.name = this.zh;
        double s = Math.max(0.2, scale) * this.sizeScale;
        double d = this.densityScale;
        double lf = Math.max(0.4, Math.min(2.5, lifeScale));
        ParticleCatalog dust = ParticleCatalog.DUST;
        ParticleCatalog rod = ParticleCatalog.END_ROD;
        int c1 = this.color1;
        int c2 = this.color2;
        int white = 0xFFFFFF;
        double speed = SHELL_SPEED;
        double drag = SHELL_DRAG;
        double gravity = SHELL_GRAVITY;
        double decay = COLOR_DECAY;
        List<ColorFrame> frames = colorFrames;

        switch (this.family) {
            case PEONY -> {
                double r = 3.41 * s;
                int life = li(110, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (1512 * d), random);
                burst(scene, pts, r, 0.085, 0.10, life, 0, yawDeg, frames, speed, drag, gravity, decay, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
                sparkle(scene, pts, r, 0.085, life, yawDeg, ParticleCatalog.CRIT);
            }
            case CHRYSANTHEMUM -> {
                double r = 3.65 * s;
                int life = li(140, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (1242 * d), random);
                burst(scene, pts, r, 0.095, 0.10, life, 0, yawDeg, frames, speed, drag, 0.0012, decay, 0, 0, dust, 2.2);
                burst(scene, FireworkShapes.sphere((int) (476 * d), random), r * 0.36, 0.16, 0.08,
                        li(85, lf), 0, yawDeg, solidStyle(white), 2.4, 0.70, 0.0006, 1.0, 0, 0, rod, 1.4);
                embers(scene, pts, r, 0.095, li(200, lf), yawDeg, frames);
                flash(scene, yawDeg);
            }
            case WILLOW -> {
                double r = 3.58 * s;
                int life = li(210, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (1401 * d), random);
                burst(scene, pts, r, 0.115, 0.14, life, 0, yawDeg, frames, 1.9, 0.80, 0.0032, 0.9965, 0, 0,
                        dust, 2.25);
                sparkle(scene, pts, r, 0.115, life, yawDeg, ParticleCatalog.CRIT);
                flash(scene, yawDeg);
            }
            case CROWN -> {
                double r = 3.76 * s;
                int life = li(155, lf);
                List<double[]> pts = FireworkShapes.ring((int) (1082 * d), 0, 1.0);
                burst(scene, pts, r, 0.04, 0.05, life, 0, yawDeg, frames, 2.8, 0.74, 0.0006, decay, 0.55, 0.42,
                        rod, 1.5);
                flash(scene, yawDeg);
            }
            case NEBULA -> {
                double r = 3.88 * s;
                int life = li(145, lf);
                List<double[]> pts = FireworkShapes.sphereShell((int) (1592 * d), random, 0.30);
                burst(scene, pts, r, 0.09, 0.10, life, 0, yawDeg, frames, 2.9, 0.73, 0.0008, decay, 0, 0, dust, 2.15);
                sparkle(scene, pts, r, 0.09, life, yawDeg, rod);
                flash(scene, yawDeg);
            }
            case BEES -> {
                double r = 2.80 * s;
                int life = li(100, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (986 * d), random);
                burst(scene, pts, r, 0.12, 0.12, life, 0, yawDeg, frames, 2.6, 0.78, 0.0015, 0.997, 0.9, 0.4,
                        ParticleCatalog.ELECTRIC_SPARK, 1.35);
                flash(scene, yawDeg);
            }
            case DANDELION -> {
                double r = 3.46 * s;
                int life = li(195, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (1051 * d), random);
                burst(scene, pts, r, 0.11, 0.12, life, 0, yawDeg, frames, 1.6, 0.86, 0.0009, 0.9975, 0, 0, dust, 2.1);
                sparkle(scene, pts, r, 0.11, life, yawDeg, rod);
                flash(scene, yawDeg);
            }
            case STROBE -> {
                double r = 3.46 * s;
                int life = li(150, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (1147 * d), random);
                burst(scene, pts, r, 0.09, 0.10, life, 0, yawDeg, frames, 2.9, 0.74, 0.0008, 0.998, 0.85, 0.08,
                        rod, 1.4);
                flash(scene, yawDeg);
            }
            case CRACKLE -> {
                double r = 3.22 * s;
                int life = li(95, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (1242 * d), random);
                burst(scene, pts, r, 0.10, 0.11, life, 0, yawDeg, frames, 3.0, 0.70, 0.0012, 0.998, 1.7, 0.20,
                        ParticleCatalog.CRIT, 1.35);
                flash(scene, yawDeg);
            }
            case COLOR_CHANGE -> {
                double r = 3.46 * s;
                int life = li(150, lf);
                List<ColorFrame> change = frames != null && frames.size() > 1 ? frames : twoFrames(c1, c2);
                burst(scene, FireworkShapes.sphere((int) (1242 * d), random), r, 0.09, 0.10, life, 0, yawDeg,
                        change, speed, drag, gravity, 0.997, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
            }
            case JELLYFISH -> {
                double r = 3.16 * s;
                int life = li(145, lf);
                burst(scene, FireworkShapes.jellyfishCap((int) (891 * d), random), r, 0.10, 0.12, life, 0, yawDeg,
                        frames, 1.5, 0.83, 0.0007, 0.997, 0, 0, dust, 2.1);
                burst(scene, FireworkShapes.jellyTendrils((int) (668 * d), 8, random), r, 0.20, 0.16, life, 0, yawDeg,
                        solidStyle(c2), 0.9, 0.92, 0.0012, 0.998, 0, 0, dust, 1.0);
                flash(scene, yawDeg);
            }
            case PISTIL -> {
                double r = 3.58 * s;
                int life = li(125, lf);
                burst(scene, FireworkShapes.ring((int) (986 * d), 0, 1.0), r, 0.04, 0.05, life, 0, yawDeg, frames,
                        2.8, 0.74, 0.0008, 0.997, 0, 0, dust, 2.1);
                burst(scene, FireworkShapes.sphere((int) (381 * d), random), r * 0.28, 0.18, 0.10,
                        li(95, lf), 0, yawDeg, solidStyle(c2), 2.2, 0.78, 0.0006, 0.998, 0, 0, rod, 1.4);
                flash(scene, yawDeg);
            }
            case RING -> {
                double r = 3.58 * s;
                int life = li(125, lf);
                burst(scene, FireworkShapes.ring((int) (986 * d), 0, 1.0), r, 0.04, 0.05, life, 0, yawDeg, frames,
                        2.8, 0.74, 0.0008, 0.997, 0, 0, dust, 2.1);
                flash(scene, yawDeg);
            }
            case DOUBLE_RING -> {
                double r = 3.71 * s;
                int life = li(130, lf);
                burst(scene, FireworkShapes.ring((int) (732 * d), 18, 1.0), r, 0.04, 0.05, life, 0, yawDeg, frames,
                        2.8, 0.74, 0.0008, 0.997, 0, 0, dust, 2.1);
                burst(scene, FireworkShapes.ring((int) (541 * d), -22, 0.62), r, 0.05, 0.06, li(118, lf), 0, yawDeg,
                        solidStyle(c2), 2.6, 0.76, 0.0007, 0.998, 0, 0, rod, 1.4);
                flash(scene, yawDeg);
            }
            case TRIPLE_RING -> {
                double r = 3.76 * s;
                burst(scene, FireworkShapes.ring((int) (604 * d), 18, 1.0), r, 0.04, 0.05, li(130, lf), 0, yawDeg,
                        frames, 2.8, 0.74, 0.0008, 0.997, 0, 0, dust, 1.05);
                burst(scene, FireworkShapes.ring((int) (460 * d), -20, 0.72), r, 0.05, 0.06, li(120, lf), 0, yawDeg,
                        solidStyle(c2), 2.6, 0.76, 0.0007, 0.998, 0, 0, dust, 1.0);
                burst(scene, FireworkShapes.ring((int) (332 * d), 0, 0.45), r, 0.06, 0.07, li(112, lf), 0, yawDeg,
                        solidStyle(white), 2.5, 0.78, 0.0006, 0.998, 0, 0, rod, 1.35);
                flash(scene, yawDeg);
            }
            case SATURN -> {
                double r = 2.98 * s;
                int life = li(125, lf);
                burst(scene, FireworkShapes.sphere((int) (924 * d), random), r, 0.09, 0.10, life, 0, yawDeg,
                        frames, speed, drag, gravity, 0.997, 0, 0, dust, 2.1);
                burst(scene, FireworkShapes.ring((int) (732 * d), 55, 1.35), r, 0.04, 0.05, li(120, lf), 0, yawDeg,
                        solidStyle(c2), 3.0, 0.74, 0.0006, 0.998, 0, 0, rod, 1.4);
                flash(scene, yawDeg);
            }
            case HEART -> {
                double r = 3.41 * s;
                int life = li(140, lf);
                burst(scene, FireworkShapes.heart((int) (1242 * d)), r, 0.05, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.75, 0.0006, 0.997, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
                sparkle(scene, FireworkShapes.heart((int) (318 * d)), r, 0.05, life, yawDeg, ParticleCatalog.CRIT);
            }
            case STAR5 -> {
                double r = 3.41 * s;
                int life = li(140, lf);
                burst(scene, FireworkShapes.star((int) (1242 * d), 5, 0.45), r, 0.05, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.75, 0.0006, 0.997, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
            }
            case STAR6 -> {
                double r = 3.41 * s;
                int life = li(140, lf);
                burst(scene, FireworkShapes.star((int) (1242 * d), 6, 0.50), r, 0.05, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.75, 0.0006, 0.997, 0, 0, rod, 1.5);
                flash(scene, yawDeg);
            }
            case CROSS -> {
                double r = 3.58 * s;
                int life = li(135, lf);
                burst(scene, FireworkShapes.cross((int) (1020 * d)), r, 0.05, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.75, 0.0007, 0.997, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
            }
            case X_CROSS -> {
                double r = 3.58 * s;
                int life = li(135, lf);
                burst(scene, FireworkShapes.xCross((int) (1020 * d)), r, 0.05, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.75, 0.0007, 0.997, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
            }
            case SNOWFLAKE -> {
                double r = 3.65 * s;
                int life = li(145, lf);
                burst(scene, FireworkShapes.snowflake((int) (1592 * d)), r, 0.04, 0.04, life, 0, yawDeg, frames,
                        2.6, 0.76, 0.0005, 0.9975, 0, 0, rod, 1.4);
                flash(scene, yawDeg);
                sparkle(scene, FireworkShapes.snowflake((int) (414 * d)), r, 0.04, life, yawDeg, rod);
            }
            case SMILEY -> {
                double r = 3.46 * s;
                int life = li(145, lf);
                burst(scene, FireworkShapes.smiley((int) (1369 * d)), r, 0.04, 0.04, life, 0, yawDeg, frames,
                        2.7, 0.75, 0.0006, 0.997, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
            }
            case BUTTERFLY -> {
                double r = 3.46 * s;
                int life = li(145, lf);
                burst(scene, FireworkShapes.butterfly((int) (1305 * d)), r, 0.04, 0.04, life, 0, yawDeg, frames,
                        2.7, 0.75, 0.0006, 0.997, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
            }
            case ROSE -> {
                double r = 3.34 * s;
                int life = li(140, lf);
                burst(scene, FireworkShapes.rose((int) (1305 * d)), r, 0.04, 0.04, life, 0, yawDeg, frames,
                        2.6, 0.76, 0.0006, 0.997, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
            }
            case LOTUS -> {
                double r = 3.53 * s;
                int life = li(140, lf);
                burst(scene, FireworkShapes.lotus((int) (1369 * d)), r, 0.04, 0.04, life, 0, yawDeg, frames,
                        2.5, 0.77, 0.0005, 0.997, 0, 0, dust, 2.1);
                flash(scene, yawDeg);
            }
            case CUBE -> {
                double r = 3.46 * s;
                int life = li(140, lf);
                burst(scene, FireworkShapes.cubeEdges((int) (1147 * d)), r, 0.04, 0.04, life, 0, yawDeg, frames,
                        2.7, 0.75, 0.0006, 0.997, 0, 0, rod, 1.4);
                flash(scene, yawDeg);
            }
            case GALAXY -> {
                double r = 4.01 * s;
                int life = li(155, lf);
                List<double[]> pts = FireworkShapes.galaxy((int) (1672 * d), 3, random);
                burstd(scene, pts, r, 0.10, 0.10, life, yawDeg, frames, 2.5, 0.77, 0.0004, 0.9975, 0.020,
                        ParticleCatalog.END_ROD, 1.0);
                flash(scene, yawDeg);
            }
            case SPIRAL -> {
                double r = 3.53 * s;
                int life = li(140, lf);
                burst(scene, FireworkShapes.spiral2D((int) (1209 * d), 2.5), r, 0.04, 0.04, life, 0, yawDeg, frames,
                        2.6, 0.76, 0.0006, 0.997, 0, 0, dust, 2.1);
                flash(scene, yawDeg);
            }
            case PALM -> {
                double r = 3.88 * s;
                int life = li(200, lf);
                List<double[]> pts = FireworkShapes.palmArms((int) (764 * d), 7);
                burst(scene, pts, r, 0.13, 0.14, life, 0, yawDeg, frames, 2.0, 0.82, 0.0030, 0.996, 0, 0,
                        dust, 2.25);
                embers(scene, pts, r, 0.13, li(230, lf), yawDeg, frames);
                flash(scene, yawDeg);
            }
            case WATERFALL -> {
                double r = 2.80 * s;
                int life = li(125, lf);
                Layer layer = makeLayer(FireworkShapes.waterfall((int) (1034 * d), random), r, 0.30, 0.08,
                        life, 0, frames, ColorMode.GRADIENT, dust, 2.15, yawDeg,
                        FireworkExpr.falling(0.55, 0.10, 0.0006, 1.0 / life, 0.998));
                layer.drawTicks = 55;
                scene.layers.add(layer);
                flash(scene, yawDeg);
            }
            case PEACOCK -> {
                double r = 3.88 * s;
                int life = li(145, lf);
                burst(scene, FireworkShapes.peacock((int) (1305 * d)), r, 0.05, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.75, 0.0009, 0.997, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
            }
            case FAN -> {
                double r = 3.88 * s;
                int life = li(140, lf);
                burst(scene, FireworkShapes.fan((int) (1209 * d), 130, 9), r, 0.05, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.75, 0.0008, 0.997, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
            }
            case PINWHEEL -> {
                double r = 3.58 * s;
                int life = li(145, lf);
                List<double[]> pts = FireworkShapes.pinwheel((int) (1178 * d));
                burstd(scene, pts, r, 0.05, 0.05, life, yawDeg, frames, 2.6, 0.76, 0.0008, 0.997, 0.028,
                        dust, 2.1);
                flash(scene, yawDeg);
            }
            case WAVE -> {
                double r = 3.76 * s;
                int life = li(140, lf);
                burst(scene, FireworkShapes.wave((int) (1369 * d)), r, 0.03, 0.03, life, 0, yawDeg, frames,
                        2.6, 0.76, 0.0006, 0.997, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
            }
            case TORNADO -> {
                double r = 3.46 * s;
                int life = li(155, lf);
                List<double[]> pts = FireworkShapes.tornado((int) (1274 * d));
                burstd(scene, pts, r, 0.08, 0.08, life, yawDeg, frames, 2.2, 0.79, 0.0006, 0.997, 0.030,
                        dust, 2.1);
                flash(scene, yawDeg);
            }
            case BALL_IN_BALL -> {
                double r = 3.76 * s;
                int life = li(145, lf);
                burst(scene, FireworkShapes.sphere((int) (1209 * d), random), r, 0.09, 0.10, life, 0, yawDeg,
                        frames, speed, drag, gravity, 0.997, 0, 0, dust, 2.15);
                burst(scene, FireworkShapes.sphere((int) (637 * d), random), r * 0.42, 0.16, 0.12, li(115, lf), 0, yawDeg,
                        solidStyle(c2), 2.6, 0.74, 0.0006, 0.998, 0, 0, rod, 1.4);
                flash(scene, yawDeg);
            }
            case DOUBLE_BURST -> {
                double r = 3.58 * s;
                burst(scene, FireworkShapes.sphere((int) (1020 * d), random), r, 0.09, 0.10, li(125, lf), 0, yawDeg,
                        frames, speed, drag, gravity, 0.997, 0, 0, dust, 2.15);
                burst(scene, FireworkShapes.sphere((int) (732 * d), random), r * 0.70, 0.11, 0.11, li(105, lf), 14, yawDeg,
                        solidStyle(c2), 2.7, 0.72, 0.0010, 0.998, 0, 0, dust, 1.05);
                flash(scene, yawDeg);
            }
            case TRIPLE_BURST -> {
                double r = 3.88 * s;
                burst(scene, FireworkShapes.sphere((int) (795 * d), random), r, 0.09, 0.10, li(130, lf), 0, yawDeg,
                        frames, 2.9, 0.74, 0.0010, 0.997, 0, 0, dust, 2.15);
                burst(scene, FireworkShapes.sphere((int) (572 * d), random), r * 0.75, 0.11, 0.11, li(115, lf), 12, yawDeg,
                        solidStyle(c2), 2.7, 0.74, 0.0009, 0.998, 0, 0, dust, 1.05);
                burst(scene, FireworkShapes.sphere((int) (397 * d), random), r * 0.48, 0.13, 0.13, li(105, lf), 24, yawDeg,
                        solidStyle(white), 2.5, 0.74, 0.0008, 0.998, 0, 0, rod, 1.4);
                flash(scene, yawDeg);
            }
            case VOLCANO -> {
                double r = 3.04 * s;
                int life = li(125, lf);
                Layer layer = makeLayer(FireworkShapes.volcano((int) (1082 * d), random), r, 0.18, 0.10,
                        life, 0, frames, ColorMode.GRADIENT, dust, 2.2, yawDeg,
                        FireworkExpr.upward(1.5, 0.55, 0.80, 0.0016, 1.0 / life, 0.997));
                layer.drawTicks = 60;
                scene.layers.add(layer);
                burst(scene, FireworkShapes.sphere((int) (285 * d), random), r * 0.25, 0.28, 0.20, li(75, lf), 0, yawDeg,
                        solidStyle(c2), 1.8, 0.78, 0.0010, 0.998, 0, 0, ParticleCatalog.FLAME, 1.0);
            }
            case FOUNTAIN -> {
                double r = 2.67 * s;
                int life = li(120, lf);
                Layer layer = makeLayer(FireworkShapes.fountain((int) (1082 * d), random), r, 0.18, 0.10,
                        life, 0, frames, ColorMode.GRADIENT, dust, 2.2, yawDeg,
                        FireworkExpr.upward(1.3, 0.60, 0.80, 0.0014, 1.0 / life, 0.997));
                layer.drawTicks = 75;
                scene.layers.add(layer);
            }
            case COMET -> {
                double r = 3.04 * s;
                int life = li(110, lf);
                Layer layer = makeLayer(FireworkShapes.line((int) (891 * d), 1.6, 0.6, 0.4, 0.45),
                        r, 0.30, 0.12, life, 0, frames, ColorMode.GRADIENT, ParticleCatalog.FIREWORK, 1.3, yawDeg,
                        FireworkExpr.directional(0.10, 0.03, 0.02, 0.94, 0.0006, 1.0 / life, 0.997, 1.0, 0.5));
                scene.layers.add(layer);
                flash(scene, yawDeg);
            }
            case METEOR -> {
                double r = 3.04 * s;
                int life = li(115, lf);
                Layer layer = makeLayer(FireworkShapes.line((int) (891 * d), -2.2, -0.8, -0.5, 0.45),
                        r, 0.30, 0.12, life, 0, frames, ColorMode.GRADIENT, ParticleCatalog.FIREWORK, 1.3, yawDeg,
                        FireworkExpr.directional(-0.16, -0.04, -0.02, 0.94, 0.0006, 1.0 / life, 0.997, 0, 0));
                scene.layers.add(layer);
                flash(scene, yawDeg);
            }
            case ROCKET -> {
                double r = 2.19 * s;
                int life = li(100, lf);
                Layer layer = makeLayer(FireworkShapes.line((int) (732 * d), 0.15, 2.6, 0.15, 0.22),
                        r, 0.40, 0.14, life, 0, frames, ColorMode.GRADIENT, ParticleCatalog.FIREWORK, 1.3, yawDeg,
                        FireworkExpr.directional(0.02, 0.11, 0.02, 0.93, 0.0004, 1.0 / life, 0.997, 0, 0));
                scene.layers.add(layer);
                flash(scene, yawDeg);
            }
            case CROSSETTE -> {
                double r = 3.15 * s;
                int life = li(120, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (624 * d), random);
                burst(scene, pts, r, 0.15, 0.12, life, 0, yawDeg, frames, 2.6, 0.78, 0.0006, decay, 0, 0, dust, 2.2);
                for (int i = 0; i < 4; i++) {
                    double ang = Math.PI / 2.0 * i;
                    int before = scene.layers.size();
                    burst(scene, FireworkShapes.sphere((int) (144 * d), random), r * 0.34, 0.34, 0.14,
                            li(55, lf), 4, yawDeg, solidStyle(0xFFFFFF), 1.7, 0.72, 0.0008, 0.998, 0, 0, rod, 1.2);
                    if (scene.layers.size() > before) {
                        Layer mini = scene.layers.get(before);
                        mini.offX = Math.cos(ang) * r * 0.45;
                        mini.offY = Math.sin(ang) * r * 0.45;
                    }
                }
                sparkle(scene, pts, r, 0.09, life, yawDeg, ParticleCatalog.CRIT);
                flash(scene, yawDeg);
            }
            case FISH -> {
                double r = 3.24 * s;
                int life = li(150, lf);
                List<double[]> pts = FireworkShapes.fishSwarm((int) (672 * d), random);
                burst(scene, pts, r, 0.22, 0.16, life, 0, yawDeg, frames, 1.55, 0.86, 0.0012, 0.996, 0.3, 0.2,
                        ParticleCatalog.END_ROD, 1.2);
                sparkle(scene, pts, r, 0.12, life, yawDeg, ParticleCatalog.CRIT);
                flash(scene, yawDeg);
            }
            case HORSETAIL -> {
                double r = 2.70 * s;
                int life = li(185, lf);
                List<double[]> pts = FireworkShapes.horsetail((int) (816 * d));
                burst(scene, pts, r, 0.12, 0.10, life, 0, yawDeg, frames, 2.1, 0.84, 0.0038, 0.996, 0, 0, dust, 2.2);
                embers(scene, pts, r, 0.12, li(240, lf), yawDeg, frames);
                flash(scene, yawDeg);
            }
            case DIAMOND -> {
                double r = 3.24 * s;
                int life = li(135, lf);
                burst(scene, FireworkShapes.diamond((int) (816 * d)), r, 0.12, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.76, 0.0006, 0.997, 0, 0, dust, 2.2);
                flash(scene, yawDeg);
            }
            case TRIANGLE -> {
                double r = 3.24 * s;
                int life = li(135, lf);
                burst(scene, FireworkShapes.triangle((int) (816 * d)), r, 0.12, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.76, 0.0006, 0.997, 0, 0, dust, 2.2);
                flash(scene, yawDeg);
            }
            case NOTE -> {
                double r = 3.24 * s;
                int life = li(140, lf);
                burst(scene, FireworkShapes.note((int) (1080 * d)), r, 0.17, 0.05, life, 0, yawDeg, frames,
                        2.6, 0.77, 0.0005, 0.997, 0, 0, dust, 2.2);
                flash(scene, yawDeg);
            }
            case GHOST -> {
                double r = 3.15 * s;
                int life = li(150, lf);
                List<double[]> pts = FireworkShapes.ghost((int) (984 * d), random);
                burst(scene, pts, r, 0.15, 0.10, life, 0, yawDeg, frames, 2.2, 0.80, 0.0005, 0.996, 0.7, 0.15,
                        dust, 2.2);
                sparkle(scene, pts, r, 0.10, life, yawDeg, ParticleCatalog.END_ROD);
                flash(scene, yawDeg);
            }
            case PARACHUTE -> {
                double r = 3.24 * s;
                int life = li(200, lf);
                List<double[]> pts = FireworkShapes.parachute((int) (912 * d));
                burst(scene, pts, r, 0.17, 0.08, life, 0, yawDeg, frames, 1.5, 0.90, 0.0022, 0.997, 0, 0, dust, 2.2);
                embers(scene, pts, r, 0.10, li(230, lf), yawDeg, frames);
                flash(scene, yawDeg);
            }
            case SERPENT -> {
                double r = 3.24 * s;
                int life = li(155, lf);
                List<double[]> pts = FireworkShapes.serpent((int) (984 * d));
                burst(scene, pts, r, 0.19, 0.12, life, 0, yawDeg, frames, 1.45, 0.92, 0.0012, 0.996, 0.9, 0.3,
                        ParticleCatalog.CRIT, 1.1);
                flash(scene, yawDeg);
            }
            case MINE -> {
                double r = 2.16 * s;
                int life = li(80, lf);
                Layer layer = makeLayer(FireworkShapes.mine((int) (840 * d), random), r, 0.20, 0.12,
                        life, 0, frames, ColorMode.GRADIENT, dust, 2.1, yawDeg,
                        FireworkExpr.upward(1.25, 0.60, 0.82, 0.0014, 1.0 / life, 0.997));
                layer.drawTicks = 18;
                scene.layers.add(layer);
            }
            case MULTI_BREAK -> {
                double r = 2.70 * s;
                burst(scene, FireworkShapes.sphere((int) (624 * d), random), r, 0.09, 0.10, li(120, lf), 0, yawDeg,
                        frames, 2.8, 0.75, 0.0008, 0.997, 0, 0, dust, 2.2);
                int before = scene.layers.size();
                burst(scene, FireworkShapes.sphere((int) (432 * d), random), r * 0.62, 0.12, 0.12, li(100, lf), 10, yawDeg,
                        solidStyle(c2), 2.4, 0.78, 0.0008, 0.998, 0, 0, rod, 1.2);
                if (scene.layers.size() > before) {
                    scene.layers.get(before).offY = r * 0.25;
                }
                before = scene.layers.size();
                burst(scene, FireworkShapes.sphere((int) (300 * d), random), r * 0.38, 0.15, 0.15, li(85, lf), 20, yawDeg,
                        solidStyle(0xFFFFFF), 2.2, 0.80, 0.0008, 0.998, 0, 0, rod, 1.1);
                if (scene.layers.size() > before) {
                    scene.layers.get(before).offY = -r * 0.2;
                }
                flash(scene, yawDeg);
            }
            case GLITTER -> {
                double r = 2.79 * s;
                int life = li(170, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (1080 * d), random);
                burst(scene, pts, r, 0.09, 0.09, life, 0, yawDeg, frames, 2.8, 0.74, 0.0007, 0.9975, 0.7, 0.15,
                        dust, 2.2);
                sparkle(scene, pts, r, 0.09, life, yawDeg, ParticleCatalog.CRIT);
                flash(scene, yawDeg);
            }
            case TILT_RING -> {
                double r = 3.24 * s;
                int life = li(135, lf);
                burst(scene, FireworkShapes.ring((int) (864 * d), 34, 1.0), r, 0.10, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.76, 0.0007, 0.997, 0, 0, dust, 2.2);
                flash(scene, yawDeg);
            }
            case SWARM -> {
                double r = 2.43 * s;
                int life = li(145, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (936 * d), random);
                burst(scene, pts, r, 0.12, 0.14, life, 0, yawDeg, frames, 2.3, 0.81, 0.0010, 0.996, 1.4, 0.35,
                        dust, 2.2);
                sparkle(scene, pts, r, 0.12, life, yawDeg, ParticleCatalog.CRIT);
                flash(scene, yawDeg);
            }
            case TEXT -> {
                String content = text != null && !text.isBlank() ? text : this.defaultText;
                List<double[]> pts = FireworkText.points(content);
                double r = 3.28 * s;
                int life = li(165, lf);
                scene.layers.add(buildTextLayer(pts, r, 0.10, 0.02, life, yawDeg, frames));
                flash(scene, yawDeg);
                sparkle(scene, pts, r, 0.10, life, yawDeg, ParticleCatalog.CRIT);
            }
            default -> {
                double r = 3.41 * s;
                int life = li(125, lf);
                burst(scene, FireworkShapes.sphere((int) (1209 * d), random), r, 0.09, 0.10, life, 0, yawDeg,
                        frames, speed, drag, gravity, 0.997, 0, 0, dust, 2.15);
                flash(scene, yawDeg);
            }
        }

        if (!scene.layers.isEmpty() && hasRealismLayers(this.family)) {
            Layer main = scene.layers.get(0);
            if (this.fx.smoke > 0 && FireworkQuality.burstSmokeEnabled()) smoke(scene, main.scale, yawDeg);
            if (main.customSeeds != null && !main.customSeeds.isEmpty()) {
                debris(scene, main.customSeeds, main.scale, main.life, yawDeg);
                trail(scene, main);
            }
        }
        return scene;
    }

    private static boolean hasRealismLayers(FireworkFamily family) {
        return switch (family) {
            case FOUNTAIN, VOLCANO, WATERFALL, COMET, METEOR, ROCKET -> false;
            default -> true;
        };
    }

    /** A slower, darker copy of the main stars that lingers behind them. */
    private void trail(Scene scene, Layer main) {
        if (this.fx.trail <= 0.05 || main.customSeeds == null || main.customSeeds.isEmpty()) {
            return;
        }
        List<Seed> sample = new ArrayList<>();
        int target = (int) Math.min(400, 220 * this.fx.trail);
        int step = Math.max(4, main.customSeeds.size() / Math.max(1, target));
        for (int i = 0; i < main.customSeeds.size(); i += step) {
            sample.add(main.customSeeds.get(i));
        }
        int life = (int) Math.max(40, main.life * 1.18);
        Layer layer = new Layer(PresetKind.SPHERE);
        layer.colorMode = ColorMode.SOLID;
        layer.color1 = 0xFFE0A0;
        layer.color2 = 0xFFE0A0;
        layer.count = sample.size();
        layer.scale = main.scale;
        layer.life = life;
        layer.particleType = ParticleCatalog.CRIT.ordinal();
        layer.size = 0.6;
        layer.customExpr = FireworkExpr.shell(1.7, 0.86, 0.0016 * this.fx.gravity, 1.0 / life, 0.994, 0.4, 0.2);
        layer.customSeeds = sample;
        scene.layers.add(layer);
    }

    /** Short expanding blast wave: a flat, fast ring that fades in a few ticks. */
    private void shockwave(Scene scene, double radius, double yawDeg) {
        int count = 90;
        List<double[]> pts = new ArrayList<>(count);
        Random random = new Random();
        for (int i = 0; i < count; i++) {
            double a = (i + random.nextDouble() * 0.35) / count * Math.PI * 2.0;
            double rr = 0.85 + random.nextDouble() * 0.3;
            pts.add(new double[]{Math.cos(a) * rr, (random.nextDouble() - 0.5) * 0.06, Math.sin(a) * rr});
        }
        double seed = Math.max(0.35, radius * 0.07);
        Layer layer = makeLayer(pts, seed, 1.0, 0.05, 12, 0, null, ColorMode.SOLID,
                ParticleCatalog.GLOW, 2.6, yawDeg,
                "vx=4.6*dx*pow(0.58,t);vy=4.6*dy*pow(0.58,t);vz=4.6*dz*pow(0.58,t);alpha=max(0,1-t*0.085)");
        layer.color1 = 0xFFFFF2;
        layer.color2 = 0xFFFFF2;
        scene.layers.add(layer);
    }

    /** Slow, long-lived smoke cloud left where the shell detonated. */
    private void smoke(Scene scene, double radius, double yawDeg) {
        int count = (int) (36 * this.fx.smoke);
        if (count <= 0) {
            return;
        }
        List<double[]> pts = new ArrayList<>(count);
        Random random = new Random();
        for (int i = 0; i < count; i++) {
            double a = random.nextDouble() * Math.PI * 2.0;
            double b = random.nextDouble() * 2.0 - 1.0;
            double ring = Math.sqrt(Math.max(0.0, 1.0 - b * b));
            double rr = Math.cbrt(random.nextDouble()) * 0.9;
            pts.add(new double[]{Math.cos(a) * ring * rr, b * rr, Math.sin(a) * ring * rr});
        }
        Layer layer = makeLayer(pts, Math.max(0.8, radius * 0.22), 1.0, 0.15, 90, 0, null, ColorMode.SOLID,
                ParticleCatalog.WHITE_SMOKE, 3.4, yawDeg,
                "vx=x*0.012;vy=0.010;vz=z*0.012;alpha=max(0,1-t*0.011)");
        layer.color1 = 0x9A9A9A;
        layer.color2 = 0x9A9A9A;
        scene.layers.add(layer);
    }

    /** Burning fragments that keep falling long after the stars have faded. */
    private void debris(Scene scene, List<Seed> seeds, double radius, int life, double yawDeg) {
        if (this.fx.debris <= 0.01) {
            return;
        }
        List<Seed> sample = new ArrayList<>();
        int target = (int) Math.min(240, 120 * this.fx.debris);
        int step = Math.max(6, seeds.size() / Math.max(1, target));
        for (int i = 0; i < seeds.size(); i += step) {
            sample.add(seeds.get(i));
        }
        if (sample.isEmpty()) {
            return;
        }
        int debrisLife = (int) Math.min(400, Math.max(50, life * 2.1));
        String expr = FireworkExpr.shell(0.85, 0.94, 0.0028 * this.fx.gravity, 1.0 / debrisLife, 0.995, 0.35, 0.25)
                + "vx=vx+0.0007*t;vz=vz+0.0004*t;";
        Layer layer = new Layer(PresetKind.SPHERE);
        layer.colorMode = ColorMode.SOLID;
        layer.color1 = 0xFFB060;
        layer.color2 = 0xFFB060;
        layer.count = sample.size();
        layer.scale = radius;
        layer.life = debrisLife;
        layer.particleType = ParticleCatalog.FLAME.ordinal();
        layer.size = 0.7;
        layer.customExpr = expr;
        layer.customSeeds = sample;
        scene.layers.add(layer);
    }

    private static boolean isFlatFamily(FireworkFamily family) {
        return switch (family) {
            case HEART, STAR5, STAR6, CROSS, X_CROSS, SMILEY, BUTTERFLY, ROSE, LOTUS, SNOWFLAKE,
                    NOTE, DIAMOND, TRIANGLE, GHOST, PARACHUTE, FISH, SERPENT, TEXT, WAVE, SPIRAL -> true;
            default -> false;
        };
    }

    /** Gives flat 2D patterns real depth by copying the stars in three parallel layers. */
    private void thickenFlat(Scene scene, Layer main) {
        if (!isFlatFamily(this.family) || main.customSeeds == null || main.customSeeds.isEmpty()) {
            return;
        }
        List<Seed> seeds = main.customSeeds;
        List<Seed> sampled = seeds;
        if (seeds.size() > 720) {
            sampled = new ArrayList<>(720);
            int step = Math.max(1, seeds.size() / 720);
            for (int i = 0; i < seeds.size(); i += step) {
                sampled.add(seeds.get(i));
            }
        }
        double depth = Math.max(0.45, main.scale * 0.16);
        List<Seed> out = new ArrayList<>(sampled.size() * 3);
        for (Seed seed : sampled) {
            for (int k = -1; k <= 1; k++) {
                double taper = 1.0 - Math.abs(k) * 0.05;
                out.add(new Seed(seed.x() * taper, seed.y() * taper, seed.z() + k * depth,
                        seed.r(), seed.g(), seed.b(), seed.a()));
            }
        }
        main.customSeeds = out;
        main.count = out.size();
    }

    /** Builds a short rising launch trail that leads to the burst point. */
    public Scene buildLaunchTrail(double scale, int color, double yawDeg) {
        Scene scene = new Scene();
        scene.name = "launch";
        Random random = new Random();
        int n = 60;
        List<double[]> pts = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double t = (double) i / (n - 1);
            double y = -4.5 + t * 4.0;
            double r = 0.12 * (1.0 - t) + random.nextDouble() * 0.06;
            double a = random.nextDouble() * Math.PI * 2.0;
            pts.add(new double[]{Math.cos(a) * r, y, Math.sin(a) * r});
        }
        Layer layer = makeLayer(pts, 1.0, 0.10, 0.06, 20, 0, solidStyle(color), ColorMode.SOLID,
                ParticleCatalog.FLAME, 0.8, yawDeg,
                "vx=x*0.05;vy=0.32-0.010*t;vz=z*0.05;alpha=max(0,1-t*0.06)");
        scene.layers.add(layer);
        return scene;
    }

    // ------------------------------------------------------------------
    // layer helpers
    // ------------------------------------------------------------------

    private void burst(Scene scene, List<double[]> points, double radius, double seedFactor, double thickness,
                       int life, int delay, double yawDeg, List<ColorFrame> frames,
                       double speed, double drag, double gravity, double decay,
                       double twinkleFreq, double twinkleBase, ParticleCatalog particle, double size) {
        if (points.isEmpty() || speed <= 0) {
            return;
        }
        FireworkPhysicsProfile prof = FireworkPhysicsProfile.of(this.family);
        double adjSpeed = speed * this.fx.burstPower;
        double effDrag = Math.max(0.75, Math.min(0.985, 1.0 - (1.0 - Math.max(prof.linearDrag * 0.92, drag)) * this.fx.drag));
        double effGrav = Math.max(gravity, prof.gravity * 0.65) * this.fx.gravity;
        double effSize = Math.min(4.0, size * (0.85 + 0.15 * this.fx.brightness));
        Layer layer = makeLayer(points, radius, seedFactor, thickness, life, delay, frames, ColorMode.GRADIENT,
                particle, effSize, yawDeg,
                FireworkExpr.shell(adjSpeed, effDrag, effGrav, 1.0 / Math.max(20, life), decay,
                        twinkleFreq * this.fx.twinkle, twinkleBase));
        scene.layers.add(layer);
    }

    /** Burst with an extra spin term (galaxies / pinwheels). */
    private void burstd(Scene scene, List<double[]> points, double radius, double seedFactor, double thickness,
                        int life, double yawDeg, List<ColorFrame> frames,
                        double speed, double drag, double gravity, double decay, double spin,
                        ParticleCatalog particle, double size) {
        if (points.isEmpty()) {
            return;
        }
        FireworkPhysicsProfile prof = FireworkPhysicsProfile.of(this.family);
        double adjSpeed = speed * this.fx.burstPower;
        double effDrag = Math.max(0.75, Math.min(0.985, 1.0 - (1.0 - Math.max(prof.linearDrag * 0.92, drag)) * this.fx.drag));
        double effGrav = Math.max(gravity, prof.gravity * 0.65) * this.fx.gravity;
        double effSize = Math.min(4.0, size * (0.85 + 0.15 * this.fx.brightness));
        Layer layer = makeLayer(points, radius, seedFactor, thickness, life, 0, frames, ColorMode.GRADIENT,
                particle, effSize, yawDeg,
                FireworkExpr.shellSpin(adjSpeed, effDrag, effGrav, 1.0 / Math.max(20, life), decay, spin));
        scene.layers.add(layer);
    }

    private void sparkle(Scene scene, List<double[]> points, double radius, double seedFactor, int life,
                         double yawDeg, ParticleCatalog particle) {
        if (points.isEmpty()) {
            return;
        }
        if (this.fx.glitter <= 0.01) {
            return;
        }
        List<double[]> sample = new ArrayList<>();
        int step = Math.max(4, points.size() / Math.max(1, (int) (140 * this.fx.glitter)));
        for (int i = 0; i < points.size(); i += step) {
            sample.add(points.get(i));
        }
        int sparkleLife = (int) (life * 1.25);
        Layer layer = makeLayer(sample, radius, seedFactor, 0.12, sparkleLife, 0, null, ColorMode.RAINBOW,
                particle, 0.9, yawDeg,
                FireworkExpr.shell(2.7, 0.75, 0.0007, 1.0 / Math.max(20, sparkleLife), 0.996, 0.75, 0.35));
        scene.layers.add(layer);
    }

    private void embers(Scene scene, List<double[]> points, double radius, double seedFactor, int life,
                        double yawDeg, List<ColorFrame> frames) {
        if (points.isEmpty()) {
            return;
        }
        List<double[]> sample = new ArrayList<>();
        int step = Math.max(4, points.size() / 130);
        for (int i = 0; i < points.size(); i += step) {
            sample.add(points.get(i));
        }
        Layer layer = makeLayer(sample, radius, seedFactor, 0.14, life, 0, frames, ColorMode.GRADIENT,
                ParticleCatalog.CRIT, 1.3, yawDeg,
                FireworkExpr.shell(1.35, 0.88, 0.0032, 1.0 / Math.max(20, life), 0.994, 0.9, 0.4));
        scene.layers.add(layer);
    }

    private void flash(Scene scene, double yawDeg) {
        List<double[]> pts = new ArrayList<>(28);
        Random random = new Random();
        for (int i = 0; i < 28; i++) {
            double a = random.nextDouble() * Math.PI * 2.0;
            double b = random.nextDouble() * 2.0 - 1.0;
            double ring = Math.sqrt(Math.max(0, 1 - b * b));
            pts.add(new double[]{Math.cos(a) * ring * 0.10, b * 0.10, Math.sin(a) * ring * 0.10});
        }
        Layer layer = makeLayer(pts, 5.0, 0.10, 0.04, 6, 0, null, ColorMode.SOLID, ParticleCatalog.GLOW,
                2.8, yawDeg, FireworkExpr.flash(0.20));
        scene.layers.add(layer);
    }

    private Layer buildTextLayer(List<double[]> points, double radius, double seedFactor, double thickness,
                                 int life, double yawDeg, List<ColorFrame> frames) {
        double seed = radius * seedFactor;
        double yaw = Math.toRadians(yawDeg);
        List<Seed> seeds = new ArrayList<>(points.size());
        double minU = Double.MAX_VALUE;
        double maxU = -Double.MAX_VALUE;
        for (double[] p : points) {
            minU = Math.min(minU, p[0]);
            maxU = Math.max(maxU, p[0]);
        }
        double span = Math.max(0.0001, maxU - minU);
        int index = 0;
        for (double[] p : points) {
            double n1 = Noise.fbm(index * 0.21, 2.2, 7.7 + this.noiseSeed * 0.00001);
            double n2 = Noise.fbm(index * 0.13 + 3.1, 9.4, 1.5);
            double u = (p[0] + (n1 - 0.5) * 0.28) * seed;
            double v = (p[1] + (n2 - 0.5) * 0.28) * seed;
            double depth = (n2 - 0.5) * seed * 0.65;
            double x = -u * Math.cos(yaw) - depth * Math.sin(yaw);
            double z = -u * Math.sin(yaw) + depth * Math.cos(yaw);
            double t = (p[0] - minU) / span;
            int color = ColorUtil.vivid(frames != null && !frames.isEmpty()
                    ? frames.get(0).rgb
                    : ColorUtil.hsv(t * 300 + 20, 0.85, 1.0), 0.38);
            double tint = 0.88 + n1 * 0.24;
            seeds.add(new Seed(x, v, z,
                    (float) Math.min(1, ColorUtil.red(color) / 255f * tint),
                    (float) Math.min(1, ColorUtil.green(color) / 255f * tint),
                    (float) Math.min(1, ColorUtil.blue(color) / 255f * tint), 1f));
            index++;
            if (n2 < 0.06) {
                // Drop a few points so the text/grid is less regular.
                seeds.remove(seeds.size() - 1);
            }
        }
        Layer layer = new Layer(PresetKind.SPHERE);
        layer.colorMode = ColorMode.GRADIENT;
        layer.color1 = frames != null && !frames.isEmpty() ? frames.get(0).rgb : 0xFFFFFF;
        layer.color2 = 0xFFFFFF;
        layer.count = seeds.size();
        layer.scale = radius;
        layer.life = life;
        layer.delay = 0;
        layer.particleType = ParticleCatalog.DUST.ordinal();
        layer.size = 1.25;
        layer.alpha = 1.0;
        String expr = FireworkExpr.shell(3.1, 0.70, 0.0004, 1.0 / Math.max(20, life), 0.997);
        if (frames != null && !frames.isEmpty()) {
            expr = expr + (expr.endsWith(";") ? "" : ";") + FireworkExpr.colorFrames(frames, life);
        }
        layer.customExpr = expr;
        layer.customSeeds = seeds;
        return layer;
    }

    private Layer makeLayer(List<double[]> points, double radius, double seedFactor, double thickness,
                            int life, int delay, List<ColorFrame> frames, ColorMode mode,
                            ParticleCatalog particle, double size, double yawDeg, String expression) {
        Layer layer = new Layer(PresetKind.SPHERE);
        double seed = radius * seedFactor;
        double yaw = Math.toRadians(yawDeg);
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        int n = Math.max(1, points.size());
        List<Seed> seeds = new ArrayList<>(n);
        Random random = new Random();
        int frameColor = -1;
        if (frames != null && !frames.isEmpty()) {
            frameColor = frames.get(0).rgb & 0xFFFFFF;
        }
        boolean flat = isFlatFamily(this.family);
        for (int i = 0; i < n && i < points.size(); i++) {
            double[] p = points.get(i);
            double n1 = Noise.fbm(i * 0.17 + 0.3, 1.7 + this.noiseSeed * 0.00001, 4.2);
            double n2 = Noise.fbm(i * 0.11 + 5.1, 3.3, 8.4 + this.noiseSeed * 0.00001);
            double n3 = Noise.fbm(i * 0.23 + 9.7, 6.9, 2.2);
            // Per-axis variation: every star gets a slightly different direction, so the
            // shell scatters sideways instead of looking like a perfect radial copy.
            double u = p[0] * seed * (1.0 + (n1 * 2.0 - 1.0) * thickness * 2.4);
            double v = p[1] * seed * (1.0 + (n2 * 2.0 - 1.0) * thickness * 2.4);
            double w = p[2] * seed * (1.0 + (n3 * 2.0 - 1.0) * thickness * 2.4);
            if (flat && w == 0.0) {
                // Gentle cylindrical bend: depth without the "thick slab" look.
                w = u * 0.16;
            }
            double x = -u * cos - w * sin;
            double z = -u * sin + w * cos;
            int color;
            if (frameColor >= 0) {
                color = frameColor;
            } else if (mode == ColorMode.RAINBOW) {
                color = ColorUtil.hsv((i + 0.5) / n * 360.0 + random.nextDouble() * 25.0, 0.85, 1.0);
            } else {
                color = ColorUtil.vivid(colorAt(mode, this.color1, this.color2, (i + 0.5) / n, random), 0.38);
            }
            double tint = 0.9 + n2 * 0.2;
            int rr = (int) Math.min(255, ColorUtil.red(color) * tint);
            int gg = (int) Math.min(255, ColorUtil.green(color) * tint);
            int bb = (int) Math.min(255, ColorUtil.blue(color) * tint);
            seeds.add(new Seed(x, v, z, rr / 255f, gg / 255f, bb / 255f, 1.0f));
        }
        layer.colorMode = frameColor >= 0 ? ColorMode.SOLID : mode;
        layer.color1 = frameColor >= 0 ? frameColor : this.color1;
        layer.color2 = this.color2;
        layer.count = seeds.size();
        layer.scale = radius;
        layer.life = life;
        layer.delay = delay;
        layer.particleType = particle.ordinal();
        layer.size = size;
        layer.alpha = 1.0;
        String finalExpr = expression;
        if (frames != null && !frames.isEmpty()) {
            finalExpr = finalExpr + (finalExpr.endsWith(";") ? "" : ";") + FireworkExpr.colorFrames(frames, life);
        }
        layer.customExpr = finalExpr;
        layer.customSeeds = seeds;
        return layer;
    }

    private List<ColorFrame> solidStyle(int color) {
        List<ColorFrame> frames = new ArrayList<>(1);
        frames.add(new ColorFrame(0f, color));
        return frames;
    }

    private static List<ColorFrame> twoFrames(int c1, int c2) {
        List<ColorFrame> frames = new ArrayList<>(2);
        frames.add(new ColorFrame(0f, c1));
        frames.add(new ColorFrame(0.85f, c2));
        return frames;
    }

    private static int li(int base, double lifeScale) {
        return (int) Math.max(18, Math.min(500, base * lifeScale));
    }

    private static int colorAt(ColorMode mode, int c1, int c2, double t, Random random) {
        return switch (mode) {
            case SOLID -> c1 & 0xFFFFFF;
            case GRADIENT -> ColorUtil.lerp(c1, c2, t);
            case RAINBOW -> ColorUtil.hsv(t * 360.0 + random.nextDouble() * 25.0, 0.85, 1.0);
        };
    }

    public String display() {
        return this.zh;
    }

    /** A representative burst lifetime for the timeline clip width. */
    public int displayLife() {
        return 130;
    }
}
