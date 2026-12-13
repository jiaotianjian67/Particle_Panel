// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Geometry helpers for the firework shells.
 *
 * <p>Every method returns points in a local basis: {@code u} = right, {@code v} = up,
 * {@code w} = depth, normalised to roughly one block radius. The preset builder rotates them
 * towards the viewer's yaw and scales them, so the shells stay face-on in a show.</p>
 */
public final class FireworkShapes {
    private static final double TAU = Math.PI * 2.0;

    private FireworkShapes() {
    }

    public static List<double[]> sphere(int count, Random random) {
        List<double[]> out = new ArrayList<>(count);
        double golden = Math.PI * (3.0 - Math.sqrt(5.0));
        for (int i = 0; i < count; i++) {
            double v = 1.0 - 2.0 * (i + 0.5) / count;
            double ring = Math.sqrt(Math.max(0.0, 1.0 - v * v));
            double a = golden * i;
            out.add(new double[]{Math.cos(a) * ring, v, Math.sin(a) * ring});
        }
        return out;
    }

    public static List<double[]> sphereShell(int count, Random random, double shellInner) {
        List<double[]> pts = sphere(count, random);
        for (double[] p : pts) {
            double len = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
            if (len > 1.0E-6) {
                double r = shellInner + (1.0 - shellInner) * (0.55 + 0.45 * random.nextDouble());
                p[0] = p[0] / len * r;
                p[1] = p[1] / len * r;
                p[2] = p[2] / len * r;
            }
        }
        return pts;
    }

    /** Vertical ring (local XY plane), optionally tilted around the local X axis. */
    public static List<double[]> ring(int count, double tiltDeg, double radius) {
        List<double[]> out = new ArrayList<>(count);
        double tilt = Math.toRadians(tiltDeg);
        double ct = Math.cos(tilt);
        double st = Math.sin(tilt);
        for (int i = 0; i < count; i++) {
            double a = (double) i / count * TAU;
            double u = Math.cos(a) * radius;
            double v = Math.sin(a) * radius;
            out.add(new double[]{u, v * ct, v * st});
        }
        return out;
    }

    public static List<double[]> ring(int count, double tiltDeg) {
        return ring(count, tiltDeg, 1.0);
    }

    public static List<double[]> disc(int count, Random random) {
        List<double[]> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double r = Math.sqrt(random.nextDouble());
            double a = random.nextDouble() * TAU;
            out.add(new double[]{Math.cos(a) * r, Math.sin(a) * r, 0});
        }
        return out;
    }

    public static List<double[]> heart(int count) {
        List<double[]> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double t = (double) i / count * TAU;
            double x = 16.0 * Math.pow(Math.sin(t), 3);
            double y = 13.0 * Math.cos(t) - 5.0 * Math.cos(2 * t) - 2.0 * Math.cos(3 * t) - Math.cos(4 * t);
            // normalised so the heart roughly fills the unit circle, centred on its middle
            out.add(new double[]{x / 17.0, (y - 2.0) / 17.0, 0});
        }
        return out;
    }

    public static List<double[]> star(int count, int points, double innerRatio) {
        List<double[]> out = new ArrayList<>(count);
        int segments = points * 2;
        for (int i = 0; i < count; i++) {
            double t = (double) i / count * segments;
            int index = (int) Math.floor(t);
            double frac = t - index;
            double a0 = Math.PI * index / points + Math.PI / 2.0;
            double a1 = Math.PI * (index + 1) / points + Math.PI / 2.0;
            double r0 = (index % 2 == 0) ? 1.0 : innerRatio;
            double r1 = ((index + 1) % 2 == 0) ? 1.0 : innerRatio;
            double u = lerp(Math.cos(a0) * r0, Math.cos(a1) * r1, frac);
            double v = lerp(Math.sin(a0) * r0, Math.sin(a1) * r1, frac);
            out.add(new double[]{u, v, 0});
        }
        return out;
    }

    public static List<double[]> cross(int count) {
        List<double[]> out = new ArrayList<>(count);
        int per = Math.max(2, count / 2);
        for (int i = 0; i < per; i++) {
            double t = (double) i / (per - 1) * 2.0 - 1.0;
            out.add(new double[]{t, 0, 0});
            out.add(new double[]{0, t, 0});
        }
        return out;
    }

    public static List<double[]> xCross(int count) {
        List<double[]> out = new ArrayList<>(count);
        int per = Math.max(2, count / 2);
        for (int i = 0; i < per; i++) {
            double t = (double) i / (per - 1) * 2.0 - 1.0;
            double k = 0.7071;
            out.add(new double[]{t * k, t * k, 0});
            out.add(new double[]{-t * k, t * k, 0});
        }
        return out;
    }

    public static List<double[]> snowflake(int count) {
        List<double[]> out = new ArrayList<>(count);
        int arms = 6;
        int perArm = Math.max(3, count / arms);
        for (int arm = 0; arm < arms; arm++) {
            double base = arm * TAU / arms;
            for (int i = 0; i < perArm; i++) {
                double t = (double) i / (perArm - 1);
                out.add(new double[]{Math.cos(base) * t, Math.sin(base) * t, 0});
            }
            for (double at : new double[]{0.45, 0.72}) {
                double cu = Math.cos(base) * at;
                double cv = Math.sin(base) * at;
                double len = 0.28;
                for (int side = -1; side <= 1; side += 2) {
                    double ba = base + side * Math.PI / 3.0;
                    int n = Math.max(2, perArm / 8);
                    for (int j = 0; j < n; j++) {
                        double f = (double) j / n;
                        out.add(new double[]{cu + Math.cos(ba) * len * f, cv + Math.sin(ba) * len * f, 0});
                    }
                }
            }
        }
        return out;
    }

    public static List<double[]> smiley(int count) {
        List<double[]> out = new ArrayList<>(count);
        int outline = (int) (count * 0.55);
        for (int i = 0; i < outline; i++) {
            double a = (double) i / outline * TAU;
            out.add(new double[]{Math.cos(a), Math.sin(a), 0});
        }
        int eye = Math.max(2, count / 20);
        for (int i = 0; i < eye; i++) {
            double a = (double) i / eye * TAU;
            out.add(new double[]{-0.36 + Math.cos(a) * 0.10, 0.28 + Math.sin(a) * 0.12, 0});
            out.add(new double[]{0.36 + Math.cos(a) * 0.10, 0.28 + Math.sin(a) * 0.12, 0});
        }
        int mouth = Math.max(4, count - outline - eye * 2);
        for (int i = 0; i < mouth; i++) {
            double t = (double) i / mouth;
            double a = Math.PI * (0.15 + 0.70 * t);
            out.add(new double[]{Math.cos(a) * 0.55, -0.20 - Math.sin(a) * 0.35, 0});
        }
        return out;
    }

    public static List<double[]> butterfly(int count) {
        List<double[]> out = new ArrayList<>(count);
        int body = Math.max(3, count / 8);
        int wing = Math.max(4, (count - body) / 4);
        for (int i = 0; i < body; i++) {
            double t = (double) i / (body - 1) * 2.0 - 1.0;
            out.add(new double[]{0, t * 0.55, 0});
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int lobe = 0; lobe < 2; lobe++) {
                double rx = lobe == 0 ? 0.55 : 0.40;
                double ry = lobe == 0 ? 0.42 : 0.28;
                double cy = lobe == 0 ? 0.18 : -0.32;
                for (int i = 0; i < wing; i++) {
                    double a = (double) i / wing * TAU;
                    out.add(new double[]{side * (0.20 + Math.cos(a) * rx), cy + Math.sin(a) * ry, 0});
                }
            }
        }
        return out;
    }

    public static List<double[]> rose(int count) {
        List<double[]> out = new ArrayList<>(count);
        int rings = 3;
        int perRing = Math.max(6, count / rings);
        for (int ring = 0; ring < rings; ring++) {
            double radius = 0.38 + ring * 0.31;
            double petals = 3.0 + ring;
            for (int i = 0; i < perRing; i++) {
                double t = (double) i / perRing;
                double a = t * TAU + ring * 0.5;
                double r = radius * (0.92 + 0.08 * Math.sin(a * petals * 2.0));
                out.add(new double[]{Math.cos(a) * r, Math.sin(a) * r, 0});
            }
        }
        return out;
    }

    public static List<double[]> lotus(int count) {
        List<double[]> out = new ArrayList<>(count);
        int petals = 8;
        int perPetal = Math.max(3, count / (petals * 2));
        for (int layer = 0; layer < 2; layer++) {
            for (int p = 0; p < petals; p++) {
                double a = (double) p / petals * TAU + layer * 0.4;
                for (int i = 0; i < perPetal; i++) {
                    double t = (double) i / perPetal;
                    double r = 0.25 + t * (0.55 + 0.25 * layer);
                    double y = t * (0.35 + 0.25 * layer);
                    out.add(new double[]{Math.cos(a) * r, y, Math.sin(a) * r * 0.55});
                }
            }
        }
        return out;
    }

    public static List<double[]> cubeEdges(int count) {
        List<double[]> out = new ArrayList<>(count);
        int[][] corners = {
                {-1, -1, -1}, {1, -1, -1}, {1, 1, -1}, {-1, 1, -1},
                {-1, -1, 1}, {1, -1, 1}, {1, 1, 1}, {-1, 1, 1}
        };
        int[][] edges = {
                {0, 1}, {1, 2}, {2, 3}, {3, 0},
                {4, 5}, {5, 6}, {6, 7}, {7, 4},
                {0, 4}, {1, 5}, {2, 6}, {3, 7}
        };
        int per = Math.max(2, count / edges.length);
        double h = 0.9;
        for (int[] edge : edges) {
            for (int i = 0; i < per; i++) {
                double t = (double) i / per;
                out.add(new double[]{
                        lerp(corners[edge[0]][0], corners[edge[1]][0], t) * h,
                        lerp(corners[edge[0]][1], corners[edge[1]][1], t) * h,
                        lerp(corners[edge[0]][2], corners[edge[1]][2], t) * h});
            }
        }
        return out;
    }

    public static List<double[]> galaxy(int count, int arms, Random random) {
        List<double[]> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int arm = i % arms;
            double t = (double) i / count;
            double r = Math.sqrt(t);
            double a = arm * TAU / arms + t * Math.PI * 3.2 + random.nextGaussian() * 0.06;
            out.add(new double[]{Math.cos(a) * r, random.nextGaussian() * 0.05, Math.sin(a) * r});
        }
        return out;
    }

    public static List<double[]> spiral2D(int count, double turns) {
        List<double[]> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double t = (double) i / count;
            double a = t * TAU * turns;
            double r = 0.15 + 0.85 * t;
            out.add(new double[]{Math.cos(a) * r, Math.sin(a) * r, 0});
        }
        return out;
    }

    public static List<double[]> fan(int count, double spreadDeg, int rays) {
        List<double[]> out = new ArrayList<>(count);
        int perRay = Math.max(2, count / rays);
        double half = Math.toRadians(spreadDeg * 0.5);
        for (int ray = 0; ray < rays; ray++) {
            double t = rays == 1 ? 0.5 : (double) ray / (rays - 1);
            double a = Math.PI / 2.0 + (t * 2.0 - 1.0) * half;
            for (int i = 0; i < perRay; i++) {
                double r = 0.25 + 0.75 * (double) i / perRay;
                out.add(new double[]{Math.cos(a) * r, Math.sin(a) * r, (i % 3 - 1) * 0.05});
            }
        }
        return out;
    }

    public static List<double[]> peacock(int count) {
        List<double[]> out = new ArrayList<>(count);
        int arcs = 5;
        int perArc = Math.max(6, count / arcs);
        for (int arc = 0; arc < arcs; arc++) {
            double radius = 0.45 + 0.14 * arc;
            for (int i = 0; i < perArc; i++) {
                double t = (double) i / perArc;
                double a = Math.PI * (0.12 + 0.76 * t);
                out.add(new double[]{Math.cos(a) * radius, Math.sin(a) * radius, (arc - 2) * 0.04});
            }
        }
        return out;
    }

    public static List<double[]> wave(int count) {
        List<double[]> out = new ArrayList<>(count);
        int lines = 3;
        int perLine = Math.max(4, count / lines);
        for (int line = 0; line < lines; line++) {
            double depth = (line - 1) * 0.10;
            for (int i = 0; i < perLine; i++) {
                double t = (double) i / perLine;
                double u = -1.0 + 2.0 * t;
                double y = Math.sin(u * Math.PI * 2.0) * 0.42;
                out.add(new double[]{u, y, depth});
            }
        }
        return out;
    }

    public static List<double[]> pinwheel(int count) {
        List<double[]> out = new ArrayList<>(count);
        int arms = 4;
        int perArm = Math.max(3, count / arms);
        for (int arm = 0; arm < arms; arm++) {
            double base = arm * TAU / arms;
            for (int i = 0; i < perArm; i++) {
                double t = (double) i / perArm;
                double a = base + t * Math.PI * 0.8;
                double r = 0.2 + 0.8 * t;
                out.add(new double[]{Math.cos(a) * r, Math.sin(a) * r, 0});
            }
        }
        return out;
    }

    public static List<double[]> tornado(int count) {
        List<double[]> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double t = (double) i / count;
            double a = t * TAU * 5.0;
            double r = 0.15 + 0.85 * t;
            out.add(new double[]{Math.cos(a) * r, (t - 0.5) * 1.6, Math.sin(a) * r});
        }
        return out;
    }

    public static List<double[]> line(int count, double du, double dv, double dw, double spread) {
        return line(count, du, dv, dw, spread, java.util.concurrent.ThreadLocalRandom.current());
    }

    static List<double[]> line(int count, double du, double dv, double dw, double spread, Random random) {
        List<double[]> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double t = (double) i / Math.max(1, count - 1);
            out.add(new double[]{du * t + (random.nextDouble() - 0.5) * spread,
                    dv * t + (random.nextDouble() - 0.5) * spread,
                    dw * t + (random.nextDouble() - 0.5) * spread});
        }
        return out;
    }


    /** Diamond outline (|x|+|y| = 1) in the local XY plane. */
    public static List<double[]> diamond(int count) {
        List<double[]> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double t = (double) i / count * 4.0;
            int side = (int) t;
            double f = t - side;
            double x;
            double y;
            switch (side) {
                case 0 -> { x = f; y = 1.0 - f; }
                case 1 -> { x = 1.0 - f; y = -f; }
                case 2 -> { x = -f; y = -1.0 + f; }
                default -> { x = -1.0 + f; y = f; }
            }
            out.add(new double[]{x, y, 0.0});
        }
        return out;
    }

    /** Equilateral triangle outline. */
    public static List<double[]> triangle(int count) {
        List<double[]> out = new ArrayList<>(count);
        double[] a = {0.0, 1.05};
        double[] b = {-0.95, -0.55};
        double[] c = {0.95, -0.55};
        for (int i = 0; i < count; i++) {
            double t = (double) i / count * 3.0;
            int side = (int) t;
            double f = t - side;
            double[] p1 = side == 0 ? a : (side == 1 ? b : c);
            double[] p2 = side == 0 ? b : (side == 1 ? c : a);
            out.add(new double[]{p1[0] + (p2[0] - p1[0]) * f, p1[1] + (p2[1] - p1[1]) * f, 0.0});
        }
        return out;
    }

    /** Simple music note (head + stem + flag). */
    public static List<double[]> note(int count) {
        List<double[]> out = new ArrayList<>(count);
        int head = (int) (count * 0.42);
        for (int i = 0; i < head; i++) {
            double a = (double) i / head * TAU;
            out.add(new double[]{-0.32 + Math.cos(a) * 0.30, -0.55 + Math.sin(a) * 0.22, 0.0});
        }
        int stem = (int) (count * 0.36);
        for (int i = 0; i < stem; i++) {
            double t = (double) i / stem;
            out.add(new double[]{0.02, -0.45 + t * 1.15, 0.0});
        }
        int flag = count - head - stem;
        for (int i = 0; i < flag; i++) {
            double t = (double) i / Math.max(1, flag - 1);
            out.add(new double[]{0.02 + Math.sin(t * Math.PI) * 0.65, 0.55 + t * 0.35, 0.0});
        }
        return out;
    }

    /** Irregular ghost-like blob outline. */
    public static List<double[]> ghost(int count, Random random) {
        List<double[]> out = new ArrayList<>(count);
        double phase = random.nextDouble() * TAU;
        for (int i = 0; i < count; i++) {
            double a = (double) i / count * TAU;
            double wobble = 1.0 + 0.12 * Math.sin(a * 5.0 + phase) + 0.06 * Math.sin(a * 9.0 - phase);
            double r = 0.78 * wobble;
            out.add(new double[]{Math.cos(a) * r, Math.sin(a) * r * 1.05, 0.0});
        }
        return out;
    }

    /** Parachute: canopy arc plus suspension lines. */
    public static List<double[]> parachute(int count) {
        List<double[]> out = new ArrayList<>(count);
        int canopy = (int) (count * 0.6);
        for (int i = 0; i < canopy; i++) {
            double a = Math.PI * (double) i / Math.max(1, canopy - 1);
            out.add(new double[]{Math.cos(a) * 0.9, 0.35 + Math.sin(a) * 0.7, 0.0});
        }
        int lines = count - canopy;
        for (int i = 0; i < lines; i++) {
            double t = (double) i / Math.max(1, lines - 1);
            double x = -0.9 + t * 1.8;
            double y = 0.35 + Math.sin(Math.PI * (0.5 + x / 1.8)) * 0.7;
            out.add(new double[]{x * 0.35 + (x - x * 0.35) * (1.0 - t), y * (1.0 - t) - 0.5 * t, 0.0});
        }
        return out;
    }

    /** Several wavy vertical strands, like a silver serpent shell. */
    public static List<double[]> serpent(int count) {
        List<double[]> out = new ArrayList<>(count);
        int strands = 7;
        int per = Math.max(1, count / strands);
        for (int s = 0; s < strands; s++) {
            double base = (double) s / strands * TAU;
            for (int i = 0; i < per; i++) {
                double t = (double) i / per;
                double r = t * 0.9;
                double a = base + Math.sin(t * 8.0) * 0.5;
                out.add(new double[]{Math.cos(a) * r, t * 1.1 - 0.4, Math.sin(a) * r});
            }
        }
        return out;
    }

    /** Drooping horsetail arcs. */
    public static List<double[]> horsetail(int count) {
        List<double[]> out = new ArrayList<>(count);
        int arcs = 9;
        int per = Math.max(1, count / arcs);
        for (int a = 0; a < arcs; a++) {
            double ang = (double) a / arcs * TAU;
            for (int i = 0; i < per; i++) {
                double t = (double) i / per;
                double x = Math.cos(ang) * (0.35 + t * 0.65);
                double y = Math.sin(ang) * (0.35 + t * 0.65) - t * t * 0.55;
                out.add(new double[]{x, y, 0.0});
            }
        }
        return out;
    }

    /** A loose school of fish, each a short curved tail. */
    public static List<double[]> fishSwarm(int count, Random random) {
        List<double[]> out = new ArrayList<>(count);
        int fish = 12;
        int per = Math.max(1, count / fish);
        for (int f = 0; f < fish; f++) {
            double cx = (random.nextDouble() - 0.5) * 1.3;
            double cy = (random.nextDouble() - 0.5) * 1.0;
            double dir = random.nextDouble() * TAU;
            for (int i = 0; i < per; i++) {
                double t = (double) i / per;
                double bend = Math.sin(t * Math.PI) * 0.18;
                out.add(new double[]{cx + Math.cos(dir) * t * 0.35 - Math.sin(dir) * bend,
                        cy + Math.sin(dir) * t * 0.35 + Math.cos(dir) * bend, 0.0});
            }
        }
        return out;
    }

    /** Ground mine: a low upward fan of stars. */
    public static List<double[]> mine(int count, Random random) {
        List<double[]> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double a = random.nextDouble() * TAU;
            double up = 0.18 + random.nextDouble() * 0.55;
            double r = 0.25 + random.nextDouble() * 0.75;
            out.add(new double[]{Math.cos(a) * r, up, Math.sin(a) * r});
        }
        return out;
    }

    public static List<double[]> jellyfishCap(int count, Random random) {
        List<double[]> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double y = random.nextDouble();
            double ring = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double a = random.nextDouble() * TAU;
            out.add(new double[]{Math.cos(a) * ring, y * 0.55 + 0.15, Math.sin(a) * ring});
        }
        return out;
    }

    public static List<double[]> jellyTendrils(int count, int strands, Random random) {
        List<double[]> out = new ArrayList<>(count);
        int per = Math.max(3, count / strands);
        for (int s = 0; s < strands; s++) {
            double a = (double) s / strands * TAU;
            double cu = Math.cos(a) * 0.75;
            double cv = Math.sin(a) * 0.75;
            for (int i = 0; i < per; i++) {
                double t = (double) i / per;
                out.add(new double[]{cu * (1.0 - 0.15 * t), 0.05 - t * 1.1, cv * (1.0 - 0.15 * t)});
            }
        }
        return out;
    }

    public static List<double[]> palmArms(int count, int arms) {
        List<double[]> out = new ArrayList<>(count);
        int per = Math.max(3, count / arms);
        for (int arm = 0; arm < arms; arm++) {
            double a = (double) arm / arms * TAU;
            for (int i = 0; i < per; i++) {
                double t = (double) i / per;
                double r = Math.sin(t * Math.PI * 0.5) * 0.95;
                double y = 1.0 - t * 0.35 + Math.sin(t * Math.PI) * 0.35;
                out.add(new double[]{Math.cos(a) * r, y, Math.sin(a) * r});
            }
        }
        return out;
    }

    public static List<double[]> waterfall(int count, Random random) {
        List<double[]> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double r = Math.sqrt(random.nextDouble()) * 0.55;
            double a = random.nextDouble() * TAU;
            out.add(new double[]{Math.cos(a) * r, 2.2 + random.nextDouble() * 0.4, Math.sin(a) * r});
        }
        return out;
    }

    public static List<double[]> volcano(int count, Random random) {
        List<double[]> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double t = Math.sqrt(random.nextDouble());
            double a = random.nextDouble() * TAU;
            double r = (1.0 - t) * 0.75;
            out.add(new double[]{Math.cos(a) * r, -0.15 + t * 1.1, Math.sin(a) * r});
        }
        return out;
    }

    public static List<double[]> fountain(int count, Random random) {
        List<double[]> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double y = random.nextDouble();
            double ring = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double a = random.nextDouble() * TAU;
            out.add(new double[]{Math.cos(a) * ring * 0.7, y * 1.05, Math.sin(a) * ring * 0.7});
        }
        return out;
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
