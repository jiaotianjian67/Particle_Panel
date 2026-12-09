// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Small drawing helpers for the panel. */
public final class Ui {
    public static final int BG_DIM = 0x99000000;
    public static final int PANEL_BG = 0xEE11141C;
    public static final int PANEL_BG2 = 0xF01A1F2B;
    public static final int PANEL_BG3 = 0xFF232A3A;
    public static final int BORDER = 0xFF3A4560;
    public static final int BORDER_LIGHT = 0xFF5E6E96;
    public static final int TEXT = 0xFFE9EDF7;
    public static final int TEXT_DIM = 0xFF98A2BA;
    public static final int ACCENT = 0xFF6FD3FF;
    public static final int ACCENT2 = 0xFFFF8AC8;
    public static final int OK = 0xFF63E39B;
    public static final int WARN = 0xFFFFB35C;
    public static final int ERR = 0xFFFF6B7A;
    public static final int BTN = 0xFF323C54;
    public static final int BTN_HOVER = 0xFF4B5B80;
    public static final int BTN_ACTIVE = 0xFF3F6E8E;

    private Ui() {
    }

    public static boolean hover(int mouseX, int mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    public static void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill) {
        g.fill(x, y, x + w, y + h, fill);
    }

    public static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border) {
        g.fill(x, y, x + w, y + h, border);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    public static void text(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        g.text(font, text, x, y, color, false);
    }

    public static void textShadow(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        g.text(font, text, x, y, color, true);
    }

    public static void text(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int color) {
        g.text(font, text, x, y, color, false);
    }

    /** Truncates a string so it fits into {@code width} pixels. */
    public static String fit(Font font, String text, int width) {
        if (text == null) {
            return "";
        }
        if (font.width(text) <= width) {
            return text;
        }
        String ellipsis = "..";
        int limit = width - font.width(ellipsis);
        if (limit <= 0) {
            return "";
        }
        int lo = 0;
        int hi = text.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (font.width(text.substring(0, mid)) <= limit) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return text.substring(0, lo) + ellipsis;
    }

    public static void button(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, boolean hovered, boolean active) {
        int fill = !active ? 0xFF1A1E28 : (hovered ? BTN_HOVER : BTN);
        frame(g, x, y, w, h, fill, active ? (hovered ? BORDER_LIGHT : BORDER) : 0xFF2A2F3C);
        int color = active ? (hovered ? 0xFFFFFFFF : TEXT) : 0xFF6A7286;
        String fitted = fit(font, label, w - 4);
        text(g, font, fitted, x + (w - font.width(fitted)) / 2, y + (h - font.lineHeight) / 2, color);
    }

    public static void toggle(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, boolean checked, boolean hovered) {
        frame(g, x, y, w, h, checked ? 0xFF1F3A2E : BTN, checked ? OK : BORDER);
        int box = h - 4;
        g.fill(x + 2, y + 2, x + 2 + box, y + 2 + box, checked ? OK : 0xFF232A38);
        text(g, font, label, x + box + 6, y + (h - font.lineHeight) / 2, checked ? 0xFFDFFFEE : TEXT_DIM);
    }

    public static void swatch(GuiGraphicsExtractor g, int x, int y, int w, int h, int rgb, boolean selected) {        g.fill(x, y, x + w, y + h, 0xFF000000 | (rgb & 0xFFFFFF));
        g.fill(x, y, x + w, y + 1, selected ? 0xFFFFFFFF : 0x33000000);
        g.fill(x, y + h - 1, x + w, y + h, selected ? 0xFFFFFFFF : 0x33000000);
        g.fill(x, y, x + 1, y + h, selected ? 0xFFFFFFFF : 0x33000000);
        g.fill(x + w - 1, y, x + w, y + h, selected ? 0xFFFFFFFF : 0x33000000);
    }

    public static String fmt(double value, int decimals) {
        if (decimals <= 0) {
            return Long.toString(Math.round(value));
        }
        String text = String.format(java.util.Locale.ROOT, "%." + decimals + "f", value);
        if (text.contains(".")) {
            text = text.replaceAll("0+$", "");
            if (text.endsWith(".")) {
                text = text.substring(0, text.length() - 1);
            }
        }
        return text;
    }

    /** Linear interpolation between two ARGB colours. */
    public static int lerpColor(int c1, int c2, double t) {
        t = Math.max(0, Math.min(1, t));
        int a = (int) (((c1 >>> 24) & 0xFF) + (((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t);
        int r = (int) (((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * t);
        int g = (int) (((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * t);
        int b = (int) ((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
