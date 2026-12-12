// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import com.noone.particleex.util.IExecutable;
import com.noone.particleex.util.ParticleStruct;

/**
 * Typed ParticleEx programs. Incoming t starts at zero. ParticleEx applies displacement
 * relative to the previous tick and synchronizes colour after the normal particle tick.
 * Retain those semantics (including dx at ignition) without generating a class per velocity.
 */
public final class SparkMotion implements IExecutable {
    public enum Kind { HEAD, GOLD, EMBER, RING, DEBRIS, CRACKLE, CORE, GLOW, SMOKE }

    private final ParticleStruct data = new ParticleStruct();
    private final Kind kind;
    private final double vx, vy, vz, gravity, alpha, fade;
    private double speed = 1;
    private final float opacity;

    SparkMotion(Kind kind, double vx, double vy, double vz, double gravity, float alpha, int life) {
        this(kind, vx, vy, vz, gravity, alpha, life, 1.0f);
    }

    SparkMotion(Kind kind, double vx, double vy, double vz, double gravity, float alpha, int life, float opacity) {
        this.kind = kind;
        this.opacity = opacity;
        double precision = kind == Kind.CRACKLE ? 1000 : 10000;
        this.vx = rounded(vx, precision);
        this.vy = rounded(vy, precision);
        this.vz = rounded(vz, precision);
        this.gravity = rounded(gravity, 100000);
        this.alpha = rounded(alpha, 1000);
        this.fade = rounded(1.0 / life, kind == Kind.DEBRIS ? 100000 : 10000);
    }

    // Same decimal precision as the legacy expression literals.
    private static double rounded(double value, double factor) {
        return Math.copySign(Math.round(Math.abs(value) * factor) / factor, value);
    }

    @Override
    public ParticleStruct getData() {
        return data;
    }

    @Override
    public int invoke() {
        double t = data.t;
        switch (kind) {
            case HEAD -> {
                move(1, 0, 0, 0);
                data.alpha = Math.max(0, alpha * (1 - t * 0.35));
            }
            case GOLD, EMBER -> {
                move(0.84, 0, 0.004, 0);
                boolean gold = kind == Kind.GOLD;
                data.cr = Math.max(gold ? 0.32 : 0.22, data.cr * (gold ? 0.976 : 0.968));
                data.cg = Math.max(gold ? 0.11 : 0.18, data.cg * (gold ? 0.932 : 0.958));
                data.cb = Math.max(gold ? 0.03 : 0.16, data.cb * (gold ? 0.875 : 0.950));
                data.alpha = Math.max(0, 1 - t * fade);
            }
            case RING -> {
                move(0.72, 0, 0, 0);
                data.alpha = Math.max(0, 0.85 * (1 - t * 0.11));
            }
            case DEBRIS -> {
                move(0.92, 0.0008, gravity, 0.0004);
                data.alpha = Math.max(0, 1 - t * fade);
            }
            case CRACKLE -> {
                move(0.76, 0, 0.01, 0);
                data.alpha = Math.max(0, 1 - t * 0.14);
            }
            case CORE -> {
                data.vx = data.dx * 0.18;
                data.vy = data.dy * 0.18;
                data.vz = data.dz * 0.18;
                data.alpha = Math.max(0, 1 - t * 0.18);
            }
            case GLOW -> data.alpha = Math.max(0, 1 - t * 0.22);
            case SMOKE -> {
                data.vx = 0.0018;
                data.vy = 0.014;
                data.vz = 0.0008;
                data.alpha = Math.max(0, 0.58 * (1 - t * 0.014));
            }
        }
        data.alpha *= opacity;
        return 0;
    }

    private void move(double drag, double windX, double fall, double windZ) {
        data.vx = vx * speed + windX * data.t;
        data.vy = vy * speed - fall * data.t;
        data.vz = vz * speed + windZ * data.t;
        speed *= drag;
    }
}
