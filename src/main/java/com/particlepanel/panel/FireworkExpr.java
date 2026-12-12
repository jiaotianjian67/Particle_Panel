// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Realistic per-tick motion for firework stars.
 *
 * <p>AnotherColorBlock's expression engine gives every particle its initial offset from the
 * shell centre as {@code dx, dy, dz} (set once) plus the initial distance {@code ddis}.
 * We use those to drive a true vector velocity:</p>
 *
 * <ul>
 *   <li>initial velocity points along the particle's own spawn direction (not straight up),</li>
 *   <li>the burst velocity decays exponentially with air drag ({@code pow(drag, t)}),</li>
 *   <li>gravity is a constant downward acceleration ({@code -g * t}), so the stars arc and fall
 *       like real burning stars instead of hanging in the air,</li>
 *   <li>colour decays gradually while alpha fades out, and</li>
 *   <li>optional twinkle/strobe keeps the embers sparkling.</li>
 * </ul>
 */
public final class FireworkExpr {
    private FireworkExpr() {
    }

    /**
     * Radial shell burst.
     *
     * @param speed      velocity multiplier applied to the initial offset (blocks/tick per block)
     * @param drag       exponential velocity decay per tick, e.g. 0.72
     * @param gravity    downward acceleration per tick^2
     * @param fade       alpha fade per tick (1 / lifetime)
     * @param colorDecay per-tick colour multiplier (1.0 = no decay)
     */
    public static String shell(double speed, double drag, double gravity, double fade, double colorDecay) {
        return shell(speed, drag, gravity, fade, colorDecay, 0.0, 0.0);
    }

    /** Radial shell burst with realistic terminal-velocity gravity and an optional twinkle. */
    public static String shell(double speed, double drag, double gravity, double fade,
                               double colorDecay, double twinkleFreq, double twinkleBase) {
        double effDrag = Math.max(0.55, Math.min(0.985, drag));
        double vTerm = gravity / Math.max(0.015, 1.0 - effDrag);
        StringBuilder sb = new StringBuilder(240);
        sb.append("vx=").append(fmt(speed)).append("*dx*pow(").append(fmt(effDrag)).append(",t);");
        sb.append("vy=(").append(fmt(speed)).append("*dy+").append(fmt(vTerm)).append(")*pow(")
                .append(fmt(effDrag)).append(",t)-").append(fmt(vTerm)).append(";");
        sb.append("vz=").append(fmt(speed)).append("*dz*pow(").append(fmt(effDrag)).append(",t);");
        appendAlpha(sb, fade, twinkleFreq, twinkleBase);
        appendColorDecay(sb, colorDecay);
        return sb.toString();
    }

    /** Radial shell burst with a rotating tangential component (pinwheels / spiral galaxies). */
    public static String shellSpin(double speed, double drag, double gravity, double fade,
                                   double colorDecay, double spin) {
        double effDrag = Math.max(0.55, Math.min(0.985, drag));
        double vTerm = gravity / Math.max(0.015, 1.0 - effDrag);
        StringBuilder sb = new StringBuilder(280);
        sb.append("vx=").append(fmt(speed)).append("*dx*pow(").append(fmt(effDrag)).append(",t)-")
                .append(fmt(spin)).append("*z;");
        sb.append("vy=(").append(fmt(speed)).append("*dy+").append(fmt(vTerm)).append(")*pow(")
                .append(fmt(effDrag)).append(",t)-").append(fmt(vTerm)).append(";");
        sb.append("vz=").append(fmt(speed)).append("*dz*pow(").append(fmt(effDrag)).append(",t)+")
                .append(fmt(spin)).append("*x;");
        appendAlpha(sb, fade, 0, 0);
        appendColorDecay(sb, colorDecay);
        return sb.toString();
    }

    /** Directional streak (comet / meteor / rocket) with drag and terminal-velocity gravity. */
    public static String directional(double vx, double vy, double vz, double drag, double gravity,
                                     double fade, double colorDecay, double twinkleFreq, double twinkleBase) {
        double effDrag = Math.max(0.55, Math.min(0.985, drag));
        double vTerm = gravity / Math.max(0.015, 1.0 - effDrag);
        StringBuilder sb = new StringBuilder(240);
        sb.append("vx=").append(fmt(vx)).append("*pow(").append(fmt(effDrag)).append(",t);");
        sb.append("vy=(").append(fmt(vy)).append("+").append(fmt(vTerm)).append(")*pow(")
                .append(fmt(effDrag)).append(",t)-").append(fmt(vTerm)).append(";");
        sb.append("vz=").append(fmt(vz)).append("*pow(").append(fmt(effDrag)).append(",t);");
        appendAlpha(sb, fade, twinkleFreq, twinkleBase);
        appendColorDecay(sb, colorDecay);
        return sb.toString();
    }

    /** Upward spray (fountain / volcano): radial spread plus an upward impulse, then terminal gravity. */
    public static String upward(double speed, double up, double drag, double gravity,
                                double fade, double colorDecay) {
        double effDrag = Math.max(0.55, Math.min(0.985, drag));
        double vTerm = gravity / Math.max(0.015, 1.0 - effDrag);
        StringBuilder sb = new StringBuilder(240);
        sb.append("vx=").append(fmt(speed)).append("*dx*pow(").append(fmt(effDrag)).append(",t);");
        sb.append("vy=(").append(fmt(speed)).append("*dy+").append(fmt(up)).append("+").append(fmt(vTerm))
                .append(")*pow(").append(fmt(effDrag)).append(",t)-").append(fmt(vTerm)).append(";");
        sb.append("vz=").append(fmt(speed)).append("*dz*pow(").append(fmt(effDrag)).append(",t);");
        appendAlpha(sb, fade, 0, 0);
        appendColorDecay(sb, colorDecay);
        return sb.toString();
    }

    /** Downward curtain (waterfall). */
    public static String falling(double spread, double speed, double gravity, double fade, double colorDecay) {
        StringBuilder sb = new StringBuilder(200);
        sb.append("vx=").append(fmt(spread)).append("*dx;");
        sb.append("vy=-").append(fmt(speed)).append("-").append(fmt(gravity)).append("*t;");
        sb.append("vz=").append(fmt(spread)).append("*dz;");
        appendAlpha(sb, fade, 0, 0);
        appendColorDecay(sb, colorDecay);
        return sb.toString();
    }

    /** Hanging tendrils (jellyfish): slow downward drift. */
    public static String hanging(double spread, double drift, double fade, double colorDecay) {
        StringBuilder sb = new StringBuilder(170);
        sb.append("vx=").append(fmt(spread)).append("*dx;");
        sb.append("vy=-").append(fmt(drift)).append(";");
        sb.append("vz=").append(fmt(spread)).append("*dz;");
        appendAlpha(sb, fade, 0, 0);
        appendColorDecay(sb, colorDecay);
        return sb.toString();
    }

    /** Static glow that flashes out quickly (shell flash). */
    public static String flash(double fade) {
        return "vx=0;vy=0;vz=0;alpha=max(0,1-t*" + fmt(fade) + ")";
    }

    /**
     * Colour keyframes over the particle lifetime.
     * Builds a piecewise-linear RGB animation with clamp expressions.
     */
    public static String colorFrames(List<ColorFrame> frames, int life) {
        if (frames == null || frames.isEmpty()) {
            return "";
        }
        List<ColorFrame> sorted = new ArrayList<>(frames);
        sorted.sort(Comparator.comparingDouble(frame -> frame.at));
        double k = 1.0 / Math.max(20, life);
        if (sorted.size() == 1) {
            int c = sorted.get(0).rgb;
            return "cr=" + fmt(ColorUtil.red(c) / 255.0) + ";cg=" + fmt(ColorUtil.green(c) / 255.0)
                    + ";cb=" + fmt(ColorUtil.blue(c) / 255.0);
        }
        double[] r = new double[sorted.size()];
        double[] g = new double[sorted.size()];
        double[] b = new double[sorted.size()];
        for (int i = 0; i < sorted.size(); i++) {
            r[i] = ColorUtil.red(sorted.get(i).rgb) / 255.0;
            g[i] = ColorUtil.green(sorted.get(i).rgb) / 255.0;
            b[i] = ColorUtil.blue(sorted.get(i).rgb) / 255.0;
        }
        return "cr=min(1,max(0," + channelSum(r, sorted, k) + "));"
                + "cg=min(1,max(0," + channelSum(g, sorted, k) + "));"
                + "cb=min(1,max(0," + channelSum(b, sorted, k) + "))";
    }

    private static String channelSum(double[] values, List<ColorFrame> frames, double k) {
        StringBuilder sb = new StringBuilder();
        sb.append(fmt(values[0]));
        for (int i = 1; i < values.length; i++) {
            double a0 = frames.get(i - 1).at;
            double a1 = frames.get(i).at;
            double span = Math.max(0.0001, a1 - a0);
            double inv = 1.0 / span;
            sb.append("+(").append(fmt(values[i] - values[i - 1])).append(")*min(1,max(0,(t*")
                    .append(fmt(k)).append("-").append(fmt(a0)).append(")*").append(fmt(inv)).append("))");
        }
        return sb.toString();
    }

    private static void appendAlpha(StringBuilder sb, double fade, double twinkleFreq, double twinkleBase) {
        if (twinkleFreq > 0.0001) {
            double base = Math.max(0.0, Math.min(0.95, twinkleBase));
            // Keep a 55% floor so twinkle never looks like broken on/off flicker.
            sb.append("alpha=(0.55+0.45*(").append(fmt(base)).append("+").append(fmt(1.0 - base))
                    .append("*abs(sin(t*").append(fmt(twinkleFreq)).append("))))*max(0,1-t*")
                    .append(fmt(fade)).append(");");
        } else {
            sb.append("alpha=max(0,1-t*").append(fmt(fade)).append(");");
        }
    }

    private static void appendColorDecay(StringBuilder sb, double colorDecay) {
        double decay = colorDecay;
        // Main stars barely dim (they must stay visibly bright); only debris/embers get darker.
        if (decay >= 0.996 && decay < 0.9995) {
            decay = 0.9995;
        }
        if (decay < 0.99999) {
            sb.append("cr=cr*").append(fmt(decay)).append(";");
            sb.append("cg=cg*").append(fmt(decay)).append(";");
            sb.append("cb=cb*").append(fmt(decay)).append(";");
        }
    }

    private static String fmt(double value) {
        String text = String.format(Locale.ROOT, "%.6f", value);
        text = text.replaceAll("0+$", "");
        if (text.endsWith(".")) {
            text = text.substring(0, text.length() - 1);
        }
        return text.isEmpty() ? "0" : text;
    }
}
