// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Small drawing helpers and theme-aware primitives for the Axiom-style workspace. */
public final class Ui {
    public static final int SCROLLBAR_THICKNESS = 5;
    public static final int EDGE_W = 1;
    public static final int EDGE_E = 2;
    public static final int EDGE_N = 4;
    public static final int EDGE_S = 8;
    private static CursorType cursorNwse;
    private static CursorType cursorNesw;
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

    /** Anti-aliased SDF rounded rectangle fill. */
    public static void roundedFill(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int argb) {
        RoundedRectRenderer.drawFill(g, x, y, w, h, radius, argb);
    }

    public static void roundedFrame(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int fill, int border) {
        RoundedRectRenderer.drawFrame(g, x, y, w, h, radius, fill, border);
    }

    public static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border) {
        roundedFrame(g, x, y, w, h, theme().panelRadius(), fill, border);
    }

    /**
     * Draws a dock panel matching the active style: Axiom flat crisp frame, VS top indicator strip,
     * VS Code optional activity stripe, Google tonal card, or Windows Tile accent border.
     */
    public static void dockPanel(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean isLeftDock) {
        UiThemeConfig cfg = theme();
        UiThemePreset preset = cfg.active();
        UiThemeConfig.StyleSettings s = cfg.current();
        int r = cfg.panelRadius();
        int inset = Math.max(1, r / 2);
        int border = cfg.border();
        roundedFrame(g, x, y, w, h, r, cfg.panelBg(), border);
        if (preset == UiThemePreset.VS && s.vsBevelDivider && w > inset * 2 + 2 && h > inset * 2 + 2) {
            g.fill(x + inset, y + 1, x + w - inset, y + 2, 0x22FFFFFF);
            g.fill(x + inset, y + h - 2, x + w - inset, y + h - 1, 0x33000000);
        }
        if (preset == UiThemePreset.VS && s.vsTabTopBar && w > inset * 2 + 2) {
            int stripeCol = s.vsDebugPurple ? cfg.accent2() : cfg.accent();
            g.fill(x + inset, y + 1, x + w - inset, y + 2, stripeCol);
        }
        if (preset == UiThemePreset.VSCODE && s.vscodeActivityStripe && isLeftDock && h > inset * 2 + 2) {
            g.fill(x, y + inset, x + 2, y + h - inset, cfg.accent());
        }
        if (preset == UiThemePreset.WINDOWS_TILE && s.tileAccentStripe && h > inset * 2 + 2) {
            g.fill(x + 1, y + inset, x + 2, y + h - inset, cfg.accent());
        }
    }

    /**
     * Draws an Axiom-style ImGui header strip (`▼ Title`) or equivalent style header for a dock/section.
     */
    public static void dockHeader(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String title, boolean active) {
        dockHeader(g, font, x, y, w, h, title, active, false, false);
    }

    public static void dockHeader(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String title, boolean active, boolean draggableGrip) {
        dockHeader(g, font, x, y, w, h, title, active, draggableGrip, false);
    }

    public static void dockHeader(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String title,
            boolean active, boolean draggableGrip, boolean collapsed) {
        UiThemeConfig cfg = theme();
        UiThemePreset preset = cfg.active();
        UiThemeConfig.StyleSettings s = cfg.current();
        int bg = cfg.headerBg(active);
        int r = Math.min(cfg.topHeaderRadius(), Math.max(0, h / 2));
        if (collapsed) {
            RoundedRectRenderer.drawFill(g, x, y, w, h, r, bg);
        } else {
            RoundedRectRenderer.drawTopRoundedFill(g, x, y, w, h, r, bg);
        }
        int stripeInset = Math.max(0, r / 2);
        if (preset == UiThemePreset.VS && s.vsTabTopBar && w > stripeInset * 2 + 2) {
            g.fill(x + stripeInset, y, x + w - stripeInset, y + 1, s.vsDebugPurple ? cfg.accent2() : cfg.accent());
        } else if (preset == UiThemePreset.WINDOWS_TILE && s.tileAccentStripe && h > 4) {
            g.fill(x, y + Math.max(1, r / 2), x + 2, y + h - 1, cfg.accent2());
        }
        boolean arrow = draggableGrip || (preset == UiThemePreset.AXIOM ? s.axiomDisclosureArrows : (preset == UiThemePreset.VS || preset == UiThemePreset.VSCODE));
        int tx = x + Math.max(4, Math.min(8, r)) + (preset == UiThemePreset.WINDOWS_TILE && s.tileAccentStripe ? 2 : 0);
        if (draggableGrip && w > 28) {
            int gripColor = active ? 0xAAD9E4F5 : 0x77A5B4CC;
            int gy = y + Math.max(2, (h - 5) / 2);
            for (int row = 0; row < 3; row++) {
                g.fill(tx, gy + row * 2, tx + 1, gy + row * 2 + 1, gripColor);
                g.fill(tx + 2, gy + row * 2, tx + 3, gy + row * 2 + 1, gripColor);
            }
            tx += 6;
        }
        if (arrow) {
            float expandT = UiAnimator.smooth("hdr:" + title, collapsed ? 0.0f : 1.0f, 18.0f, collapsed ? 0.0f : 1.0f);
            RoundedRectRenderer.drawDisclosureArrow(g, tx, y + Math.max(1, (h - 7) / 2), 7, expandT, 0xFFD9E4F5);
            tx += 8;
        }
        text(g, font, fit(font, title, w - (tx - x) - 4), tx, y + Math.max(1, (h - lineHeight(font)) / 2), 0xFFF2F6FF);
    }

    /** Draws an inline sub-section header (e.g. inside the inspector). */
    public static void sectionHeader(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String title) {
        sectionHeader(g, font, x, y, w, h, title, 1.0f, false, false);
    }

    public static void sectionHeader(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String title,
            boolean collapsed, boolean hovered, boolean subLevel) {
        sectionHeader(g, font, x, y, w, h, title, collapsed ? 0.0f : 1.0f, hovered, subLevel);
    }

    public static void sectionHeader(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String title,
            float expandT, boolean hovered, boolean subLevel) {
        UiThemeConfig cfg = theme();
        UiThemePreset preset = cfg.active();
        UiThemeConfig.StyleSettings s = cfg.current();
        int sx = subLevel ? x + 5 : x;
        int sw = Math.max(12, subLevel ? w - 5 : w);
        int tx = sx + 3;
        if (preset == UiThemePreset.AXIOM && s.axiomBlueHeaders) {
            int baseBg = subLevel ? Ui.lerpColor(cfg.panelBgElevated(), cfg.headerBg(false), 0.55) : cfg.headerBg(false);
            int bg = hovered ? Ui.lerpColor(baseBg, cfg.accent2(), 0.25) : baseBg;
            int r = cfg.controlRadius(h);
            RoundedRectRenderer.drawFill(g, sx, y, sw, h, r, bg);
            tx = sx + Math.max(2, r / 2 + 1);
            RoundedRectRenderer.drawDisclosureArrow(g, tx, y + Math.max(1, (h - 7) / 2), 7, expandT, 0xFFD2E0F2);
            tx += 8;
            text(g, font, fit(font, title, sw - (tx - sx) - 3), tx, y + Math.max(0, (h - lineHeight(font)) / 2),
                    hovered ? 0xFFFFFFFF : (subLevel ? 0xFFD2DEEF : 0xFFEAF2FF));
            return;
        }
        if (hovered) {
            RoundedRectRenderer.drawFill(g, sx, y, sw, h, cfg.microRadius(h), cfg.rowHoverFill());
        }
        g.fill(sx, y + h - 1, sx + sw, y + h, cfg.border());
        RoundedRectRenderer.drawDisclosureArrow(g, sx + 1, y + Math.max(1, (h - 7) / 2), 7, expandT, cfg.accent2());
        text(g, font, fit(font, title, sw - 12), sx + 10, y + Math.max(0, (h - lineHeight(font)) / 2),
                hovered ? 0xFFFFFFFF : (subLevel ? cfg.text() : cfg.accent2()));
    }

    private static void drawDownTriangle(GuiGraphicsExtractor g, int x, int y, int argb) {
        RoundedRectRenderer.drawDisclosureArrow(g, x - 1, y - 2, 7, 1.0f, argb);
    }

    public static void drawRightTriangle(GuiGraphicsExtractor g, int x, int y, int argb) {
        RoundedRectRenderer.drawDisclosureArrow(g, x - 2, y - 1, 7, 0.0f, argb);
    }

    public static void drawChevron(GuiGraphicsExtractor g, int x, int y, int argb, boolean up) {
        if (up) {
            RoundedRectRenderer.drawUpArrow(g, x - 1, y - 2, 7, argb);
        } else {
            drawDownTriangle(g, x, y, argb);
        }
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

    /** Draws an animated sliding accent indicator (e.g. under active top-bar or theme tabs). */
    public static void slidingIndicator(GuiGraphicsExtractor g, String key, int targetX, int targetW, int y, int h, int color) {
        float ax = UiAnimator.smooth(key + ":x", targetX, 22.0f, targetX);
        float aw = UiAnimator.smooth(key + ":w", targetW, 22.0f, targetW);
        int ix = Math.round(ax);
        int iw = Math.max(2, Math.round(aw));
        RoundedRectRenderer.drawFill(g, ix, y, iw, Math.max(1, h), Math.min(1, h), color);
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
        float hovT = enabled ? UiAnimator.hoverLevel("btn:" + (x / 16) + ":" + (y / 8) + ":" + label, hovered) : 0.0f;
        float pulseT = enabled ? UiAnimator.clickPulseAt(x, y, w, h) : 0.0f;

        int fill;
        if (!enabled) {
            fill = cfg.btnFill(false, false);
        } else if (selected) {
            int baseActive = cfg.btnActiveFill();
            fill = hovT > 0.01f ? lerpColor(baseActive, cfg.accent(), hovT * 0.28) : baseActive;
        } else {
            fill = lerpColor(cfg.btnFill(false, true), cfg.btnFill(true, true), hovT);
        }
        if (pulseT > 0.01f) {
            fill = lerpColor(fill, cfg.accent2(), pulseT * 0.35);
        }

        int baseBorder;
        if (!enabled) {
            baseBorder = (0x66 << 24) | (preset.borderRgb & 0xFFFFFF);
        } else if (selected) {
            baseBorder = cfg.accent();
        } else if (preset == UiThemePreset.GOOGLE && s.googleBorderlessTonal) {
            baseBorder = lerpColor(0x00000000, cfg.borderHover(), hovT);
        } else {
            baseBorder = lerpColor(cfg.border(), cfg.borderHover(), hovT);
        }
        if (pulseT > 0.01f) {
            baseBorder = lerpColor(baseBorder, 0xFFFFFFFF, pulseT * 0.45);
        }

        roundedFrame(g, x, y, w, h, r, fill, baseBorder);
        if (enabled && (hovT > 0.08f || selected) && w > Math.max(6, r * 2 + 2) && h >= 8) {
            int inset = Math.max(1, r / 2 + 1);
            int sheenAlpha = Math.round(0x28 * Math.max(selected ? 0.55f : 0.0f, hovT));
            if (sheenAlpha > 2) {
                g.fill(x + inset, y + 1, x + w - inset, y + 2, (sheenAlpha << 24) | 0xFFFFFF);
            }
        }
        if (enabled && preset == UiThemePreset.WINDOWS_TILE && s.tileAccentStripe && selected && h >= 6) {
            g.fill(x + 1, y + 2, x + 2, y + h - 2, cfg.accent2());
        }
        int idleText = !enabled ? 0xFF626A7B : (selected ? 0xFFFFFFFF : lerpColor(cfg.text(), 0xFFFFFFFF, hovT));
        String fitted = fit(font, label, Math.max(2, w - 2));
        text(g, font, fitted, x + (w - textWidth(font, fitted)) / 2, y + (h - lineHeight(font)) / 2, idleText);
    }

    public static void toggle(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, boolean checked, boolean hovered) {
        UiThemeConfig cfg = theme();
        int r = cfg.buttonRadius(h);
        float hovT = UiAnimator.hoverLevel("tog:" + (x / 16) + ":" + (y / 8) + ":" + label, hovered);
        float chkT = UiAnimator.smooth("chk:" + (x / 16) + ":" + (y / 8) + ":" + label, checked ? 1.0f : 0.0f, 18.0f, checked ? 1.0f : 0.0f);
        int checkedFill = UiThemeConfig.mixRgb(cfg.active().baseSurfaceRgb, cfg.current().primaryRgb, 0.35)
                | (Math.min(255, cfg.alphaByte() + 18) << 24);
        int idleFill = lerpColor(cfg.btnFill(false, true), cfg.btnFill(true, true), hovT);
        int fill = lerpColor(idleFill, checkedFill, chkT);
        int border = lerpColor(lerpColor(cfg.border(), cfg.borderHover(), hovT), cfg.accent(), chkT);
        roundedFrame(g, x, y, w, h, r, fill, border);

        int box = Math.max(5, h - 4);
        int by = y + (h - box) / 2;
        int br = cfg.microRadius(box);
        int boxBorder = lerpColor(cfg.border(), cfg.ok(), chkT);
        int boxBg = lerpColor(cfg.inputBg(false), 0xFF173221, chkT);
        RoundedRectRenderer.drawFrame(g, x + 2, by, box, box, br, boxBg, boxBorder);
        if (chkT > 0.08f && box >= 5) {
            int innerColor = UiAnimator.withAlpha(cfg.ok(), chkT);
            RoundedRectRenderer.drawFill(g, x + 4, by + 2, box - 4, box - 4, Math.max(0, br - 1), innerColor);
        }
        int txtCol = lerpColor(lerpColor(cfg.textDim(), 0xFFFFFFFF, hovT * 0.65), 0xFFE9FFF2, chkT);
        text(g, font, fit(font, label, w - box - 7), x + box + 5, y + (h - lineHeight(font)) / 2, txtCol);
    }

    public static void swatch(GuiGraphicsExtractor g, int x, int y, int w, int h, int rgb, boolean selected) {
        int r = theme().microRadius(Math.min(w, h));
        int b = selected ? 0xFFFFFFFF : 0x66000000;
        RoundedRectRenderer.drawFrame(g, x, y, w, h, r, 0xFF000000 | (rgb & 0xFFFFFF), b);
    }

    /** Returns {@code {thumbStart, thumbLen}} along a scrollbar track for both pixel lists and tick spans. */
    public static int[] scrollThumbBounds(int trackStart, int trackLen, int scroll, int maxScroll, int total) {
        if (trackLen <= 0 || maxScroll <= 0 || total <= 0) {
            return new int[]{trackStart, trackLen};
        }
        int visible = Math.max(1, total - maxScroll);
        int thumbLen = Math.min(trackLen, Math.max(14, (int) Math.round((double) trackLen * visible / total)));
        int travel = Math.max(0, trackLen - thumbLen);
        int clamped = Math.max(0, Math.min(maxScroll, scroll));
        int thumbStart = trackStart + (travel > 0 ? (int) Math.round((double) travel * clamped / maxScroll) : 0);
        return new int[]{thumbStart, thumbLen};
    }

    public static void verticalScrollBar(GuiGraphicsExtractor g, String key, int x, int y, int w, int h,
            int scroll, int maxScroll, int total, int mouseX, int mouseY, boolean dragging) {
        drawUnifiedScrollBar(g, key, x, y, w, h, true, scroll, maxScroll, total, mouseX, mouseY, dragging);
    }

    public static void horizontalScrollBar(GuiGraphicsExtractor g, String key, int x, int y, int w, int h,
            int scroll, int maxScroll, int total, int mouseX, int mouseY, boolean dragging) {
        drawUnifiedScrollBar(g, key, x, y, w, h, false, scroll, maxScroll, total, mouseX, mouseY, dragging);
    }

    private static void drawUnifiedScrollBar(GuiGraphicsExtractor g, String key, int x, int y, int w, int h,
            boolean vertical, int scroll, int maxScroll, int total, int mouseX, int mouseY, boolean dragging) {
        if (w <= 0 || h <= 0) {
            return;
        }
        UiThemeConfig cfg = theme();
        int thick = Math.min(w, h);
        int tr = Math.max(1, Math.min(2, thick / 2));
        int trackBg = (0x55 << 24) | UiThemeConfig.mixRgb(cfg.active().baseSurfaceRgb, 0x000000, 0.35);
        int trackBorder = (0x44 << 24) | (cfg.active().borderRgb & 0xFFFFFF);
        RoundedRectRenderer.drawFrame(g, x, y, w, h, tr, trackBg, trackBorder);
        if (maxScroll <= 0 || total <= 0) {
            int inactiveCol = (0x3A << 24) | (cfg.active().textDimRgb & 0xFFFFFF);
            if (w > 2 && h > 2) {
                RoundedRectRenderer.drawFill(g, x + 1, y + 1, w - 2, h - 2, Math.max(1, tr - 1), inactiveCol);
            }
            return;
        }
        boolean hov = dragging || hover(mouseX, mouseY, x - 1, y - 1, w + 2, h + 2);
        float hovT = UiAnimator.hoverLevel("sb:" + key, hov);
        int idleCol = (0xB8 << 24) | UiThemeConfig.mixRgb(cfg.active().borderRgb, cfg.current().secondaryRgb, 0.45);
        int thumbCol = dragging ? cfg.accent() : lerpColor(idleCol, cfg.accent2(), hovT);
        if (vertical) {
            int[] tb = scrollThumbBounds(y, h, scroll, maxScroll, total);
            RoundedRectRenderer.drawFill(g, x + 1, tb[0], Math.max(2, w - 2), tb[1], Math.max(1, (w - 2) / 2), thumbCol);
        } else {
            int[] tb = scrollThumbBounds(x, w, scroll, maxScroll, total);
            RoundedRectRenderer.drawFill(g, tb[0], y + 1, tb[1], Math.max(2, h - 2), Math.max(1, (h - 2) / 2), thumbCol);
        }
    }

    /** Draws a compact theme-styled floating tooltip with optional live shortcut keycap pill. */
    public static void tooltip(GuiGraphicsExtractor g, Font font, int screenW, int screenH,
            int mouseX, int mouseY, String title, String keyBadge) {
        if (title == null || title.isBlank()) {
            return;
        }
        UiThemeConfig cfg = theme();
        UiThemePreset preset = cfg.active();
        UiThemeConfig.StyleSettings s = cfg.current();
        int lh = lineHeight(font);
        boolean hasBadge = keyBadge != null && !keyBadge.isBlank();
        int titleW = textWidth(font, title);
        int badgeW = hasBadge ? textWidth(font, keyBadge) + 8 : 0;
        int boxW = 10 + titleW + (hasBadge ? 6 + badgeW : 0);
        int boxH = Math.max(14, lh + 6);
        int tx = Math.max(4, Math.min(screenW - boxW - 4, mouseX + 8));
        int ty = mouseY - boxH - 6;
        if (ty < 4) {
            ty = Math.min(screenH - boxH - 4, mouseY + 14);
        }
        int r = Math.min(cfg.panelRadius(), boxH / 2);
        roundedFill(g, tx + 1, ty + 2, boxW, boxH, r, 0x38000000);
        roundedFrame(g, tx, ty, boxW, boxH, r, cfg.panelBg(), cfg.border());
        int inset = Math.max(1, r / 2);
        if (preset == UiThemePreset.VS && s.vsTabTopBar && boxW > inset * 2 + 2) {
            g.fill(tx + inset, ty + 1, tx + boxW - inset, ty + 2, s.vsDebugPurple ? cfg.accent2() : cfg.accent());
        } else if (preset == UiThemePreset.WINDOWS_TILE && s.tileAccentStripe && boxH > 4) {
            g.fill(tx + 1, ty + inset, tx + 2, ty + boxH - inset, cfg.accent());
        }
        int textY = ty + (boxH - lh) / 2;
        text(g, font, title, tx + 5, textY, cfg.text());
        if (hasBadge) {
            int bx = tx + 5 + titleW + 6;
            int by = ty + 2;
            int bh = boxH - 4;
            int br = cfg.controlRadius(bh);
            roundedFrame(g, bx, by, badgeW, bh, br, cfg.btnFill(false, true), cfg.border());
            text(g, font, keyBadge, bx + 4, textY, cfg.accent2());
        }
    }

    /** Requests a directional resize or move cursor on MC 26.1.2's {@link GuiGraphicsExtractor}. */
    public static void requestResizeCursor(GuiGraphicsExtractor g, int edgeMask, boolean moving) {
        if (g == null) {
            return;
        }
        if (moving) {
            g.requestCursor(CursorTypes.RESIZE_ALL);
            return;
        }
        if (edgeMask == 0) {
            return;
        }
        boolean w = (edgeMask & EDGE_W) != 0;
        boolean e = (edgeMask & EDGE_E) != 0;
        boolean n = (edgeMask & EDGE_N) != 0;
        boolean s = (edgeMask & EDGE_S) != 0;
        if ((w && n) || (e && s)) {
            if (cursorNwse == null) {
                cursorNwse = CursorType.createStandardCursor(GLFW.GLFW_RESIZE_NWSE_CURSOR, "resize_nwse", CursorTypes.RESIZE_ALL);
            }
            g.requestCursor(cursorNwse);
        } else if ((e && n) || (w && s)) {
            if (cursorNesw == null) {
                cursorNesw = CursorType.createStandardCursor(GLFW.GLFW_RESIZE_NESW_CURSOR, "resize_nesw", CursorTypes.RESIZE_ALL);
            }
            g.requestCursor(cursorNesw);
        } else if (n || s) {
            g.requestCursor(CursorTypes.RESIZE_NS);
        } else if (w || e) {
            g.requestCursor(CursorTypes.RESIZE_EW);
        }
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
