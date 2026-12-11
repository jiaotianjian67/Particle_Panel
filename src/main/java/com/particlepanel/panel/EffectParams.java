// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

/** Per-shot physics/effect multipliers, edited in the shot inspector. */
public class EffectParams {
    /** Gravity multiplier (0 = no fall, 2 = heavy). */
    public double gravity = 1.0;
    /** Twinkle/strobe multiplier. */
    public double twinkle = 1.0;
    /** Extra lingering trail layer density. */
    public double trail = 1.0;
    /** Burning debris density. */
    public double debris = 1.0;
    /** Smoke cloud density. */
    public double smoke = 1.0;
    /** Sparkle/glitter density. */
    public double glitter = 1.0;
    /** Initial burst speed multiplier (0.4 - 2.5). */
    public double burstPower = 1.0;
    /** Aerodynamic air-resistance multiplier (0.4 - 2.0). */
    public double drag = 1.0;
    /** Emissive brightness & core flash multiplier (0.4 - 2.0). */
    public double brightness = 1.0;
    /** Star/trail density multiplier (0.3 - 2.0). */
    public double density = 1.0;

    public EffectParams copy() {
        EffectParams copy = new EffectParams();
        copy.gravity = this.gravity;
        copy.twinkle = this.twinkle;
        copy.trail = this.trail;
        copy.debris = this.debris;
        copy.smoke = this.smoke;
        copy.glitter = this.glitter;
        copy.burstPower = this.burstPower;
        copy.drag = this.drag;
        copy.brightness = this.brightness;
        copy.density = this.density;
        return copy;
    }

    public void clampValues() {
        this.gravity = clamp(this.gravity, 0, 2.5);
        this.twinkle = clamp(this.twinkle, 0, 2.5);
        this.trail = clamp(this.trail, 0, 2.0);
        this.debris = clamp(this.debris, 0, 2.5);
        this.smoke = clamp(this.smoke, 0, 2.0);
        this.glitter = clamp(this.glitter, 0, 2.5);
        this.burstPower = clamp(this.burstPower, 0.4, 2.5);
        this.drag = clamp(this.drag, 0.4, 2.0);
        this.brightness = clamp(this.brightness, 0.4, 2.0);
        this.density = clamp(this.density, 0.3, 2.0);
    }

    private static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }
}
