// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Animated modal popover for managing up to 5 saved VS Code-style workspace layout presets
 * (with live wireframe mini-previews, save/load/clear, snap toggle, and default reset).
 */
public final class UiLayoutDialog {
    private boolean open;
    private int boxX, boxY, boxW, boxH;

    public boolean isOpen() {
        return this.open;
    }

    public void open() {
        this.open = true;
        UiAnimator.reset("modal:layout");
    }

    public void close() {
        UiAnimator.reset("modal:layout");
        this.open = false;
    }

    public void render(GuiGraphicsExtractor g, Font font, int screenW, int screenH, int mouseX, int mouseY,
            UiThemeDialog.HotSink hots) {
        if (!this.open) {
            return;
        }
        UiThemeConfig cfg = Ui.theme();
        float openT = UiAnimator.smooth("modal:layout", 1.0f, 20.0f, 0.0f);
        int w = Math.min(352, screenW - 14);
        int h = Math.min(238, screenH - 14);
        int x = (screenW - w) / 2;
        int y = (screenH - h) / 2 + Math.round((1.0f - UiAnimator.easeOutCubic(openT)) * 6.0f);
        this.boxX = x;
        this.boxY = y;
        this.boxW = w;
        this.boxH = h;

        Ui.roundedFill(g, x + 3, y + 4, w, h, cfg.panelRadius(), UiAnimator.withAlpha(0x55000000, openT));
        Ui.roundedFrame(g, x, y, w, h, cfg.panelRadius(),
                UiAnimator.withAlpha(cfg.panelBgElevated(), openT),
                UiAnimator.withAlpha(cfg.accent(), openT));
        Ui.dockHeader(g, font, x + 1, y + 1, w - 2, 14, "工作区布局预设（最多 5 组）", true);

        Ui.button(g, font, x + w - 16, y + 2, 13, 12, "×", Ui.hover(mouseX, mouseY, x + w - 16, y + 2, 13, 12), true);
        hots.add("layout:close", x + w - 16, y + 2, 13, 12);

        UiLayoutConfig layout = UiLayoutConfig.get();
        int px = x + 7;
        int py = y + 19;
        int pw = w - 14;
        int rowH = 27;
        int rowGap = 3;
        int cardR = cfg.cardRadius();

        for (int slot = 0; slot < UiLayoutConfig.MAX_PRESETS; slot++) {
            int ry = py + slot * (rowH + rowGap);
            UiLayoutConfig.LayoutSnapshot snap = layout.preset(slot);
            boolean saved = snap != null;
            boolean isActive = saved && layout.activePresetIndex() == slot;
            boolean rowHov = Ui.hover(mouseX, mouseY, px, ry, pw, rowH);
            float hovT = UiAnimator.hoverLevel("lslot:" + slot, rowHov);

            int fill = isActive ? cfg.btnActiveFill()
                    : Ui.lerpColor(cfg.panelBg(), cfg.btnFill(true, true), hovT * 0.45);
            int border = isActive ? cfg.accent() : Ui.lerpColor(cfg.border(), cfg.borderHover(), hovT);
            Ui.roundedFrame(g, px, ry, pw, rowH, cardR, fill, border);

            // Live miniature wireframe preview of the saved layout (or empty outline)
            int miniX = px + 4;
            int miniY = ry + 4;
            int miniW = 28;
            int miniH = 19;
            Ui.roundedFrame(g, miniX, miniY, miniW, miniH, cfg.microRadius(miniH), cfg.inputBg(false), cfg.border());
            if (saved) {
                drawMiniPreview(g, snap, cfg, miniX + 1, miniY + 1, miniW - 2, miniH - 2);
            }

            int txtX = miniX + miniW + 7;
            String title = saved ? snap.name : ("空预设槽位 " + (slot + 1));
            Ui.text(g, font, Ui.fit(font, title, pw - 148), txtX, ry + 4, saved ? 0xFFFFFFFF : cfg.textDim());
            String sub = saved ? summarizeSnapshot(snap) : "点击右侧「保存」记录当前位置与窗口大小";
            Ui.text(g, font, Ui.fit(font, sub, pw - 148), txtX, ry + 15, isActive ? cfg.accent2() : cfg.textDim());

            int btnY = ry + (rowH - 13) / 2;
            int clrW = 16;
            int savW = 34;
            int loadW = 34;
            int clrX = px + pw - clrW - 5;
            int savX = clrX - savW - 3;
            int loadX = savX - loadW - 3;

            Ui.button(g, font, loadX, btnY, loadW, 13, "载入", Ui.hover(mouseX, mouseY, loadX, btnY, loadW, 13), saved, isActive);
            Ui.button(g, font, savX, btnY, savW, 13, "保存", Ui.hover(mouseX, mouseY, savX, btnY, savW, 13), true);
            Ui.button(g, font, clrX, btnY, clrW, 13, "×", Ui.hover(mouseX, mouseY, clrX, btnY, clrW, 13), saved);
            if (saved) {
                hots.add("layout:load:" + slot, loadX, btnY, loadW, 13);
                hots.add("layout:clear:" + slot, clrX, btnY, clrW, 13);
            }
            hots.add("layout:save:" + slot, savX, btnY, savW, 13);
        }

        int botY = py + UiLayoutConfig.MAX_PRESETS * (rowH + rowGap) + 3;
        int snapBtnW = 78;
        int defBtnW = 64;
        boolean snapOn = layout.isSnapEnabled();
        Ui.toggle(g, font, px, botY, snapBtnW, 13, "自动吸附", snapOn, Ui.hover(mouseX, mouseY, px, botY, snapBtnW, 13));
        hots.add("layout:snap", px, botY, snapBtnW, 13);

        Ui.button(g, font, px + snapBtnW + 4, botY, defBtnW, 13, "恢复默认",
                Ui.hover(mouseX, mouseY, px + snapBtnW + 4, botY, defBtnW, 13), true);
        hots.add("layout:reset", px + snapBtnW + 4, botY, defBtnW, 13);

        Ui.button(g, font, px + pw - 42, botY, 42, 13, "完成",
                Ui.hover(mouseX, mouseY, px + pw - 42, botY, 42, 13), true, true);
        hots.add("layout:close", px + pw - 42, botY, 42, 13);

        int tipY = botY + 18;
        String tip = "提示: 拖拽标题栏移动并吸附停靠/9点锚点 · 拖拽面板边缘改大小 · 按Ctrl跳过吸附";
        Ui.text(g, font, Ui.fit(font, tip, pw), px, tipY, cfg.textDim());
    }

    private static void drawMiniPreview(GuiGraphicsExtractor g, UiLayoutConfig.LayoutSnapshot snap,
            UiThemeConfig cfg, int x, int y, int w, int h) {
        Map<UiLayoutConfig.DockId, int[]> rects = DockLayoutManager.computeRects(
                snap, 320, 180, 10, 14, 1, false, 1.0);
        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            int[] r = rects.get(id);
            if (r == null || r[2] <= 0 || r[3] <= 0) {
                continue;
            }
            int rx = x + Math.round(r[0] * w / 320.0f);
            int ry = y + Math.round((r[1] - 10) * h / 156.0f);
            int rw = Math.max(2, Math.round(r[2] * w / 320.0f));
            int rh = Math.max(2, Math.round(r[3] * h / 156.0f));
            rx = Math.max(x, Math.min(x + w - rw, rx));
            ry = Math.max(y, Math.min(y + h - rh, ry));
            int col = switch (id) {
                case LIBRARY -> cfg.accent();
                case INSPECTOR -> cfg.accent2();
                case TIMELINE -> cfg.ok();
            };
            g.fill(rx, ry, rx + rw, ry + rh, UiAnimator.withAlpha(col, 0.78f));
        }
    }

    private static String summarizeSnapshot(UiLayoutConfig.LayoutSnapshot snap) {
        StringBuilder sb = new StringBuilder();
        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            UiLayoutConfig.PanelPlacement p = snap.get(id);
            if (!sb.isEmpty()) {
                sb.append(" · ");
            }
            sb.append(id.zh, 0, Math.min(2, id.zh.length())).append(':');
            if (p.collapsed) {
                sb.append("收起");
            } else if (p.zone == UiLayoutConfig.DockZone.FLOATING) {
                sb.append(p.anchor.zh);
            } else {
                sb.append(p.zone.zh.charAt(0));
            }
        }
        return sb.toString();
    }

    public boolean isPointInside(double mx, double my) {
        return this.open && mx >= this.boxX && mx <= this.boxX + this.boxW && my >= this.boxY && my <= this.boxY + this.boxH;
    }

    public boolean action(String id) {
        if (!id.startsWith("layout:")) {
            return false;
        }
        UiLayoutConfig cfg = UiLayoutConfig.get();
        if (id.equals("layout:close")) {
            close();
            return true;
        }
        if (id.equals("layout:snap")) {
            cfg.setSnapEnabled(!cfg.isSnapEnabled());
            return true;
        }
        if (id.equals("layout:reset")) {
            cfg.resetToDefault();
            return true;
        }
        if (id.startsWith("layout:load:")) {
            int slot = parseIdx(id.substring("layout:load:".length()));
            cfg.loadPreset(slot);
            return true;
        }
        if (id.startsWith("layout:save:")) {
            int slot = parseIdx(id.substring("layout:save:".length()));
            cfg.savePreset(slot, "预设 " + (slot + 1));
            return true;
        }
        if (id.startsWith("layout:clear:")) {
            int slot = parseIdx(id.substring("layout:clear:".length()));
            cfg.clearPreset(slot);
            return true;
        }
        return false;
    }

    private static int parseIdx(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
