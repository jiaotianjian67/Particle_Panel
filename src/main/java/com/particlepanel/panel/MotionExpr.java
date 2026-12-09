// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.Locale;

/**
 * Builds AnotherColorBlock expression strings for the layer motion presets.
 *
 * <p>The expression engine runs once per client tick for every particle. Available
 * variables include x, y, z, s1, s2, dis, t, cr, cg, cb, alpha, vx, vy, vz, cx, cy, cz,
 * dx, dy, dz and the usual java.lang.Math functions.</p>
 */
public final class MotionExpr {
    private MotionExpr() {
    }

    /** Returns the expression string, or {@code null} for no motion. */
    public static String build(Layer layer) {
        if (layer.customExpr != null && !layer.customExpr.isBlank()) {
            return layer.customExpr;
        }
        if (layer.motion == null || layer.motion == MotionKind.NONE) {
            return null;
        }
        double s = Math.max(0.0, layer.motionAmount * layer.speed);
        return switch (layer.motion) {
            case SPIN_Y -> {
                double a = 0.030 * s;
                yield fmt("vx=%f*z;vz=%f*x", -a, a);
            }
            case SPIN_Z -> {
                double a = 0.030 * s;
                yield fmt("vx=%f*y;vy=%f*x", -a, a);
            }
            case EXPAND -> {
                double k = 0.020 * s;
                yield fmt("vx=%f*x;vy=%f*y;vz=%f*z", k, k, k);
            }
            case CONTRACT -> {
                double k = -0.020 * s;
                yield fmt("vx=%f*x;vy=%f*y;vz=%f*z", k, k, k);
            }
            case RISE -> fmt("vy=%f", 0.055 * s);
            case FALL -> fmt("vy=%f", -0.055 * s);
            case SWIRL -> {
                double a = 0.026 * s;
                yield fmt("vx=%f*z;vz=%f*x;vy=%f", -a, a, 0.030 * s);
            }
            case WAVE -> fmt("vy=%f*sin(x*2+t*0.15)", 0.060 * s);
            case RAINBOW -> {
                double w = 0.070 * s;
                yield fmt("cr,cg,cb=0.5+0.5*sin(t*%f),0.5+0.5*sin(t*%f+2.0944),0.5+0.5*sin(t*%f+4.1888)", w, w, w);
            }
            case TWINKLE -> fmt("alpha=0.25+0.75*abs(sin(t*%f))", 0.12 * s + 0.01);
            case ORBIT_TILT -> {
                double a = 0.022 * s;
                yield fmt("vx=%f*y;vy=%f*x", -a, a);
            }
            case NONE -> null;
        };
    }

    private static String fmt(String pattern, Object... args) {
        // Locale.ROOT guarantees a '.' decimal separator, which the expression lexer expects.
        return String.format(Locale.ROOT, pattern, args);
    }
}
