// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

/**
 * A single layer (one preset instance) inside a scene.
 * All values are public and Gson serializable on purpose.
 */
public class Layer {
    public PresetKind preset = PresetKind.SPHERE;
    public boolean enabled = true;

    /** Offset from the scene origin, in blocks. */
    public double offX;
    public double offY;
    public double offZ;

    /** Shape radius / scale (blocks). */
    public double scale = 3.0;
    /** Number of particles. */
    public int count = 400;
    /** Particle size hint (used by dust). */
    public double size = 1.0;
    /** Motion strength multiplier. */
    public double speed = 1.0;
    /** Random offset applied to every generated point (blocks). */
    public double jitter = 0.02;
    /** Shape thickness hint, 0..1. */
    public double thickness = 0.35;
    /** Alpha 0..1. */
    public double alpha = 1.0;

    /** Particle life time in ticks; -1 means infinite. */
    public int life = 90;
    /** Delay in ticks before this layer starts spawning. */
    public int delay;
    /** When > 0, spread the spawn of the layer over this many ticks (draw-in animation). */
    public int drawTicks;

    public ColorMode colorMode = ColorMode.RAINBOW;
    public int color1 = 0xFFFFFF;
    public int color2 = 0x66CCFF;

    public int particleType;
    public MotionKind motion = MotionKind.NONE;
    public double motionAmount = 1.0;

    /** Optional custom expression; when set it overrides the motion preset (used by fireworks). */
    public String customExpr;
    /** Pre-generated particle seeds; when set the shape generator is skipped (not serialized). */
    public transient java.util.List<Seed> customSeeds;

    public Layer() {
    }

    public Layer(PresetKind kind) {
        this.preset = kind;
        this.applyDefaults(kind);
    }

    public void applyDefaults(PresetKind kind) {
        this.preset = kind;
        this.scale = kind.scale;
        this.count = kind.count;
        this.life = kind.life;
        this.offX = 0;
        this.offY = 0;
        this.offZ = 0;
        this.size = 0.8;
        this.speed = 1.0;
        this.jitter = 0.02;
        this.thickness = 0.35;
        this.alpha = 1.0;
        this.delay = 0;
        this.drawTicks = 0;
        this.motionAmount = 1.0;
        this.color1 = 0xFFFFFF;
        this.color2 = 0x66CCFF;
        switch (kind) {
            case SPHERE -> {
                this.particleType = ParticleCatalog.DUST.ordinal();
                this.colorMode = ColorMode.RAINBOW;
                this.motion = MotionKind.SPIN_Y;
            }
            case RING -> {
                this.particleType = ParticleCatalog.DUST.ordinal();
                this.colorMode = ColorMode.GRADIENT;
                this.color1 = 0x66CCFF;
                this.color2 = 0xFF66CC;
                this.motion = MotionKind.SPIN_Y;
            }
            case HELIX -> {
                this.particleType = ParticleCatalog.END_ROD.ordinal();
                this.colorMode = ColorMode.GRADIENT;
                this.color1 = 0x44FFAA;
                this.color2 = 0xAA44FF;
                this.motion = MotionKind.SPIN_Y;
            }
            case HEART -> {
                this.particleType = ParticleCatalog.DUST.ordinal();
                this.colorMode = ColorMode.SOLID;
                this.color1 = 0xFF3355;
                this.motion = MotionKind.NONE;
                this.size = 1.2;
            }
            case STAR -> {
                this.particleType = ParticleCatalog.CRIT.ordinal();
                this.colorMode = ColorMode.RAINBOW;
                this.motion = MotionKind.SPIN_Z;
            }
            case GALAXY -> {
                this.particleType = ParticleCatalog.DUST.ordinal();
                this.colorMode = ColorMode.RAINBOW;
                this.motion = MotionKind.SPIN_Y;
                this.jitter = 0.06;
            }
            case FIREWORK -> {
                this.particleType = ParticleCatalog.FIREWORK.ordinal();
                this.colorMode = ColorMode.RAINBOW;
                this.motion = MotionKind.EXPAND;
                this.life = 60;
                this.scale = 1.6;
                this.size = 1.0;
            }
            case SNOWFLAKE -> {
                this.particleType = ParticleCatalog.SNOWFLAKE.ordinal();
                this.colorMode = ColorMode.SOLID;
                this.color1 = 0xDDF4FF;
                this.motion = MotionKind.SPIN_Y;
            }
            case DNA -> {
                this.particleType = ParticleCatalog.ENCHANT.ordinal();
                this.colorMode = ColorMode.GRADIENT;
                this.color1 = 0x33FF66;
                this.color2 = 0x3366FF;
                this.motion = MotionKind.SPIN_Y;
            }
            case CUBE -> {
                this.particleType = ParticleCatalog.END_ROD.ordinal();
                this.colorMode = ColorMode.SOLID;
                this.color1 = 0x33DDFF;
                this.motion = MotionKind.SPIN_Z;
            }
            case WAVE -> {
                this.particleType = ParticleCatalog.DUST.ordinal();
                this.colorMode = ColorMode.GRADIENT;
                this.color1 = 0x33FFFF;
                this.color2 = 0x3366FF;
                this.motion = MotionKind.WAVE;
            }
            case TORNADO -> {
                this.particleType = ParticleCatalog.DUST.ordinal();
                this.colorMode = ColorMode.GRADIENT;
                this.color1 = 0xAAAAAA;
                this.color2 = 0xFFFFFF;
                this.motion = MotionKind.SWIRL;
                this.jitter = 0.05;
            }
            case VORTEX -> {
                this.particleType = ParticleCatalog.DUST.ordinal();
                this.colorMode = ColorMode.RAINBOW;
                this.motion = MotionKind.SPIN_Y;
                this.thickness = 0.6;
            }
            case ORBIT -> {
                this.particleType = ParticleCatalog.END_ROD.ordinal();
                this.colorMode = ColorMode.RAINBOW;
                this.motion = MotionKind.ORBIT_TILT;
            }
            default -> {
                this.particleType = ParticleCatalog.DUST.ordinal();
                this.colorMode = ColorMode.RAINBOW;
                this.motion = MotionKind.NONE;
            }
        }
    }

    public ParticleCatalog particle() {
        return ParticleCatalog.byIndex(this.particleType);
    }

    public Layer copy() {
        Layer copy = new Layer();
        copy.preset = this.preset;
        copy.enabled = this.enabled;
        copy.offX = this.offX;
        copy.offY = this.offY;
        copy.offZ = this.offZ;
        copy.scale = this.scale;
        copy.count = this.count;
        copy.size = this.size;
        copy.speed = this.speed;
        copy.jitter = this.jitter;
        copy.thickness = this.thickness;
        copy.alpha = this.alpha;
        copy.life = this.life;
        copy.delay = this.delay;
        copy.drawTicks = this.drawTicks;
        copy.colorMode = this.colorMode;
        copy.color1 = this.color1;
        copy.color2 = this.color2;
        copy.particleType = this.particleType;
        copy.motion = this.motion;
        copy.motionAmount = this.motionAmount;
        copy.customExpr = this.customExpr;
        copy.customSeeds = this.customSeeds;
        return copy;
    }

    public void clampValues() {
        this.count = (int) clamp(this.count, 1, 4000);
        this.scale = clamp(this.scale, 0.05, 48.0);
        this.size = clamp(this.size, 0.1, 6.0);
        this.speed = clamp(this.speed, 0.0, 8.0);
        this.jitter = clamp(this.jitter, 0.0, 2.0);
        this.thickness = clamp(this.thickness, 0.0, 1.0);
        this.alpha = clamp(this.alpha, 0.0, 1.0);
        this.life = (int) clamp(this.life, -1, 6000);
        this.delay = (int) clamp(this.delay, 0, 1200);
        this.drawTicks = (int) clamp(this.drawTicks, 0, 1200);
        this.motionAmount = clamp(this.motionAmount, 0.0, 4.0);
        this.color1 &= 0xFFFFFF;
        this.color2 &= 0xFFFFFF;
        if (this.preset == null) {
            this.preset = PresetKind.SPHERE;
        }
        if (this.colorMode == null) {
            this.colorMode = ColorMode.SOLID;
        }
        if (this.motion == null) {
            this.motion = MotionKind.NONE;
        }
        this.particleType = (int) clamp(this.particleType, 0, ParticleCatalog.values().length - 1);
    }

    public static double clamp(double value, double min, double max) {
        return value < min ? min : (value > max ? max : value);
    }
}
