# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\FireworkShapes.java'
s = io.open(p, encoding='utf-8').read()

shapes = '''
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

'''

idx = s.find('    public static List<double[]> jellyfishCap(')
if idx < 0:
    raise SystemExit('insert anchor missing')
s = s[:idx] + shapes + s[idx:]
io.open(p, 'w', encoding='utf-8').write(s)
print('shapes added')
