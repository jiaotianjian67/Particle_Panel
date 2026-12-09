// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.Locale;

/** Small color helpers used by the preset generators. */
public final class ColorUtil {
    private ColorUtil() {
    }

    public static int rgb(int r, int g, int b) {
        return ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    public static int red(int rgb) {
        return (rgb >> 16) & 0xFF;
    }

    public static int green(int rgb) {
        return (rgb >> 8) & 0xFF;
    }

    public static int blue(int rgb) {
        return rgb & 0xFF;
    }

    public static int lerp(int c1, int c2, double t) {
        t = clamp01(t);
        int r = (int) Math.round(red(c1) + (red(c2) - red(c1)) * t);
        int g = (int) Math.round(green(c1) + (green(c2) - green(c1)) * t);
        int b = (int) Math.round(blue(c1) + (blue(c2) - blue(c1)) * t);
        return rgb(r, g, b);
    }

    /** HSV (h in degrees, s/v in 0..1) to packed RGB. */
    public static int hsv(double h, double s, double v) {
        h = ((h % 360.0) + 360.0) % 360.0;
        double c = v * s;
        double hp = h / 60.0;
        double x = c * (1 - Math.abs(hp % 2 - 1));
        double r;
        double g;
        double b;
        if (hp < 1) {
            r = c;
            g = x;
            b = 0;
        } else if (hp < 2) {
            r = x;
            g = c;
            b = 0;
        } else if (hp < 3) {
            r = 0;
            g = c;
            b = x;
        } else if (hp < 4) {
            r = 0;
            g = x;
            b = c;
        } else if (hp < 5) {
            r = x;
            g = 0;
            b = c;
        } else {
            r = c;
            g = 0;
            b = x;
        }
        double m = v - c;
        return rgb((int) Math.round((r + m) * 255), (int) Math.round((g + m) * 255), (int) Math.round((b + m) * 255));
    }

    public static double clamp01(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    /** Raises a colour to full brightness and blends a little white, so shells pop. */
    public static int vivid(int rgb, double whiteMix) {
        int r = red(rgb);
        int g = green(rgb);
        int b = blue(rgb);
        int max = Math.max(r, Math.max(g, b));
        if (max <= 0) {
            return rgb(255, 255, 255);
        }
        double gain = 255.0 / max;
        r = (int) Math.min(255, Math.round(r * gain));
        g = (int) Math.min(255, Math.round(g * gain));
        b = (int) Math.min(255, Math.round(b * gain));
        double mix = Math.max(0, Math.min(1, whiteMix));
        r = (int) Math.round(r + (255 - r) * mix);
        g = (int) Math.round(g + (255 - g) * mix);
        b = (int) Math.round(b + (255 - b) * mix);
        return rgb(r, g, b);
    }

    public static int clampRgb(int value) {
        return value & 0xFFFFFF;
    }

    public static String hex(int rgb) {
        return String.format(Locale.ROOT, "%06X", rgb & 0xFFFFFF);
    }

    /** Parse "RRGGBB" or "#RRGGBB", returns -1 when invalid. */
    public static int parseHex(String text) {
        if (text == null) {
            return -1;
        }
        String cleaned = text.trim();
        if (cleaned.startsWith("#")) {
            cleaned = cleaned.substring(1);
        }
        if (cleaned.length() != 6) {
            return -1;
        }
        try {
            return Integer.parseInt(cleaned, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
