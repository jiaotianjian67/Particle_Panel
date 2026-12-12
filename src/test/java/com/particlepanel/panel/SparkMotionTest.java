// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.panel;

import com.noone.particleex.util.ClassExpression;
import com.noone.particleex.util.ParticleStruct;
import com.particlepanel.panel.SparkMotion.Kind;

/** Compare the typed programs to the actual beta.1 ParticleEx expressions outside the game. */
public final class SparkMotionTest {
    public static void main(String[] args) {
        for (Kind kind : Kind.values()) {
            String expr = switch (kind) {
                case HEAD -> "vx=0.1235;vy=-0.2346;vz=0.3457;alpha=max(0,0.877*(1-t*0.35))";
                case GOLD, EMBER -> "vx=0.1235*pow(0.84,t);vy=-0.2346*pow(0.84,t)-0.004*t;vz=0.3457*pow(0.84,t);"
                        + (kind == Kind.GOLD
                        ? "cr=max(0.32,cr*0.976);cg=max(0.11,cg*0.932);cb=max(0.03,cb*0.875);"
                        : "cr=max(0.22,cr*0.968);cg=max(0.18,cg*0.958);cb=max(0.16,cb*0.950);")
                        + "alpha=max(0,1-t*0.0189)";
                case RING -> "vx=0.1235*pow(0.72,t);vy=-0.2346*pow(0.72,t);vz=0.3457*pow(0.72,t);alpha=max(0,0.85*(1-t*0.11))";
                case DEBRIS -> "vx=0.1235*pow(0.92,t)+0.0008*t;vy=-0.2346*pow(0.92,t)-0.01457*t;vz=0.3457*pow(0.92,t)+0.0004*t;alpha=max(0,1-t*0.01887)";
                case CRACKLE -> "vx=0.123*pow(0.76,t);vy=-0.235*pow(0.76,t)-0.01*t;vz=0.346*pow(0.76,t);alpha=max(0,1-t*0.14)";
                case CORE -> "vx=dx*0.18;vy=dy*0.18;vz=dz*0.18;alpha=max(0,1-t*0.18)";
                case GLOW -> "alpha=max(0,1-t*0.22)";
                case SMOKE -> "vx=0.0018;vy=0.014;vz=0.0008;alpha=max(0,0.58*(1-t*0.014))";
            };
            var reference = ClassExpression.parse(expr);
            var actual = new SparkMotion(kind, 0.123456, -0.234567, 0.345678, 0.014567, 0.8766f, 53);
            ParticleStruct a = reference.getData(), b = actual.getData();
            a.cr = b.cr = 0.94;
            a.cg = b.cg = 0.78;
            a.cb = b.cb = 0.62;
            a.dx = b.dx = -0.8;
            a.dy = b.dy = 0.3;
            a.dz = b.dz = 0.7;
            for (int t = 0; t < 180; t++) {
                a.t = b.t = t;
                reference.invoke();
                actual.invoke();
                double error = Math.abs(a.vx - b.vx) + Math.abs(a.vy - b.vy) + Math.abs(a.vz - b.vz)
                        + Math.abs(a.cr - b.cr) + Math.abs(a.cg - b.cg) + Math.abs(a.cb - b.cb)
                        + Math.abs(a.alpha - b.alpha);
                if (!(error < 1e-10)) throw new AssertionError(kind + " tick=" + t + " error=" + error);
            }
        }
        System.out.println("SparkMotion PASSED: " + Kind.values().length + " programs x 180 ticks");
    }
}
