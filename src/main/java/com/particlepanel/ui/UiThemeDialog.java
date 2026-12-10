// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Shared floating UI appearance customizer for both {@link PanelScreen} and {@link FireworkScreen}.
 * Allows switching between Axiom / VS / VS Code / Google / Windows Tile styles, tuning opacity,
 * corner radius, primary &amp; secondary colors, layout density, and per-style exclusive options.
 */
public final class UiThemeDialog {
    @FunctionalInterface
    public interface HotSink {
        void add(String id, int x, int y, int w, int h);
    }

    private static final int[] SWATCHES = {
            0x244A78, 0x007ACC, 0x3794FF, 0x8AB4F8,
            0x00B7C3, 0x56B870, 0x68217A, 0xD49764,
            0xC85C5C, 0x64748B
    };

    private boolean open;
    private String editingHex; // "pri" or "sec"
    private String hexBuffer = "";

    public boolean isOpen() {
        return this.open;
    }

    public boolean isEditingHex() {
        return this.open && this.editingHex != null;
    }

    public void open() {
        this.open = true;
        this.editingHex = null;
        this.hexBuffer = "";
    }

    public void close() {
        commitHex();
        this.open = false;
    }

    public void render(GuiGraphicsExtractor g, Font font, int screenW, int screenH, int mouseX, int mouseY, HotSink hots) {
        if (!this.open) {
            return;
        }
        UiThemeConfig cfg = UiThemeConfig.get();
        UiThemePreset active = cfg.active();
        UiThemeConfig.StyleSettings s = cfg.current();

        int w = Math.min(340, screenW - 16);
        int h = Math.min(252, screenH - 16);
        int x = (screenW - w) / 2;
        int y = (screenH - h) / 2;

        Ui.roundedFrame(g, x, y, w, h, Math.min(6, Math.max(2, cfg.radius())), cfg.panelBgElevated(), cfg.accent());
        Ui.dockHeader(g, font, x + 1, y + 1, w - 2, 14, "外观风格设置 · 当前: " + active.zh, true);

        // Preset strip (5 equal buttons)
        int py = y + 19;
        int px = x + 6;
        int availW = w - 12;
        UiThemePreset[] presets = UiThemePreset.values();
        int gap = 3;
        int tabW = (availW - gap * (presets.length - 1)) / presets.length;
        for (int i = 0; i < presets.length; i++) {
            UiThemePreset p = presets[i];
            int bx = px + i * (tabW + gap);
            boolean sel = p == active;
            boolean hov = Ui.hover(mouseX, mouseY, bx, py, tabW, 13);
            Ui.button(g, font, bx, py, tabW, 13, p.zh, hov, true, sel);
            hots.add("theme:preset:" + p.name(), bx, py, tabW, 13);
        }

        int ry = py + 18;
        int labelW = 54;

        // Opacity + Corner radius row
        Ui.text(g, font, "透明度", px, ry + 2, cfg.textDim());
        int ox = px + labelW;
        Ui.button(g, font, ox, ry, 12, 11, "-", Ui.hover(mouseX, mouseY, ox, ry, 12, 11), true);
        hots.add("theme:opacity:-1", ox, ry, 12, 11);
        String opTxt = s.opacity + "%";
        Ui.text(g, font, opTxt, ox + 15, ry + 2, cfg.text());
        Ui.button(g, font, ox + 42, ry, 12, 11, "+", Ui.hover(mouseX, mouseY, ox + 42, ry, 12, 11), true);
        hots.add("theme:opacity:1", ox + 42, ry, 12, 11);

        int rx = ox + 70;
        Ui.text(g, font, "圆角", rx, ry + 2, cfg.textDim());
        int rbx = rx + 28;
        Ui.button(g, font, rbx, ry, 12, 11, "-", Ui.hover(mouseX, mouseY, rbx, ry, 12, 11), true);
        hots.add("theme:radius:-1", rbx, ry, 12, 11);
        Ui.text(g, font, s.cornerRadius + "px", rbx + 15, ry + 2, cfg.text());
        Ui.button(g, font, rbx + 38, ry, 12, 11, "+", Ui.hover(mouseX, mouseY, rbx + 38, ry, 12, 11), true);
        hots.add("theme:radius:1", rbx + 38, ry, 12, 11);

        // Density
        int dx = rbx + 58;
        String densTxt = switch (s.density) {
            case 1 -> "标准";
            case 2 -> "宽裕";
            default -> "紧凑";
        };
        int dw = Math.max(44, x + w - 6 - dx);
        Ui.button(g, font, dx, ry, dw, 11, "尺寸:" + densTxt, Ui.hover(mouseX, mouseY, dx, ry, dw, 11), true);
        hots.add("theme:density", dx, ry, dw, 11);
        ry += 16;

        // Primary color row
        ry = colorPickerRow(g, font, cfg, px, ry, availW, labelW, "主色调", "pri", s.primaryRgb, mouseX, mouseY, hots);
        // Secondary color row
        ry = colorPickerRow(g, font, cfg, px, ry, availW, labelW, "副色调", "sec", s.secondaryRgb, mouseX, mouseY, hots);

        ry += 2;
        Ui.sectionHeader(g, font, px, ry, availW, 12, active.zh + " 独有选项");
        ry += 15;

        // Exclusive options per preset
        switch (active) {
            case AXIOM -> {
                ry = toggleOption(g, font, px, ry, availW, "经典蓝条标题栏", s.axiomBlueHeaders, "theme:ex:axiomBlue", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, availW, "分区折叠三角指示", s.axiomDisclosureArrows, "theme:ex:axiomArrows", mouseX, mouseY, hots);
                String gridTxt = switch (s.axiomGridLines) {
                    case 0 -> "弱";
                    case 2 -> "强";
                    default -> "中";
                };
                ry = cycleOption(g, font, px, ry, availW, "1px 分隔线强度", gridTxt, "theme:ex:axiomGrid", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, availW, "底部快捷键状态条", s.axiomStatusBar, "theme:ex:axiomStatus", mouseX, mouseY, hots);
            }
            case VS -> {
                ry = toggleOption(g, font, px, ry, availW, "调试紫状态强调（副色标题/底栏）", s.vsDebugPurple, "theme:ex:vsPurple", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, availW, "面板顶部 2px 激活指示条", s.vsTabTopBar, "theme:ex:vsTopBar", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, availW, "经典双线凹槽边框", s.vsBevelDivider, "theme:ex:vsBevel", mouseX, mouseY, hots);
            }
            case VSCODE -> {
                ry = toggleOption(g, font, px, ry, availW, "左侧活动栏主色竖条", s.vscodeActivityStripe, "theme:ex:vscStripe", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, availW, "底部状态栏主色填充", s.vscodeTintedStatusBar, "theme:ex:vscStatus", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, availW, "悬停/聚焦亮色外框", s.vscodeFocusRing, "theme:ex:vscFocus", mouseX, mouseY, hots);
            }
            case GOOGLE -> {
                ry = toggleOption(g, font, px, ry, availW, "胶囊形大圆角按钮", s.googlePillButtons, "theme:ex:gPill", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, availW, "无硬边框色调抬升卡片", s.googleBorderlessTonal, "theme:ex:gTonal", mouseX, mouseY, hots);
                String elevTxt = switch (s.googleElevation) {
                    case 0 -> "低";
                    case 2 -> "高";
                    default -> "中";
                };
                ry = cycleOption(g, font, px, ry, availW, "材质层级亮度差", elevTxt, "theme:ex:gElev", mouseX, mouseY, hots);
            }
            case WINDOWS_TILE -> {
                ry = toggleOption(g, font, px, ry, availW, "磁贴左侧彩色强调条", s.tileAccentStripe, "theme:ex:tileStripe", mouseX, mouseY, hots);
                String gapTxt = switch (s.tileGap) {
                    case 0 -> "紧 (1px)";
                    case 2 -> "宽 (4px)";
                    default -> "中 (2px)";
                };
                ry = cycleOption(g, font, px, ry, availW, "磁贴分块间距", gapTxt, "theme:ex:tileGap", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, availW, "Fluent 悬停高光边框", s.tileRevealBorder, "theme:ex:tileReveal", mouseX, mouseY, hots);
            }
        }

        // Bottom actions
        int by = y + h - 20;
        Ui.button(g, font, px, by, 76, 13, "恢复默认", Ui.hover(mouseX, mouseY, px, by, 76, 13), true);
        hots.add("theme:reset", px, by, 76, 13);
        Ui.button(g, font, x + w - 6 - 58, by, 58, 13, "完成", Ui.hover(mouseX, mouseY, x + w - 6 - 58, by, 58, 13), true, true);
        hots.add("theme:close", x + w - 6 - 58, by, 58, 13);
    }

    private int colorPickerRow(GuiGraphicsExtractor g, Font font, UiThemeConfig cfg,
            int x, int y, int w, int labelW, String label, String key, int currentRgb,
            int mouseX, int mouseY, HotSink hots) {
        Ui.text(g, font, label, x, y + 2, cfg.textDim());
        int sx = x + labelW;
        int sw = 13;
        for (int i = 0; i < SWATCHES.length; i++) {
            int cx = sx + i * (sw + 2);
            boolean sel = (currentRgb & 0xFFFFFF) == (SWATCHES[i] & 0xFFFFFF);
            boolean hov = Ui.hover(mouseX, mouseY, cx, y, sw, 11);
            Ui.swatch(g, cx, y, sw, 11, SWATCHES[i], sel || hov);
            hots.add("theme:" + key + ":" + i, cx, y, sw, 11);
        }
        int hexX = sx + SWATCHES.length * (sw + 2) + 4;
        int hexW = Math.max(48, x + w - hexX);
        boolean editing = key.equals(this.editingHex);
        String txt = editing ? ("#" + this.hexBuffer) : String.format(Locale.ROOT, "#%06X", currentRgb & 0xFFFFFF);
        Ui.roundedFrame(g, hexX, y, hexW, 11, Math.min(3, cfg.radius()), cfg.inputBg(editing), editing ? cfg.accent() : cfg.border());
        Ui.text(g, font, Ui.fit(font, txt, hexW - 4), hexX + 3, y + 2, editing ? 0xFFFFFFFF : cfg.text());
        hots.add("theme:hex:" + key, hexX, y, hexW, 11);
        return y + 15;
    }

    private static int toggleOption(GuiGraphicsExtractor g, Font font, int x, int y, int w,
            String label, boolean checked, String id, int mouseX, int mouseY, HotSink hots) {
        Ui.toggle(g, font, x, y, w, 13, label, checked, Ui.hover(mouseX, mouseY, x, y, w, 13));
        hots.add(id, x, y, w, 13);
        return y + 16;
    }

    private static int cycleOption(GuiGraphicsExtractor g, Font font, int x, int y, int w,
            String label, String value, String id, int mouseX, int mouseY, HotSink hots) {
        UiThemeConfig cfg = UiThemeConfig.get();
        Ui.text(g, font, label, x + 2, y + 2, cfg.textDim());
        int bw = 88;
        int bx = x + w - bw;
        Ui.button(g, font, bx, y, bw, 13, value, Ui.hover(mouseX, mouseY, bx, y, bw, 13), true);
        hots.add(id, bx, y, bw, 13);
        return y + 16;
    }

    public boolean handleAction(String id) {
        if (!id.startsWith("theme:")) {
            return false;
        }
        UiThemeConfig cfg = UiThemeConfig.get();
        UiThemeConfig.StyleSettings s = cfg.current();
        if (id.equals("theme:close")) {
            close();
            return true;
        }
        if (id.equals("theme:reset")) {
            commitHex();
            cfg.resetCurrent();
            return true;
        }
        if (id.startsWith("theme:preset:")) {
            commitHex();
            cfg.select(UiThemePreset.byName(id.substring("theme:preset:".length())));
            return true;
        }
        if (id.startsWith("theme:opacity:")) {
            int dir = id.endsWith("-1") ? -1 : 1;
            s.opacity = Math.max(35, Math.min(100, s.opacity + dir * 5));
            cfg.save();
            return true;
        }
        if (id.startsWith("theme:radius:")) {
            int dir = id.endsWith("-1") ? -1 : 1;
            s.cornerRadius = Math.max(0, Math.min(8, s.cornerRadius + dir));
            cfg.save();
            return true;
        }
        if (id.equals("theme:density")) {
            s.density = (s.density + 1) % 3;
            cfg.save();
            return true;
        }
        if (id.startsWith("theme:pri:")) {
            int idx = parseIdx(id.substring("theme:pri:".length()));
            if (idx >= 0 && idx < SWATCHES.length) {
                s.primaryRgb = SWATCHES[idx];
                this.editingHex = null;
                cfg.save();
            }
            return true;
        }
        if (id.startsWith("theme:sec:")) {
            int idx = parseIdx(id.substring("theme:sec:".length()));
            if (idx >= 0 && idx < SWATCHES.length) {
                s.secondaryRgb = SWATCHES[idx];
                this.editingHex = null;
                cfg.save();
            }
            return true;
        }
        if (id.equals("theme:hex:pri")) {
            commitHex();
            this.editingHex = "pri";
            this.hexBuffer = String.format(Locale.ROOT, "%06X", s.primaryRgb & 0xFFFFFF);
            return true;
        }
        if (id.equals("theme:hex:sec")) {
            commitHex();
            this.editingHex = "sec";
            this.hexBuffer = String.format(Locale.ROOT, "%06X", s.secondaryRgb & 0xFFFFFF);
            return true;
        }
        switch (id) {
            case "theme:ex:axiomBlue" -> s.axiomBlueHeaders = !s.axiomBlueHeaders;
            case "theme:ex:axiomArrows" -> s.axiomDisclosureArrows = !s.axiomDisclosureArrows;
            case "theme:ex:axiomGrid" -> s.axiomGridLines = (s.axiomGridLines + 1) % 3;
            case "theme:ex:axiomStatus" -> s.axiomStatusBar = !s.axiomStatusBar;
            case "theme:ex:vsPurple" -> s.vsDebugPurple = !s.vsDebugPurple;
            case "theme:ex:vsTopBar" -> s.vsTabTopBar = !s.vsTabTopBar;
            case "theme:ex:vsBevel" -> s.vsBevelDivider = !s.vsBevelDivider;
            case "theme:ex:vscStripe" -> s.vscodeActivityStripe = !s.vscodeActivityStripe;
            case "theme:ex:vscStatus" -> s.vscodeTintedStatusBar = !s.vscodeTintedStatusBar;
            case "theme:ex:vscFocus" -> s.vscodeFocusRing = !s.vscodeFocusRing;
            case "theme:ex:gPill" -> s.googlePillButtons = !s.googlePillButtons;
            case "theme:ex:gTonal" -> s.googleBorderlessTonal = !s.googleBorderlessTonal;
            case "theme:ex:gElev" -> s.googleElevation = (s.googleElevation + 1) % 3;
            case "theme:ex:tileStripe" -> s.tileAccentStripe = !s.tileAccentStripe;
            case "theme:ex:tileGap" -> s.tileGap = (s.tileGap + 1) % 3;
            case "theme:ex:tileReveal" -> s.tileRevealBorder = !s.tileRevealBorder;
            default -> {
                return false;
            }
        }
        cfg.save();
        return true;
    }

    public boolean keyPressed(KeyEvent event) {
        if (!this.open) {
            return false;
        }
        int key = event.key();
        if (this.editingHex != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                this.editingHex = null;
                return true;
            }
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_TAB) {
                commitHex();
                return true;
            }
            if (key == GLFW.GLFW_KEY_BACKSPACE && !this.hexBuffer.isEmpty()) {
                this.hexBuffer = this.hexBuffer.substring(0, this.hexBuffer.length() - 1);
                return true;
            }
            return true;
        }
        if (event.isEscape()) {
            close();
            return true;
        }
        return false;
    }

    public boolean charTyped(CharacterEvent event) {
        if (!this.open || this.editingHex == null) {
            return false;
        }
        char c = Character.toUpperCase((char) event.codepoint());
        boolean hexDigit = (c >= '0' && c <= '9') || (c >= 'A' && c <= 'F');
        if (hexDigit && this.hexBuffer.length() < 6) {
            this.hexBuffer += c;
        }
        return true;
    }

    private void commitHex() {
        if (this.editingHex == null) {
            return;
        }
        String key = this.editingHex;
        String clean = this.hexBuffer.trim().replace("#", "");
        this.editingHex = null;
        if (clean.length() != 6) {
            return;
        }
        try {
            int rgb = Integer.parseInt(clean, 16) & 0xFFFFFF;
            UiThemeConfig cfg = UiThemeConfig.get();
            if ("pri".equals(key)) {
                cfg.current().primaryRgb = rgb;
            } else if ("sec".equals(key)) {
                cfg.current().secondaryRgb = rgb;
            }
            cfg.save();
        } catch (NumberFormatException ignored) {
            // Keep existing color on invalid input.
        }
    }

    private static int parseIdx(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
