// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Small drawing helpers and theme-aware primitives for the Axiom-style workspace. */
public final class Ui {
    public static final int BG_DIM = 0x99000000;
    public static final int PANEL_BG = 0xEA0E1015;
    public static final int PANEL_BG2 = 0xEA14171F;
    public static final int PANEL_BG3 = 0xFF1A1E28;
    public static final int BORDER = 0xFF262C38;
    public static final int BORDER_LIGHT = 0xFF42506A;
    public static final int TEXT = 0xFFE6EBF5;
    public static final int TEXT_DIM = 0xFF8C96AA;
    public static final int ACCENT = 0xFF3A6FA8;
    public static final int ACCENT2 = 0xFF5D8FCA;
    public static final int OK = 0xFF62C28E;
    public static final int WARN = 0xFFE0AE5C;
    public static final int ERR = 0xFFD96B78;
    public static final int BTN = 0xFF1D222D;
    public static final int BTN_HOVER = 0xFF2C3B54;
    public static final int BTN_ACTIVE = 0xFF244A78;

    private Ui() {
    }

    public static UiThemeConfig theme() {
        return UiThemeConfig.get();
    }

    public static boolean hover(int mouseX, int mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    public static void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill) {
        if (w > 0 && h > 0) {
            g.fill(x, y, x + w, y + h, fill);
        }
    }

    /** Crisp scanline-clipped rounded rectangle fill. */
    public static void roundedFill(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int argb) {
        if (w <= 0 || h <= 0) {
            return;
        }
        int r = Math.min(radius, Math.min(w, h) / 2);
        if (r <= 0) {
            g.fill(x, y, x + w, y + h, argb);
            return;
        }
        if (h > r * 2) {
            g.fill(x, y + r, x + w, y + h - r, argb);
        }
        for (int row = 0; row < r; row++) {
            double dy = r - 0.5 - row;
            int inset = r - (int) Math.floor(Math.sqrt(Math.max(0.0, r * r - dy * dy)) + 0.25);
            inset = Math.max(0, Math.min(r, inset));
            g.fill(x + inset, y + row, x + w - inset, y + row + 1, argb);
            g.fill(x + inset, y + h - 1 - row, x + w - inset, y + h - row, argb);
        }
    }

    public static void roundedFrame(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int fill, int border) {
        if (w <= 0 || h <= 0) {
            return;
        }
        int r = Math.min(radius, Math.min(w, h) / 2);
        if ((border >>> 24) > 0 && w >= 2 && h >= 2) {
            roundedFill(g, x, y, w, h, r, border);
            roundedFill(g, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), fill);
        } else {
            roundedFill(g, x, y, w, h, r, fill);
        }
    }

    public static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border) {
        roundedFrame(g, x, y, w, h, Math.min(4, theme().radius()), fill, border);
    }

    /**
     * Draws a dock panel matching the active style: Axiom flat crisp frame, VS top indicator strip,
     * VS Code optional activity stripe, Google tonal card, or Windows Tile accent border.
     */
    public static void dockPanel(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean isLeftDock) {
        UiThemeConfig cfg = theme();
        UiThemePreset preset = cfg.active();
        UiThemeConfig.StyleSettings s = cfg.current();
        int r = preset == UiThemePreset.GOOGLE || preset == UiThemePreset.VSCODE ? cfg.radius() : Math.min(2, cfg.radius());
        int border = cfg.border();
        roundedFrame(g, x, y, w, h, r, cfg.panelBg(), border);
        if (preset == UiThemePreset.VS && s.vsBevelDivider && w > 4 && h > 4) {
            g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x22FFFFFF);
            g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x33000000);
        }
        if (preset == UiThemePreset.VS && s.vsTabTopBar && w > 4) {
            int stripeCol = s.vsDebugPurple ? cfg.accent2() : cfg.accent();
            g.fill(x + 1, y + 1, x + w - 1, y + 2, stripeCol);
        }
        if (preset == UiThemePreset.VSCODE && s.vscodeActivityStripe && isLeftDock && h > 4) {
            g.fill(x, y + 1, x + 2, y + h - 1, cfg.accent());
        }
        if (preset == UiThemePreset.WINDOWS_TILE && s.tileAccentStripe && h > 6) {
            g.fill(x + 1, y + 2, x + 2, y + h - 2, cfg.accent());
        }
    }

    /**
     * Draws an Axiom-style ImGui header strip (`▼ Title`) or equivalent style header for a dock/section.
     */
    public static void dockHeader(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String title, boolean active) {
        UiThemeConfig cfg = theme();
        UiThemePreset preset = cfg.active();
        UiThemeConfig.StyleSettings s = cfg.current();
        int bg = cfg.headerBg(active);
        int r = preset == UiThemePreset.GOOGLE ? Math.min(cfg.radius(), h / 2) : Math.min(2, cfg.radius());
        roundedFill(g, x, y, w, h, r, bg);
        if (preset == UiThemePreset.VS && s.vsTabTopBar) {
            g.fill(x, y, x + w, y + 1, s.vsDebugPurple ? cfg.accent2() : cfg.accent());
        } else if (preset == UiThemePreset.WINDOWS_TILE && s.tileAccentStripe) {
            g.fill(x, y + 1, x + 2, y + h - 1, cfg.accent2());
        }
        boolean arrow = preset == UiThemePreset.AXIOM ? s.axiomDisclosureArrows : (preset == UiThemePreset.VS || preset == UiThemePreset.VSCODE);
        int tx = x + (preset == UiThemePreset.WINDOWS_TILE && s.tileAccentStripe ? 5 : 4);
        if (arrow) {
            drawDownTriangle(g, tx, y + Math.max(1, (h - 3) / 2), 0xFFD9E4F5);
            tx += 7;
        }
        text(g, font, fit(font, title, w - (tx - x) - 4), tx, y + Math.max(1, (h - lineHeight(font)) / 2), 0xFFF2F6FF);
    }

    /** Draws an inline sub-section header (e.g. inside the inspector). */
    public static void sectionHeader(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String title) {
        UiThemeConfig cfg = theme();
        UiThemePreset preset = cfg.active();
        UiThemeConfig.StyleSettings s = cfg.current();
        if (preset == UiThemePreset.AXIOM && s.axiomBlueHeaders) {
            g.fill(x, y, x + w, y + h, cfg.headerBg(false));
            int tx = x + 3;
            if (s.axiomDisclosureArrows) {
                drawDownTriangle(g, tx, y + Math.max(1, (h - 3) / 2), 0xFFD2E0F2);
                tx += 7;
            }
            text(g, font, fit(font, title, w - (tx - x) - 3), tx, y + Math.max(0, (h - lineHeight(font)) / 2), 0xFFEAF2FF);
            return;
        }
        g.fill(x, y + h - 1, x + w, y + h, cfg.border());
        text(g, font, fit(font, title, w - 4), x + 2, y + Math.max(0, (h - lineHeight(font)) / 2), cfg.accent2());
    }

    private static void drawDownTriangle(GuiGraphicsExtractor g, int x, int y, int argb) {
        g.fill(x, y, x + 5, y + 1, argb);
        g.fill(x + 1, y + 1, x + 4, y + 2, argb);
        g.fill(x + 2, y + 2, x + 3, y + 3, argb);
    }

    public static int textWidth(Font font, String text) {
        return SystemFontRenderer.width(font, text);
    }

    public static int lineHeight(Font font) {
        return SystemFontRenderer.lineHeight(font);
    }

    public static void text(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        SystemFontRenderer.draw(g, font, text, x, y, color, false);
    }

    public static void textShadow(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        SystemFontRenderer.draw(g, font, text, x, y, color, true);
    }

    public static void text(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int color) {
        if (text != null) {
            SystemFontRenderer.draw(g, font, text.getString(), x, y, color, false);
        }
    }

    /** Truncates a string so it fits into {@code width} pixels. */
    public static String fit(Font font, String text, int width) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (text.length() == 1 || textWidth(font, text) <= width) {
            return text;
        }
        String ellipsis = "..";
        int limit = width - textWidth(font, ellipsis);
        if (limit <= 0) {
            return "";
        }
        int lo = 0;
        int hi = text.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (textWidth(font, text.substring(0, mid)) <= limit) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return text.substring(0, lo) + ellipsis;
    }

    public static void button(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, boolean hovered, boolean enabled) {
        button(g, font, x, y, w, h, label, hovered, enabled, false);
    }

    public static void button(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label,
            boolean hovered, boolean enabled, boolean selected) {
        UiThemeConfig cfg = theme();
        UiThemePreset preset = cfg.active();
        UiThemeConfig.StyleSettings s = cfg.current();
        int r = cfg.buttonRadius(h);
        int fill = selected ? cfg.btnActiveFill() : cfg.btnFill(hovered, enabled);
        int border;
        if (!enabled) {
            border = (0x66 << 24) | (preset.borderRgb & 0xFFFFFF);
        } else if (selected) {
            border = cfg.accent();
        } else if (hovered && ((preset == UiThemePreset.VSCODE && s.vscodeFocusRing)
                || (preset == UiThemePreset.WINDOWS_TILE && s.tileRevealBorder))) {
            border = cfg.borderHover();
        } else if (preset == UiThemePreset.GOOGLE && s.googleBorderlessTonal && !hovered) {
            border = 0;
        } else {
            border = hovered ? cfg.borderHover() : cfg.border();
        }
        roundedFrame(g, x, y, w, h, r, fill, border);
        if (enabled && preset == UiThemePreset.WINDOWS_TILE && s.tileAccentStripe && selected && h >= 6) {
            g.fill(x + 1, y + 2, x + 2, y + h - 2, cfg.accent2());
        }
        int color = !enabled ? 0xFF626A7B : (selected || hovered ? 0xFFFFFFFF : cfg.text());
        String fitted = fit(font, label, Math.max(2, w - 2));
        text(g, font, fitted, x + (w - textWidth(font, fitted)) / 2, y + (h - lineHeight(font)) / 2, color);
    }

    public static void toggle(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, boolean checked, boolean hovered) {
        UiThemeConfig cfg = theme();
        int r = cfg.buttonRadius(h);
        int fill = checked ? (UiThemeConfig.mixRgb(cfg.active().baseSurfaceRgb, cfg.current().primaryRgb, 0.35) | (Math.min(255, cfg.alphaByte() + 18) << 24))
                : cfg.btnFill(hovered, true);
        int border = checked ? cfg.accent() : (hovered ? cfg.borderHover() : cfg.border());
        roundedFrame(g, x, y, w, h, r, fill, border);
        int box = Math.max(5, h - 4);
        int by = y + (h - box) / 2;
        g.fill(x + 2, by, x + 2 + box, by + box, checked ? cfg.ok() : cfg.border());
        g.fill(x + 3, by + 1, x + 1 + box, by + box - 1, checked ? 0xFF173221 : cfg.inputBg(false));
        if (checked) {
            g.fill(x + 4, by + 2, x + box, by + box - 2, cfg.ok());
        }
        text(g, font, fit(font, label, w - box - 7), x + box + 5, y + (h - lineHeight(font)) / 2, checked ? 0xFFE9FFF2 : cfg.textDim());
    }

    public static void swatch(GuiGraphicsExtractor g, int x, int y, int w, int h, int rgb, boolean selected) {
        g.fill(x, y, x + w, y + h, 0xFF000000 | (rgb & 0xFFFFFF));
        int b = selected ? 0xFFFFFFFF : 0x55000000;
        g.fill(x, y, x + w, y + 1, b);
        g.fill(x, y + h - 1, x + w, y + h, b);
        g.fill(x, y, x + 1, y + h, b);
        g.fill(x + w - 1, y, x + w, y + h, b);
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
