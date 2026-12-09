// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Generates the particle positions for every built-in preset.
 *
 * <p>All coordinates are relative to the layer center; the runner offsets them by the
 * scene origin plus the layer offset.</p>
 */
public final class ShapeGen {
    private static final double TAU = Math.PI * 2.0;
    private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));

    private ShapeGen() {
    }

    public static List<Seed> generate(Layer layer, Random random) {
        int count = Math.max(1, Math.min(4000, layer.count));
        double radius = layer.scale;
        List<Seed> out = new ArrayList<>(count);
        switch (layer.preset) {
            case SPHERE -> sphere(layer, radius, count, out, random);
            case RING -> ring(layer, radius, count, out, random);
            case HELIX -> helix(layer, radius, count, out, random);
            case HEART -> heart(layer, radius, count, out, random);
            case STAR -> star(layer, radius, count, out, random);
            case GALAXY -> galaxy(layer, radius, count, out, random);
            case FIREWORK -> firework(layer, radius, count, out, random);
            case SNOWFLAKE -> snowflake(layer, radius, count, out, random);
            case DNA -> dna(layer, radius, count, out, random);
            case CUBE -> cube(layer, radius, count, out, random);
            case WAVE -> wave(layer, radius, count, out, random);
            case TORNADO -> tornado(layer, radius, count, out, random);
            case VORTEX -> vortex(layer, radius, count, out, random);
            case ORBIT -> orbit(layer, radius, count, out, random);
            default -> sphere(layer, radius, count, out, random);
        }
        if (out.size() > count) {
            return out.subList(0, count);
        }
        return out;
    }

    private static void sphere(Layer layer, double radius, int count, List<Seed> out, Random random) {
        for (int i = 0; i < count; i++) {
            double y = 1.0 - 2.0 * (i + 0.5) / count;
            double ring = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double theta = GOLDEN_ANGLE * i;
            double x = Math.cos(theta) * ring;
            double z = Math.sin(theta) * ring;
            out.add(seed(layer, x * radius, y * radius, z * radius, (i + 0.5) / count, random));
        }
    }

    private static void ring(Layer layer, double radius, int count, List<Seed> out, Random random) {
        double thickness = layer.thickness * Math.max(0.15, radius * 0.16);
        for (int i = 0; i < count; i++) {
            double t = (double) i / count;
            double a = t * TAU;
            double wobble = (random.nextDouble() - 0.5) * thickness;
            double r = radius + wobble;
            out.add(seed(layer, Math.cos(a) * r, (random.nextDouble() - 0.5) * thickness * 0.5, Math.sin(a) * r, t, random));
        }
    }

    private static void helix(Layer layer, double radius, int count, List<Seed> out, Random random) {
        int perStrand = count / 2;
        double turns = 3.0;
        double height = radius * 2.6;
        for (int i = 0; i < perStrand; i++) {
            double t = (double) i / Math.max(1, perStrand - 1);
            double a = t * TAU * turns;
            double y = (t - 0.5) * height;
            double r = radius * 0.55;
            out.add(seed(layer, Math.cos(a) * r, y, Math.sin(a) * r, t, random));
            out.add(seed(layer, -Math.cos(a) * r, y, -Math.sin(a) * r, 1.0 - t, random));
        }
    }

    private static void heart(Layer layer, double radius, int count, List<Seed> out, Random random) {
        double k = radius / 17.0;
        double depth = Math.max(0.05, radius * 0.12 * (0.4 + layer.thickness));
        for (int i = 0; i < count; i++) {
            double t = (double) i / count * TAU;
            double hx = 16.0 * Math.pow(Math.sin(t), 3);
            double hy = 13.0 * Math.cos(t) - 5.0 * Math.cos(2 * t) - 2.0 * Math.cos(3 * t) - Math.cos(4 * t);
            out.add(seed(layer, hx * k, hy * k + radius * 0.10, (random.nextDouble() - 0.5) * depth, (i + 0.5) / count, random));
        }
    }

    private static void star(Layer layer, double radius, int count, List<Seed> out, Random random) {
        int points = 5;
        double inner = radius * (0.38 + 0.12 * layer.thickness);
        for (int i = 0; i < count; i++) {
            double t = (double) i / count;
            double seg = t * points * 2.0;
            int index = (int) Math.floor(seg);
            double frac = seg - index;
            double a0 = Math.PI * index / points - Math.PI / 2.0;
            double a1 = Math.PI * (index + 1) / points - Math.PI / 2.0;
            double r0 = (index % 2 == 0) ? radius : inner;
            double r1 = ((index + 1) % 2 == 0) ? radius : inner;
            double x = lerp(Math.cos(a0) * r0, Math.cos(a1) * r1, frac);
            double y = lerp(Math.sin(a0) * r0, Math.sin(a1) * r1, frac);
            out.add(seed(layer, x, y, (random.nextDouble() - 0.5) * radius * 0.12, t, random));
        }
    }

    private static void galaxy(Layer layer, double radius, int count, List<Seed> out, Random random) {
        int arms = 4;
        for (int i = 0; i < count; i++) {
            int arm = i % arms;
            double t = (double) i / count;
            double r = radius * (0.12 + 0.88 * Math.sqrt(t));
            double a = arm * TAU / arms + t * Math.PI * 4.0 + (random.nextGaussian() * 0.06);
            double h = random.nextGaussian() * radius * 0.06 * (1.0 - t * 0.6);
            out.add(seed(layer, Math.cos(a) * r, h, Math.sin(a) * r, t, random));
        }
    }

    private static void firework(Layer layer, double radius, int count, List<Seed> out, Random random) {
        for (int i = 0; i < count; i++) {
            double u = random.nextDouble() * 2.0 - 1.0;
            double phi = random.nextDouble() * TAU;
            double s = Math.sqrt(Math.max(0.0, 1.0 - u * u));
            double r = radius * (0.25 + 0.75 * Math.cbrt(random.nextDouble()));
            out.add(seed(layer, Math.cos(phi) * s * r, u * r, Math.sin(phi) * s * r, random.nextDouble(), random));
        }
    }

    private static void snowflake(Layer layer, double radius, int count, List<Seed> out, Random random) {
        int arms = 6;
        int perArm = Math.max(1, count / arms);
        for (int arm = 0; arm < arms; arm++) {
            double base = arm * TAU / arms;
            for (int i = 0; i < perArm; i++) {
                double t = (double) i / Math.max(1, perArm - 1);
                double r = radius * t;
                out.add(seed(layer, Math.cos(base) * r, Math.sin(base) * r, (random.nextDouble() - 0.5) * radius * 0.04, t, random));
            }
            // two side branches per arm
            double[] branchAt = {0.45, 0.68, 0.85};
            for (double at : branchAt) {
                double r = radius * at;
                double cx = Math.cos(base) * r;
                double cy = Math.sin(base) * r;
                double len = radius * 0.24 * (1.0 - at * 0.4);
                for (int side = -1; side <= 1; side += 2) {
                    double ba = base + side * Math.PI / 3.0;
                    int n = Math.max(2, perArm / 8);
                    for (int j = 0; j < n; j++) {
                        double f = (double) j / n;
                        out.add(seed(layer, cx + Math.cos(ba) * len * f, cy + Math.sin(ba) * len * f, 0, at, random));
                    }
                }
            }
        }
    }

    private static void dna(Layer layer, double radius, int count, List<Seed> out, Random random) {
        int strand = count / 2;
        double height = radius * 3.0;
        double r = radius * 0.42;
        for (int i = 0; i < strand; i++) {
            double t = (double) i / Math.max(1, strand - 1);
            double a = t * TAU * 4.0;
            double y = (t - 0.5) * height;
            out.add(seed(layer, Math.cos(a) * r, y, Math.sin(a) * r, t, random));
            out.add(seed(layer, -Math.cos(a) * r, y, -Math.sin(a) * r, 1.0 - t, random));
        }
        // rungs
        int rungs = Math.max(1, count / 20);
        for (int i = 0; i < rungs && out.size() < count; i++) {
            double t = (double) i / rungs;
            double a = t * TAU * 4.0;
            double y = (t - 0.5) * height;
            for (int j = 1; j < 4; j++) {
                double f = j / 4.0;
                double x = Math.cos(a) * r * (1 - 2 * f);
                double z = Math.sin(a) * r * (1 - 2 * f);
                out.add(seed(layer, x, y, z, t, random));
            }
        }
    }

    private static void cube(Layer layer, double radius, int count, List<Seed> out, Random random) {
        double h = radius * 0.5;
        int[][] corners = {
            {-1, -1, -1}, {1, -1, -1}, {1, 1, -1}, {-1, 1, -1},
            {-1, -1, 1}, {1, -1, 1}, {1, 1, 1}, {-1, 1, 1}
        };
        int[][] edges = {
            {0, 1}, {1, 2}, {2, 3}, {3, 0},
            {4, 5}, {5, 6}, {6, 7}, {7, 4},
            {0, 4}, {1, 5}, {2, 6}, {3, 7}
        };
        int perEdge = Math.max(1, count / edges.length);
        for (int e = 0; e < edges.length; e++) {
            int[] c0 = corners[edges[e][0]];
            int[] c1 = corners[edges[e][1]];
            for (int i = 0; i < perEdge; i++) {
                double t = (double) i / perEdge;
                double x = lerp(c0[0], c1[0], t) * h;
                double y = lerp(c0[1], c1[1], t) * h;
                double z = lerp(c0[2], c1[2], t) * h;
                out.add(seed(layer, x, y, z, (double) i / Math.max(1, perEdge - 1), random));
            }
        }
    }

    private static void wave(Layer layer, double radius, int count, List<Seed> out, Random random) {
        int side = Math.max(2, (int) Math.ceil(Math.sqrt(count)));
        double step = (2.0 * radius) / (side - 1);
        double amp = radius * (0.10 + 0.25 * layer.thickness);
        for (int ix = 0; ix < side && out.size() < count; ix++) {
            for (int iz = 0; iz < side && out.size() < count; iz++) {
                double x = -radius + ix * step;
                double z = -radius + iz * step;
                double y = Math.sin(ix * 0.55 + iz * 0.4) * amp + Math.cos(iz * 0.3) * amp * 0.5;
                double t = (ix + iz) / (double) (2 * side);
                out.add(seed(layer, x, y, z, t, random));
            }
        }
    }

    private static void tornado(Layer layer, double radius, int count, List<Seed> out, Random random) {
        double height = radius * 3.4;
        for (int i = 0; i < count; i++) {
            double t = (double) i / count;
            double a = t * TAU * 7.0 + random.nextDouble() * 0.3;
            double r = radius * (0.10 + 0.90 * t) * (0.9 + random.nextDouble() * 0.2);
            double y = (t - 0.5) * height;
            out.add(seed(layer, Math.cos(a) * r, y, Math.sin(a) * r, t, random));
        }
    }

    private static void vortex(Layer layer, double radius, int count, List<Seed> out, Random random) {
        for (int i = 0; i < count; i++) {
            double t = (double) i / count;
            double a = t * TAU * 3.0;
            double r = radius * Math.sqrt((i + 0.5) / count);
            double y = (random.nextDouble() - 0.5) * radius * 0.05;
            out.add(seed(layer, Math.cos(a) * r, y, Math.sin(a) * r, t, random));
        }
    }

    private static void orbit(Layer layer, double radius, int count, List<Seed> out, Random random) {
        int rings = 3;
        for (int i = 0; i < count; i++) {
            int ring = i % rings;
            double t = (double) i / count;
            double a = t * TAU + ring * 0.7;
            double r = radius * (0.45 + 0.22 * ring);
            double tilt = Math.toRadians(35.0 * ring);
            double x = Math.cos(a) * r;
            double y = Math.sin(a) * r * Math.sin(tilt);
            double z = Math.sin(a) * r * Math.cos(tilt);
            out.add(seed(layer, x, y, z, t, random));
        }
    }

    private static Seed seed(Layer layer, double x, double y, double z, double t, Random random) {
        double jitter = layer.jitter;
        if (jitter > 0) {
            x += random.nextGaussian() * jitter;
            y += random.nextGaussian() * jitter;
            z += random.nextGaussian() * jitter;
        }
        int color = colorAt(layer, t, random);
        return new Seed(x, y, z,
                ColorUtil.red(color) / 255f,
                ColorUtil.green(color) / 255f,
                ColorUtil.blue(color) / 255f,
                (float) layer.alpha);
    }

    private static int colorAt(Layer layer, double t, Random random) {
        return switch (layer.colorMode) {
            case SOLID -> layer.color1 & 0xFFFFFF;
            case GRADIENT -> ColorUtil.lerp(layer.color1, layer.color2, t);
            case RAINBOW -> ColorUtil.hsv(t * 360.0 + random.nextDouble() * 20.0, 0.85, 1.0);
        };
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
