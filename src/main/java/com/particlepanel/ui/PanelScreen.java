// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.particlepanel.ParticlePanelClient;
import com.particlepanel.panel.ColorMode;
import com.particlepanel.panel.ColorUtil;
import com.particlepanel.panel.Layer;
import com.particlepanel.panel.MotionKind;
import com.particlepanel.panel.OriginMode;
import com.particlepanel.panel.ParticleCatalog;
import com.particlepanel.panel.PresetKind;
import com.particlepanel.panel.Runner;
import com.particlepanel.panel.Scene;
import com.particlepanel.panel.SceneStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * The particle preset panel.
 *
 * <p>The whole UI is drawn with {@link GuiGraphicsExtractor} primitives. Hit boxes are
 * collected during drawing and consumed by the mouse handlers (immediate mode), which keeps
 * the layout logic in one place and avoids depending on the (fast moving) widget classes.</p>
 */
public class PanelScreen extends Screen {
    private static final int KEY_ESC = 256;
    private static final int KEY_ENTER = 257;
    private static final int KEY_TAB = 258;
    private static final int KEY_BACKSPACE = 259;
    private static final int KEY_DELETE = 261;
    private static final int KEY_RIGHT = 262;
    private static final int KEY_LEFT = 263;
    private static final int KEY_HOME = 268;
    private static final int KEY_END = 269;

    private static final int[] PALETTE = {
            0xFFFFFF, 0xFF3355, 0xFF8800, 0xFFD700, 0x66FF66, 0x33FFCC,
            0x33AAFF, 0x3366FF, 0xAA66FF, 0xFF66CC, 0xBBBBBB, 0x333333
    };

    private final List<Hot> hots = new ArrayList<>();
    private final List<String> sceneFiles = new ArrayList<>();

    private Scene scene = createDefaultScene();
    private int selected;
    private int mouseX;
    private int mouseY;

    private int presetScroll;
    private int layerScroll;
    private int paramScroll;
    private int maxPresetScroll;
    private int maxLayerScroll;
    private int maxParamScroll;
    private int presetListY;
    private int presetListH;
    private int layerListY;
    private int layerListH;
    private int paramAreaY;
    private int paramAreaH;

    private String editKey;
    private String editBuffer = "";
    private int editCursor;
    private boolean editSelectAll;

    private String status = "";
    private int statusTicks;
    private boolean helpOpen;
    private boolean loadOpen;
    private int dialogScroll;

    public PanelScreen() {
        super(Component.literal("粒子面板"));
    }

    private static Scene createDefaultScene() {
        Scene s = new Scene();
        s.name = "默认组合";
        Layer sphere = new Layer(PresetKind.SPHERE);
        sphere.scale = 2.2;
        sphere.count = 320;
        Layer ring = new Layer(PresetKind.RING);
        ring.scale = 3.0;
        ring.count = 220;
        ring.delay = 8;
        Layer helix = new Layer(PresetKind.HELIX);
        helix.scale = 2.0;
        helix.count = 300;
        helix.delay = 16;
        s.layers.add(sphere);
        s.layers.add(ring);
        s.layers.add(helix);
        return s;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, Ui.BG_DIM);
    }

    // ------------------------------------------------------------------
    // drawing
    // ------------------------------------------------------------------

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        try {
            this.hots.clear();
            this.mouseX = mouseX;
            this.mouseY = mouseY;
            if (this.statusTicks > 0) {
                this.statusTicks--;
            }
            if (this.selected >= this.scene.layers.size()) {
                this.selected = this.scene.layers.size() - 1;
            }
            if (this.selected < 0) {
                this.selected = 0;
            }
            drawMain(graphics);
            if (this.loadOpen) {
                drawLoadDialog(graphics);
            }
            if (this.helpOpen) {
                drawHelp(graphics);
            }
        } catch (RuntimeException e) {
            if (!reportedDrawFailure) {
                reportedDrawFailure = true;
                ParticlePanelClient.LOGGER.error("[ParticlePanel] GUI draw failed", e);
            }
            this.hots.clear();
            graphics.text(this.font, "粒子面板绘制出错，请查看日志", 8, 8, 0xFFFF6666);
        }
    }

    private static boolean reportedDrawFailure;

    private void drawMain(GuiGraphicsExtractor g) {
        int pw = Math.min(700, this.width - 12);
        int ph = Math.min(420, this.height - 12);
        if (pw < 240) {
            pw = Math.max(140, this.width - 4);
        }
        if (ph < 170) {
            ph = Math.max(120, this.height - 4);
        }
        int px = (this.width - pw) / 2;
        int py = (this.height - ph) / 2;

        Ui.frame(g, px, py, pw, ph, Ui.PANEL_BG, Ui.BORDER);
        int pad = 5;
        int headerH = 16;
        int footerH = 33;
        int gap = 4;

        // header
        g.fill(px + 1, py + 1, px + pw - 1, py + headerH, 0xFF1A2030);
        Ui.textShadow(g, this.font, "粒子面板", px + pad, py + 4, Ui.ACCENT);
        int nameX = px + pad + 52;
        int nameW = Math.min(110, Math.max(60, pw / 4));
        int nameH = 11;
        boolean editingName = "NAME".equals(this.editKey);
        drawValueBox(g, nameX, py + 3, nameW, nameH, "NAME", editingName ? this.editBuffer : this.scene.name, 0);
        hot("e:NAME", nameX, py + 3, nameW, nameH);

        String info = this.statusTicks > 0 ? this.status
                : ("粒子 " + Runner.trackedCount() + " / 场景 " + this.scene.totalParticles()
                + (Runner.isLooping() ? "  · 循环中" : ""));
        int infoColor = this.statusTicks > 0 ? Ui.WARN : Ui.TEXT_DIM;
        int infoMax = pw - (nameX - px) - nameW - pad * 2 - 4;
        String infoText = Ui.fit(this.font, info, Math.max(0, infoMax));
        if (!infoText.isEmpty()) {
            Ui.text(g, this.font, infoText, px + pw - pad - this.font.width(infoText), py + 4, infoColor);
        }

        // columns
        int contentY = py + headerH + pad;
        int contentH = ph - headerH - footerH - pad * 2;
        if (contentH < 60) {
            contentH = 60;
        }
        int leftW = Math.max(84, Math.min(148, pw * 22 / 100));
        int midW = Math.max(74, Math.min(132, pw * 18 / 100));
        int rightX = px + pad + leftW + gap + midW + gap;
        int rightW = px + pw - pad - rightX;
        if (rightW < 110) {
            int deficit = 110 - rightW;
            int cutLeft = Math.min(deficit / 2, leftW - 70);
            leftW -= cutLeft;
            deficit -= cutLeft;
            int cutMid = Math.min(deficit, midW - 62);
            midW -= cutMid;
            rightX = px + pad + leftW + gap + midW + gap;
            rightW = px + pw - pad - rightX;
        }
        if (rightW < 60) {
            rightW = Math.max(60, rightW);
        }

        drawPresetColumn(g, px + pad, contentY, leftW, contentH);
        drawLayerColumn(g, px + pad + leftW + gap, contentY, midW, contentH);
        drawParamColumn(g, rightX, contentY, rightW, contentH);

        // footer
        int fy = py + ph - footerH;
        g.fill(px + 1, fy, px + pw - 1, py + ph - 1, 0xFF161B26);
        drawFooter(g, px + pad, fy + 2, pw - pad * 2, footerH - 4);
    }

    private void drawPresetColumn(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Ui.frame(g, x, y, w, h, Ui.PANEL_BG2, Ui.BORDER);
        Ui.text(g, this.font, "预设库", x + 4, y + 3, Ui.ACCENT2);
        int listY = y + 14;
        int listH = h - 16;
        this.presetListY = listY;
        this.presetListH = listH;
        int rowH = 13;
        int total = PresetKind.values().length * rowH;
        this.maxPresetScroll = Math.max(0, total - listH);
        if (this.presetScroll > this.maxPresetScroll) {
            this.presetScroll = this.maxPresetScroll;
        }
        g.enableScissor(x + 1, listY, x + w - 1, listY + listH);
        int ry = listY - this.presetScroll;
        for (PresetKind kind : PresetKind.values()) {
            boolean visible = ry + rowH > listY && ry < listY + listH;
            boolean hovered = visible && isHover(x + 1, ry, w - 8, rowH - 1) && inList();
            if (hovered) {
                g.fill(x + 1, ry, x + w - 1, ry + rowH - 1, 0x553F6E8E);
            }
            if (visible) {
                Ui.text(g, this.font, Ui.fit(this.font, kind.zh, w - 20), x + 4, ry + 2, hovered ? 0xFFFFFFFF : Ui.TEXT);
                Ui.text(g, this.font, "+", x + w - 10, ry + 2, hovered ? Ui.OK : Ui.TEXT_DIM);
                hot("preset:" + kind.ordinal(), x + 1, ry, w - 2, rowH - 1);
            }
            ry += rowH;
        }
        g.disableScissor();
        drawScrollBar(g, x + w - 3, listY, 2, listH, this.presetScroll, this.maxPresetScroll, total);
    }

    private void drawLayerColumn(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Ui.frame(g, x, y, w, h, Ui.PANEL_BG2, Ui.BORDER);
        Ui.text(g, this.font, "组合层 " + this.scene.layers.size(), x + 4, y + 3, Ui.ACCENT2);
        int buttons = 24;
        int listY = y + 14;
        int listH = h - 16 - buttons;
        this.layerListY = listY;
        this.layerListH = listH;
        int rowH = 15;
        int total = this.scene.layers.size() * rowH;
        this.maxLayerScroll = Math.max(0, total - listH);
        if (this.layerScroll > this.maxLayerScroll) {
            this.layerScroll = this.maxLayerScroll;
        }
        g.enableScissor(x + 1, listY, x + w - 1, listY + listH);
        int ry = listY - this.layerScroll;
        for (int i = 0; i < this.scene.layers.size(); i++) {
            Layer layer = this.scene.layers.get(i);
            boolean visible = ry + rowH > listY && ry < listY + listH;
            boolean hovered = visible && isHover(x + 1, ry, w - 2, rowH - 1) && inLayerList();
            boolean sel = i == this.selected;
            if (visible) {
                if (sel) {
                    g.fill(x + 1, ry, x + w - 1, ry + rowH - 1, 0x553F6E8E);
                    g.fill(x + 1, ry, x + 3, ry + rowH - 1, Ui.ACCENT);
                } else if (hovered) {
                    g.fill(x + 1, ry, x + w - 1, ry + rowH - 1, 0x333F6E8E);
                }
                int box = 9;
                int bx = x + 4;
                int by = ry + 3;
                g.fill(bx, by, bx + box, by + box, layer.enabled ? Ui.OK : 0xFF2A3142);
                g.fill(bx + 1, by + 1, bx + box - 1, by + box - 1, layer.enabled ? 0xFF18301F : 0xFF1A1F2B);
                if (layer.enabled) {
                    g.fill(bx + 2, by + 2, bx + box - 2, by + box - 2, Ui.OK);
                }
                String label = (i + 1) + ". " + layer.preset.zh;
                Ui.text(g, this.font, Ui.fit(this.font, label, w - box - 12), bx + box + 3, ry + 3, layer.enabled ? Ui.TEXT : 0xFF6A7286);
                hot("layer:sel:" + i, x + 1, ry, w - 2, rowH - 1);
                hot("layer:ena:" + i, bx, by, box, box);
            }
            ry += rowH;
        }
        g.disableScissor();
        drawScrollBar(g, x + w - 3, listY, 2, listH, this.layerScroll, this.maxLayerScroll, total);

        // layer operation buttons
        int by = y + h - buttons;
        int bw = (w - 8) / 2;
        boolean has = layerOrNull() != null;
        button(g, x + 3, by + 2, bw, 9, "复制", has, "layer:dup");
        button(g, x + 5 + bw, by + 2, bw, 9, "删除", has, "layer:del");
        button(g, x + 3, by + 12, bw, 9, "上移", has, "layer:up");
        button(g, x + 5 + bw, by + 12, bw, 9, "下移", has, "layer:down");
    }

    private void drawParamColumn(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Ui.frame(g, x, y, w, h, Ui.PANEL_BG2, Ui.BORDER);
        Layer layer = layerOrNull();
        String title = layer == null ? "参数 · 未选择" : "参数 · 第 " + (this.selected + 1) + " 层 · " + layer.preset.zh;
        Ui.text(g, this.font, Ui.fit(this.font, title, w - 8), x + 4, y + 3, Ui.ACCENT2);
        int listY = y + 14;
        int listH = h - 16;
        this.paramAreaY = listY;
        this.paramAreaH = listH;
        if (layer == null) {
            Ui.text(g, this.font, "点击左侧预设添加一层", x + 6, listY + 4, Ui.TEXT_DIM);
            this.maxParamScroll = 0;
            return;
        }
        int innerX = x + 4;
        int innerW = w - 10;
        int lineH = 12;
        int labelW = Math.min(52, Math.max(34, innerW / 4));
        int contentHeight = paramContentHeight();
        this.maxParamScroll = Math.max(0, contentHeight - listH);
        if (this.paramScroll > this.maxParamScroll) {
            this.paramScroll = this.maxParamScroll;
        }
        g.enableScissor(x + 1, listY, x + w - 1, listY + listH);
        int ry = listY - this.paramScroll;

        // preset row
        ry = section(g, innerX, ry, innerW, "基础");
        rowText(g, innerX, ry, innerW, labelW, "预设", layer.preset.zh);
        ry += lineH;
        ry = cycleRow(g, innerX, ry, innerW, labelW, "粒子", layer.particle().zh + " / " + layer.particle().en, "ptype:prev", "ptype:next");
        ry = cycleRow(g, innerX, ry, innerW, labelW, "颜色", layer.colorMode.zh, "cmode:prev", "cmode:next");
        ry = colorRow(g, innerX, ry, innerW, labelW, layer);
        ry = numRow(g, innerX, ry, innerW, labelW, "透明度", "ALPHA", 0.05, 2, layer.alpha);

        ry = section(g, innerX, ry, innerW, "几何");
        ry = numRow(g, innerX, ry, innerW, labelW, "半径", "SCALE", 0.25, 2, layer.scale);
        ry = numRow(g, innerX, ry, innerW, labelW, "数量", "COUNT", 20, 0, layer.count);
        ry = numRow(g, innerX, ry, innerW, labelW, "粒子大小", "SIZE", 0.1, 2, layer.size);
        ry = numRow(g, innerX, ry, innerW, labelW, "随机抖动", "JITTER", 0.01, 2, layer.jitter);
        ry = numRow(g, innerX, ry, innerW, labelW, "厚度", "THICK", 0.05, 2, layer.thickness);

        ry = section(g, innerX, ry, innerW, "运动");
        ry = cycleRow(g, innerX, ry, innerW, labelW, "运动", layer.motion.zh, "motion:prev", "motion:next");
        ry = numRow(g, innerX, ry, innerW, labelW, "强度", "SPEED", 0.1, 2, layer.speed);
        ry = numRow(g, innerX, ry, innerW, labelW, "运动量", "MAMT", 0.1, 2, layer.motionAmount);

        ry = section(g, innerX, ry, innerW, "时间与坐标");
        ry = numRow(g, innerX, ry, innerW, labelW, "寿命", "LIFE", 20, 0, layer.life);
        ry = numRow(g, innerX, ry, innerW, labelW, "延迟", "DELAY", 5, 0, layer.delay);
        ry = numRow(g, innerX, ry, innerW, labelW, "绘制时长", "DRAW", 5, 0, layer.drawTicks);
        ry = numRow(g, innerX, ry, innerW, labelW, "偏移 X", "X", 0.5, 2, layer.offX);
        ry = numRow(g, innerX, ry, innerW, labelW, "偏移 Y", "Y", 0.5, 2, layer.offY);
        ry = numRow(g, innerX, ry, innerW, labelW, "偏移 Z", "Z", 0.5, 2, layer.offZ);

        ry = section(g, innerX, ry, innerW, "状态");
        boolean hovered = isHover(innerX, ry, innerW, 11) && inParamArea();
        Ui.toggle(g, this.font, innerX, ry, innerW, 11, "启用本层", layer.enabled, hovered);
        hot("tgl:enabled", innerX, ry, innerW, 11);
        ry += 12;
        g.disableScissor();
        drawScrollBar(g, x + w - 3, listY, 2, listH, this.paramScroll, this.maxParamScroll, contentHeight);
    }

    private int paramContentHeight() {
        // 5 section headers (11px) + 19 rows (12px) + the enabled toggle row (12px).
        return 5 * 11 + 19 * 12 + 12;
    }

    private int section(GuiGraphicsExtractor g, int x, int y, int w, String title) {
        if (y + 10 > this.paramAreaY - 20 && y < this.paramAreaY + this.paramAreaH + 20) {
            g.fill(x, y + 5, x + w, y + 6, 0x334A5C80);
            Ui.text(g, this.font, title, x, y, 0xFF7FA6C8);
        }
        return y + 11;
    }

    private void rowText(GuiGraphicsExtractor g, int x, int y, int w, int labelW, String label, String value) {
        if (!inParamView(y)) {
            return;
        }
        Ui.text(g, this.font, label, x, y + 1, Ui.TEXT_DIM);
        Ui.text(g, this.font, Ui.fit(this.font, value, w - labelW), x + labelW, y + 1, Ui.TEXT);
    }

    private int cycleRow(GuiGraphicsExtractor g, int x, int y, int w, int labelW, String label, String value, String prevId, String nextId) {
        if (!inParamView(y)) {
            return y + 12;
        }
        Ui.text(g, this.font, label, x, y + 1, Ui.TEXT_DIM);
        int bx = x + labelW;
        int bw = w - labelW;
        int arrow = 10;
        boolean hp = isHover(bx, y, arrow, 10) && inParamArea();
        boolean hn = isHover(bx + bw - arrow, y, arrow, 10) && inParamArea();
        Ui.button(g, this.font, bx, y, arrow, 10, "<", hp, true);
        Ui.button(g, this.font, bx + bw - arrow, y, arrow, 10, ">", hn, true);
        String fitted = Ui.fit(this.font, value, bw - arrow * 2 - 4);
        Ui.text(g, this.font, fitted, bx + arrow + 2, y + 1, 0xFFFFFFFF);
        hot(prevId, bx, y, arrow, 10);
        hot(nextId, bx + bw - arrow, y, arrow, 10);
        return y + 12;
    }

    private int colorRow(GuiGraphicsExtractor g, int x, int y, int w, int labelW, Layer layer) {
        if (!inParamView(y)) {
            return y + 12;
        }
        Ui.text(g, this.font, "色块", x, y + 1, Ui.TEXT_DIM);
        int bx = x + labelW;
        int sw = 18;
        boolean h1 = isHover(bx, y, sw, 10) && inParamArea();
        boolean h2 = isHover(bx + sw + 3, y, sw, 10) && inParamArea();
        Ui.swatch(g, bx, y, sw, 10, layer.color1, h1);
        Ui.swatch(g, bx + sw + 3, y, sw, 10, layer.color2, h2);
        hot("col:1", bx, y, sw, 10);
        hot("col:2", bx + sw + 3, y, sw, 10);
        if (layer.colorMode == ColorMode.SOLID) {
            Ui.text(g, this.font, "单色", bx + sw * 2 + 8, y + 1, Ui.TEXT_DIM);
        } else if (layer.colorMode == ColorMode.GRADIENT) {
            Ui.text(g, this.font, "起点 / 终点", bx + sw * 2 + 8, y + 1, Ui.TEXT_DIM);
        } else {
            Ui.text(g, this.font, "彩虹", bx + sw * 2 + 8, y + 1, Ui.TEXT_DIM);
        }
        return y + 12;
    }

    private int numRow(GuiGraphicsExtractor g, int x, int y, int w, int labelW, String label, String field, double step, int decimals, double value) {
        if (!inParamView(y)) {
            return y + 12;
        }
        Ui.text(g, this.font, label, x, y + 1, Ui.TEXT_DIM);
        int bx = x + labelW;
        int bw = w - labelW;
        int btn = 10;
        int vw = Math.min(92, Math.max(26, bw - btn * 2 - 4));
        boolean hm = isHover(bx, y, btn, 10) && inParamArea();
        boolean hp = isHover(bx + btn + vw + 2, y, btn, 10) && inParamArea();
        Ui.button(g, this.font, bx, y, btn, 10, "-", hm, true);
        Ui.button(g, this.font, bx + btn + vw + 2, y, btn, 10, "+", hp, true);
        boolean editing = field.equals(this.editKey);
        String text = editing ? this.editBuffer : formatField(field, value, decimals);
        drawValueBox(g, bx + btn + 1, y, vw, 10, field, text, 0);
        hot("f:" + field + ":-1", bx, y, btn, 10);
        hot("f:" + field + ":1", bx + btn + vw + 2, y, btn, 10);
        hot("e:" + field, bx + btn + 1, y, vw, 10);
        return y + 12;
    }

    private String formatField(String field, double value, int decimals) {
        if (decimals <= 0) {
            return Long.toString(Math.round(value));
        }
        return Ui.fmt(value, decimals);
    }

    private void drawValueBox(GuiGraphicsExtractor g, int x, int y, int w, int h, String field, String text, int leftPad) {
        boolean editing = field.equals(this.editKey);
        g.fill(x, y, x + w, y + h, editing ? 0xFF102030 : 0xFF1A1F2B);
        g.fill(x, y, x + w, y + 1, editing ? Ui.ACCENT : 0xFF2E3648);
        g.fill(x, y + h - 1, x + w, y + h, editing ? Ui.ACCENT : 0xFF2E3648);
        g.fill(x, y, x + 1, y + h, editing ? Ui.ACCENT : 0xFF2E3648);
        g.fill(x + w - 1, y, x + w, y + h, editing ? Ui.ACCENT : 0xFF2E3648);
        String fitted = Ui.fit(this.font, text, w - 4 - leftPad);
        if (editing && this.editSelectAll && !fitted.isEmpty()) {
            g.fill(x + 2 + leftPad, y + 1, x + 2 + leftPad + this.font.width(fitted), y + h - 1, 0x664F86B8);
        }
        Ui.text(g, this.font, fitted, x + 2 + leftPad, y + (h - this.font.lineHeight) / 2, editing ? 0xFFFFFFFF : Ui.TEXT);
        if (editing && !this.editSelectAll) {
            int caretX = x + 2 + leftPad + this.font.width(text.substring(0, Math.min(this.editCursor, text.length())));
            g.fill(caretX, y + 2, caretX + 1, y + h - 2, Ui.ACCENT);
        }
    }

    private void drawFooter(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        int rowH = 15;
        // origin row
        int oy = y;
        Ui.text(g, this.font, "原点", x, oy + 3, Ui.TEXT_DIM);
        int bx = x + 24;
        int bw = 40;
        for (OriginMode mode : OriginMode.values()) {
            boolean active = this.scene.originMode == mode;
            boolean hov = isHover(bx, oy, bw, 13);
            int fill = active ? Ui.BTN_ACTIVE : (hov ? Ui.BTN_HOVER : Ui.BTN);
            Ui.frame(g, bx, oy, bw, 13, fill, active ? Ui.ACCENT : Ui.BORDER);
            String label = mode.zh;
            Ui.text(g, this.font, label, bx + (bw - this.font.width(label)) / 2, oy + 2, active ? 0xFFFFFFFF : Ui.TEXT_DIM);
            hot("origin:" + mode.name(), bx, oy, bw, 13);
            bx += bw + 3;
        }
        if (this.scene.originMode == OriginMode.MANUAL) {
            bx += 6;
            bx = manualField(g, bx, oy, "X", "M_X", this.scene.manualX, 34);
            bx = manualField(g, bx, oy, "Y", "M_Y", this.scene.manualY, 34);
            bx = manualField(g, bx, oy, "Z", "M_Z", this.scene.manualZ, 34);
        } else {
            String hint = switch (this.scene.originMode) {
                case PLAYER -> "眼睛前方 2.6 格";
                case FEET -> "站在脚下位置";
                case CROSSHAIR -> "取准星命中点";
                default -> "";
            };
            Ui.text(g, this.font, hint, bx + 4, oy + 3, Ui.TEXT_DIM);
        }

        // action row
        int ay = y + rowH;
        int abx = x;
        abx = actionButton(g, abx, ay, 40, "生成", "act:spawn", Ui.OK);
        abx = actionButton(g, abx, ay, 40, Runner.isLooping() ? "循环中" : "循环", "act:loop", Runner.isLooping() ? Ui.ACCENT : Ui.TEXT);
        abx = actionButton(g, abx, ay, 36, "停止", "act:stop", Ui.WARN);
        abx = actionButton(g, abx, ay, 36, "清空", "act:clear", Ui.ERR);
        abx = actionButton(g, abx, ay, 36, "保存", "act:save", Ui.TEXT);
        abx = actionButton(g, abx, ay, 36, "读取", "act:load", Ui.TEXT);
        abx = actionButton(g, abx, ay, 46, "烟花秀", "act:fireworks", Ui.ACCENT2);
        abx = actionButton(g, abx, ay, 36, "帮助", "act:help", Ui.TEXT);
        abx = actionButton(g, abx, ay, 36, "关闭", "act:close", Ui.TEXT);

        Ui.text(g, this.font, "间隔", x + w - 66, ay + 3, Ui.TEXT_DIM);
        int vx = x + w - 34;
        int vw = 34;
        boolean editing = "LOOP".equals(this.editKey);
        drawValueBox(g, vx, ay, vw, 13, "LOOP", editing ? this.editBuffer : Integer.toString(this.scene.loopInterval), 0);
        hot("e:LOOP", vx, ay, vw, 13);
    }

    private int manualField(GuiGraphicsExtractor g, int x, int y, String label, String field, double value, int w) {
        Ui.text(g, this.font, label, x, y + 3, Ui.TEXT_DIM);
        int vx = x + 9;
        boolean editing = field.equals(this.editKey);
        drawValueBox(g, vx, y, w, 13, field, editing ? this.editBuffer : Ui.fmt(value, 1), 0);
        hot("e:" + field, vx, y, w, 13);
        return vx + w + 4;
    }

    private int actionButton(GuiGraphicsExtractor g, int x, int y, int w, String label, String id, int color) {
        boolean hov = isHover(x, y, w, 15);
        Ui.frame(g, x, y, w, 15, hov ? Ui.BTN_HOVER : Ui.BTN, hov ? Ui.ACCENT : Ui.BORDER);
        Ui.text(g, this.font, label, x + (w - this.font.width(label)) / 2, y + 3, color);
        hot(id, x, y, w, 15);
        return x + w + 4;
    }

    private void drawScrollBar(GuiGraphicsExtractor g, int x, int y, int w, int h, int scroll, int maxScroll, int total) {
        if (maxScroll <= 0 || total <= 0) {
            return;
        }
        g.fill(x, y, x + w, y + h, 0x33000000);
        int barH = Math.max(8, (int) ((long) h * h / total));
        int barY = y + (int) ((long) (h - barH) * scroll / maxScroll);
        g.fill(x, barY, x + w, barY + barH, Ui.BORDER_LIGHT);
    }

    private void drawLoadDialog(GuiGraphicsExtractor g) {
        int w = Math.min(220, this.width - 40);
        int h = Math.min(180, this.height - 40);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        Ui.frame(g, x, y, w, h, 0xF0181E2B, Ui.ACCENT);
        Ui.text(g, this.font, "读取场景", x + 6, y + 5, Ui.ACCENT);
        Ui.text(g, this.font, "配置目录: config/particlepanel/scenes", x + 6, y + 16, Ui.TEXT_DIM);
        if (this.sceneFiles.isEmpty()) {
            Ui.text(g, this.font, "还没有保存过场景", x + 6, y + 32, Ui.WARN);
        }
        int listY = y + 28;
        int listH = h - 62;
        int rowH = 13;
        int total = this.sceneFiles.size() * rowH;
        int maxScroll = Math.max(0, total - listH);
        if (this.dialogScroll > maxScroll) {
            this.dialogScroll = maxScroll;
        }
        g.enableScissor(x + 1, listY, x + w - 1, listY + listH);
        int ry = listY - this.dialogScroll;
        for (int i = 0; i < this.sceneFiles.size(); i++) {
            String name = this.sceneFiles.get(i);
            boolean visible = ry + rowH > listY && ry < listY + listH;
            boolean hov = visible && isHover(x + 2, ry, w - 4, rowH - 1);
            if (visible) {
                if (hov) {
                    g.fill(x + 2, ry, x + w - 2, ry + rowH - 1, 0x553F6E8E);
                }
                Ui.text(g, this.font, Ui.fit(this.font, name, w - 10), x + 6, ry + 2, hov ? 0xFFFFFFFF : Ui.TEXT);
                hot("dlg:load:" + i, x + 2, ry, w - 4, rowH - 1);
            }
            ry += rowH;
        }
        g.disableScissor();
        drawScrollBar(g, x + w - 3, listY, 2, listH, this.dialogScroll, maxScroll, total);
        int by = y + h - 22;
        Ui.button(g, this.font, x + w / 2 - 30, by, 60, 15, "关闭", isHover(x + w / 2 - 30, by, 60, 15), true);
        hot("dlg:close", x + w / 2 - 30, by, 60, 15);
    }

    private void drawHelp(GuiGraphicsExtractor g) {
        int w = Math.min(360, this.width - 20);
        int h = Math.min(230, this.height - 20);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        Ui.frame(g, x, y, w, h, 0xF0181E2B, Ui.ACCENT);
        Ui.text(g, this.font, "粒子面板 使用说明", x + 8, y + 6, Ui.ACCENT);
        String[] lines = {
                "1. 左侧「预设库」点击任意预设，即可把它加入组合层。",
                "2. 中间「组合层」点击选中一层，勾选框控制启用。",
                "3. 右侧调整该层的坐标偏移、半径、数量、颜色和运动。",
                "4. 底部选择原点：面前 / 准星 / 自定义 / 脚下。",
                "5.「生成」立即释放一次；“循环”按间隔持续生成。",
                "6.「保存 / 读取」把组合存到 config/particlepanel/scenes。",
                "7. 「清空」移除本模组生成的所有粒子。",
                "",
                "提示：粒子仅在本客户端显示，不会发给其他玩家。",
                "面板打开时世界仍在运行，请注意周围安全。",
                "粒子数量过大可能掉帧，建议单场景不超过 6000。",
                "按 ESC 关闭面板、取消输入。"
        };
        int ly = y + 22;
        for (String line : lines) {
            Ui.text(g, this.font, Ui.fit(this.font, line, w - 16), x + 8, ly, Ui.TEXT);
            ly += 13;
        }
        Ui.button(g, this.font, x + w / 2 - 30, y + h - 22, 60, 15, "知道了", isHover(x + w / 2 - 30, y + h - 22, 60, 15), true);
        hot("dlg:close", x + w / 2 - 30, y + h - 22, 60, 15);
    }

    // ------------------------------------------------------------------
    // input
    // ------------------------------------------------------------------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) {
            return true;
        }
        double mx = event.x();
        double my = event.y();
        if (this.editKey != null) {
            commitEdit();
        }
        boolean dialog = this.loadOpen || this.helpOpen;
        for (int i = this.hots.size() - 1; i >= 0; i--) {
            Hot hot = this.hots.get(i);
            boolean dialogHot = hot.id.startsWith("dlg:");
            if (dialog != dialogHot) {
                continue;
            }
            if (mx >= hot.x && mx < hot.x + hot.w && my >= hot.y && my < hot.y + hot.h) {
                action(hot.id);
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int delta = (int) Math.round(scrollY * 12);
        if (this.loadOpen) {
            this.dialogScroll = Math.max(0, this.dialogScroll - delta);
            return true;
        }
        if (this.helpOpen) {
            return true;
        }
        if (this.mouseInPreset()) {
            this.presetScroll = clamp(this.presetScroll - delta, 0, this.maxPresetScroll);
            return true;
        }
        if (this.mouseInLayerList()) {
            this.layerScroll = clamp(this.layerScroll - delta, 0, this.maxLayerScroll);
            return true;
        }
        if (this.mouseInParam()) {
            this.paramScroll = clamp(this.paramScroll - delta, 0, this.maxParamScroll);
            return true;
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (this.editKey != null) {
            switch (key) {
                case KEY_ESC -> {
                    cancelEdit();
                    return true;
                }
                case KEY_ENTER, KEY_TAB -> {
                    commitEdit();
                    return true;
                }
                case KEY_BACKSPACE -> {
                    if (this.editSelectAll) {
                        this.editBuffer = "";
                        this.editCursor = 0;
                        this.editSelectAll = false;
                    } else if (this.editCursor > 0) {
                        this.editBuffer = this.editBuffer.substring(0, this.editCursor - 1) + this.editBuffer.substring(this.editCursor);
                        this.editCursor--;
                    }
                    return true;
                }
                case KEY_DELETE -> {
                    if (this.editSelectAll) {
                        this.editBuffer = "";
                        this.editCursor = 0;
                        this.editSelectAll = false;
                    } else if (this.editCursor < this.editBuffer.length()) {
                        this.editBuffer = this.editBuffer.substring(0, this.editCursor) + this.editBuffer.substring(this.editCursor + 1);
                    }
                    return true;
                }
                case KEY_LEFT -> {
                    this.editSelectAll = false;
                    this.editCursor = Math.max(0, this.editCursor - 1);
                    return true;
                }
                case KEY_RIGHT -> {
                    this.editSelectAll = false;
                    this.editCursor = Math.min(this.editBuffer.length(), this.editCursor + 1);
                    return true;
                }
                case KEY_HOME -> {
                    this.editSelectAll = false;
                    this.editCursor = 0;
                    return true;
                }
                case KEY_END -> {
                    this.editSelectAll = false;
                    this.editCursor = this.editBuffer.length();
                    return true;
                }
                default -> {
                    return true;
                }
            }
        }
        if (event.isEscape()) {
            if (this.loadOpen) {
                this.loadOpen = false;
                return true;
            }
            if (this.helpOpen) {
                this.helpOpen = false;
                return true;
            }
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (this.editKey != null) {
            char c = (char) event.codepoint();
            if (isAllowedChar(c) && this.editBuffer.length() < 24) {
                if (this.editSelectAll) {
                    this.editBuffer = "";
                    this.editCursor = 0;
                    this.editSelectAll = false;
                }
                this.editBuffer = this.editBuffer.substring(0, this.editCursor) + c + this.editBuffer.substring(this.editCursor);
                this.editCursor++;
            }
            return true;
        }
        return super.charTyped(event);
    }

    private static boolean isAllowedChar(char c) {
        return Character.isDigit(c) || c == '.' || c == '-' || c == '+' || c == ','
                || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == ' ' || c == '_' || c == '#';
    }

    // ------------------------------------------------------------------
    // actions
    // ------------------------------------------------------------------

    private void action(String id) {
        if (id.startsWith("dlg:")) {
            if (id.equals("dlg:close")) {
                this.loadOpen = false;
                this.helpOpen = false;
            } else if (id.startsWith("dlg:load:")) {
                int index = parseInt(id.substring("dlg:load:".length()), -1);
                if (index >= 0 && index < this.sceneFiles.size()) {
                    Scene loaded = SceneStore.load(this.sceneFiles.get(index));
                    if (loaded != null) {
                        this.scene = loaded;
                        this.selected = 0;
                        this.paramScroll = 0;
                        this.layerScroll = 0;
                        this.loadOpen = false;
                        if (Runner.isLooping()) {
                            Runner.startLoop(this.scene);
                        }
                        status("已读取场景：" + loaded.name);
                    } else {
                        status("读取失败");
                    }
                }
            }
            return;
        }
        if (id.startsWith("preset:")) {
            PresetKind kind = PresetKind.byIndex(parseInt(id.substring(7), 0));
            Layer layer = new Layer(kind);
            this.scene.layers.add(layer);
            this.selected = this.scene.layers.size() - 1;
            this.paramScroll = 0;
            status("已添加预设：" + kind.zh);
            return;
        }
        if (id.startsWith("layer:sel:")) {
            this.selected = parseInt(id.substring(10), 0);
            this.paramScroll = 0;
            return;
        }
        if (id.startsWith("layer:ena:")) {
            int index = parseInt(id.substring(10), -1);
            if (index >= 0 && index < this.scene.layers.size()) {
                Layer layer = this.scene.layers.get(index);
                layer.enabled = !layer.enabled;
            }
            return;
        }
        switch (id) {
            case "layer:dup" -> {
                Layer layer = layerOrNull();
                if (layer != null) {
                    this.scene.layers.add(this.selected + 1, layer.copy());
                    this.selected++;
                    status("已复制该层");
                }
                return;
            }
            case "layer:del" -> {
                if (layerOrNull() != null) {
                    this.scene.layers.remove(this.selected);
                    this.selected = Math.max(0, this.selected - 1);
                    status("已删除该层");
                }
                return;
            }
            case "layer:up" -> {
                if (this.selected > 0 && this.selected < this.scene.layers.size()) {
                    Layer layer = this.scene.layers.remove(this.selected);
                    this.scene.layers.add(this.selected - 1, layer);
                    this.selected--;
                }
                return;
            }
            case "layer:down" -> {
                if (this.selected >= 0 && this.selected < this.scene.layers.size() - 1) {
                    Layer layer = this.scene.layers.remove(this.selected);
                    this.scene.layers.add(this.selected + 1, layer);
                    this.selected++;
                }
                return;
            }
            default -> {
            }
        }
        if (id.startsWith("origin:")) {
            this.scene.originMode = OriginMode.valueOf(id.substring(7));
            return;
        }
        if (id.equals("tgl:enabled")) {
            Layer layer = layerOrNull();
            if (layer != null) {
                layer.enabled = !layer.enabled;
            }
            return;
        }
        Layer layer = layerOrNull();
        if (id.startsWith("ptype:")) {
            if (layer != null) {
                int count = ParticleCatalog.values().length;
                layer.particleType = ((layer.particleType + (id.endsWith("next") ? 1 : -1)) % count + count) % count;
            }
            return;
        }
        if (id.startsWith("motion:")) {
            if (layer != null) {
                if (id.endsWith("next")) {
                    layer.motion = layer.motion.next();
                } else {
                    MotionKind[] values = MotionKind.values();
                    layer.motion = values[(layer.motion.ordinal() - 1 + values.length) % values.length];
                }
            }
            return;
        }
        if (id.startsWith("cmode:")) {
            if (layer != null) {
                if (id.endsWith("next")) {
                    layer.colorMode = layer.colorMode.next();
                } else {
                    ColorMode[] values = ColorMode.values();
                    layer.colorMode = values[(layer.colorMode.ordinal() - 1 + values.length) % values.length];
                }
            }
            return;
        }
        if (id.startsWith("col:")) {
            if (layer != null) {
                boolean first = id.endsWith("1");
                int current = first ? layer.color1 : layer.color2;
                int next = nextPaletteColor(current);
                if (first) {
                    layer.color1 = next;
                } else {
                    layer.color2 = next;
                }
            }
            return;
        }
        if (id.startsWith("f:")) {
            String[] parts = id.split(":");
            if (parts.length == 3 && layer != null) {
                adjustField(parts[1], parseInt(parts[2], 1) * 1.0);
            }
            return;
        }
        if (id.startsWith("e:")) {
            startEdit(id.substring(2));
            return;
        }
        if (id.startsWith("act:")) {
            doAction(id.substring(4));
        }
    }

    private void doAction(String action) {
        Minecraft client = Minecraft.getInstance();
        switch (action) {
            case "spawn" -> {
                if (client.level == null || client.player == null) {
                    status("请先进入世界");
                    return;
                }
                Runner.clearError();
                Runner.spawnOnce(this.scene, client);
                String error = Runner.lastError();
                status(error != null ? error : "已生成：" + this.scene.totalParticles() + " 个粒子");
            }
            case "loop" -> {
                if (Runner.isLooping()) {
                    Runner.stopLoop();
                    status("已停止循环");
                } else {
                    if (client.level == null || client.player == null) {
                        status("请先进入世界");
                        return;
                    }
                    Runner.startLoop(this.scene);
                    status("开始循环，间隔 " + this.scene.loopInterval + " tick");
                }
            }
            case "stop" -> {
                Runner.stopLoop();
                status("已停止循环");
            }
            case "clear" -> {
                boolean wasLooping = Runner.isLooping();
                Runner.clearAll();
                status(wasLooping ? "已清空所有粒子，循环已停止" : "已清空所有粒子");
            }
            case "save" -> {
                this.scene.clampValues();
                boolean ok = SceneStore.save(this.scene);
                status(ok ? "已保存：" + SceneStore.sanitize(this.scene.name) : "保存失败");
            }
            case "load" -> {
                this.sceneFiles.clear();
                this.sceneFiles.addAll(SceneStore.list());
                this.dialogScroll = 0;
                this.loadOpen = true;
            }
            case "help" -> {
                com.particlepanel.ui.TutorialState.markSeen();
                net.minecraft.client.Minecraft.getInstance().setScreen(new com.particlepanel.ui.TutorialScreen());
            }
            case "fireworks" -> client.setScreen(new FireworkScreen());
            case "close" -> this.onClose();
            default -> {
            }
        }
    }

    private void adjustField(String field, double direction) {
        Layer layer = layerOrNull();
        switch (field) {
            case "NAME" -> {
                return;
            }
            case "LOOP" -> this.scene.loopInterval = (int) clamp(this.scene.loopInterval + direction * 10, 10, 1200);
            case "M_X" -> this.scene.manualX += direction;
            case "M_Y" -> this.scene.manualY += direction;
            case "M_Z" -> this.scene.manualZ += direction;
            default -> {
                if (layer == null) {
                    return;
                }
                switch (field) {
                    case "ALPHA" -> layer.alpha = clamp(layer.alpha + direction * 0.05, 0, 1);
                    case "SCALE" -> layer.scale = clamp(layer.scale + direction * 0.25, 0.05, 48);
                    case "COUNT" -> layer.count = (int) clamp(layer.count + direction * 20, 1, 4000);
                    case "SIZE" -> layer.size = clamp(layer.size + direction * 0.1, 0.1, 6);
                    case "JITTER" -> layer.jitter = clamp(layer.jitter + direction * 0.01, 0, 2);
                    case "THICK" -> layer.thickness = clamp(layer.thickness + direction * 0.05, 0, 1);
                    case "SPEED" -> layer.speed = clamp(layer.speed + direction * 0.1, 0, 8);
                    case "MAMT" -> layer.motionAmount = clamp(layer.motionAmount + direction * 0.1, 0, 4);
                    case "LIFE" -> layer.life = (int) clamp(layer.life + direction * 20, -1, 6000);
                    case "DELAY" -> layer.delay = (int) clamp(layer.delay + direction * 5, 0, 1200);
                    case "DRAW" -> layer.drawTicks = (int) clamp(layer.drawTicks + direction * 5, 0, 1200);
                    case "X" -> layer.offX += direction * 0.5;
                    case "Y" -> layer.offY += direction * 0.5;
                    case "Z" -> layer.offZ += direction * 0.5;
                    default -> {
                    }
                }
            }
        }
        // Keep scene-level values inside sane bounds even without a full clamp pass.
        this.scene.manualX = clamp(this.scene.manualX, -30000, 30000);
        this.scene.manualY = clamp(this.scene.manualY, -2048, 2048);
        this.scene.manualZ = clamp(this.scene.manualZ, -30000, 30000);
    }

    private void startEdit(String field) {
        Layer layer = layerOrNull();
        if (field.equals("NAME")) {
            this.editKey = field;
            this.editBuffer = this.scene.name;
        } else if (field.equals("LOOP")) {
            this.editKey = field;
            this.editBuffer = Integer.toString(this.scene.loopInterval);
        } else if (field.startsWith("M_")) {
            this.editKey = field;
            this.editBuffer = Ui.fmt(field.equals("M_X") ? this.scene.manualX : (field.equals("M_Y") ? this.scene.manualY : this.scene.manualZ), 1);
        } else if (layer != null) {
            this.editKey = field;
            this.editBuffer = currentFieldText(field, layer);
        }
        this.editCursor = this.editBuffer.length();
        this.editSelectAll = true;
    }

    private String currentFieldText(String field, Layer layer) {
        return switch (field) {
            case "ALPHA" -> Ui.fmt(layer.alpha, 2);
            case "SCALE" -> Ui.fmt(layer.scale, 2);
            case "COUNT" -> Integer.toString(layer.count);
            case "SIZE" -> Ui.fmt(layer.size, 2);
            case "JITTER" -> Ui.fmt(layer.jitter, 2);
            case "THICK" -> Ui.fmt(layer.thickness, 2);
            case "SPEED" -> Ui.fmt(layer.speed, 2);
            case "MAMT" -> Ui.fmt(layer.motionAmount, 2);
            case "LIFE" -> Integer.toString(layer.life);
            case "DELAY" -> Integer.toString(layer.delay);
            case "DRAW" -> Integer.toString(layer.drawTicks);
            case "X" -> Ui.fmt(layer.offX, 2);
            case "Y" -> Ui.fmt(layer.offY, 2);
            case "Z" -> Ui.fmt(layer.offZ, 2);
            default -> "";
        };
    }

    private void commitEdit() {
        if (this.editKey == null) {
            return;
        }
        String key = this.editKey;
        String text = this.editBuffer.trim();
        this.editKey = null;
        this.editSelectAll = false;
        Layer layer = layerOrNull();
        if (key.equals("NAME")) {
            if (!text.isBlank()) {
                this.scene.name = text;
            }
            return;
        }
        double value;
        try {
            value = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            status("无效数字：" + text);
            return;
        }
        switch (key) {
            case "LOOP" -> this.scene.loopInterval = (int) clamp(value, 10, 1200);
            case "M_X" -> this.scene.manualX = clamp(value, -30000, 30000);
            case "M_Y" -> this.scene.manualY = clamp(value, -2048, 2048);
            case "M_Z" -> this.scene.manualZ = clamp(value, -30000, 30000);
            default -> {
                if (layer == null) {
                    return;
                }
                switch (key) {
                    case "ALPHA" -> layer.alpha = clamp(value, 0, 1);
                    case "SCALE" -> layer.scale = clamp(value, 0.05, 48);
                    case "COUNT" -> layer.count = (int) clamp(value, 1, 4000);
                    case "SIZE" -> layer.size = clamp(value, 0.1, 6);
                    case "JITTER" -> layer.jitter = clamp(value, 0, 2);
                    case "THICK" -> layer.thickness = clamp(value, 0, 1);
                    case "SPEED" -> layer.speed = clamp(value, 0, 8);
                    case "MAMT" -> layer.motionAmount = clamp(value, 0, 4);
                    case "LIFE" -> layer.life = (int) clamp(value, -1, 6000);
                    case "DELAY" -> layer.delay = (int) clamp(value, 0, 1200);
                    case "DRAW" -> layer.drawTicks = (int) clamp(value, 0, 1200);
                    case "X" -> layer.offX = value;
                    case "Y" -> layer.offY = value;
                    case "Z" -> layer.offZ = value;
                    default -> {
                    }
                }
            }
        }
    }

    private void cancelEdit() {
        this.editKey = null;
        this.editSelectAll = false;
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private void hot(String id, int x, int y, int w, int h) {
        this.hots.add(new Hot(id, x, y, w, h));
    }

    private boolean isHover(int x, int y, int w, int h) {
        return this.mouseX >= x && this.mouseX < x + w && this.mouseY >= y && this.mouseY < y + h;
    }

    private boolean inList() {
        return this.mouseY >= this.presetListY && this.mouseY < this.presetListY + this.presetListH;
    }

    private boolean inLayerList() {
        return this.mouseY >= this.layerListY && this.mouseY < this.layerListY + this.layerListH;
    }

    private boolean inParamArea() {
        return this.mouseY >= this.paramAreaY && this.mouseY < this.paramAreaY + this.paramAreaH;
    }

    private boolean inParamView(int rowY) {
        return rowY + 13 > this.paramAreaY && rowY < this.paramAreaY + this.paramAreaH;
    }

    private boolean mouseInPreset() {
        return this.mouseY >= this.presetListY && this.mouseY < this.presetListY + this.presetListH;
    }

    private boolean mouseInLayerList() {
        return this.mouseY >= this.layerListY && this.mouseY < this.layerListY + this.layerListH;
    }

    private boolean mouseInParam() {
        return this.mouseY >= this.paramAreaY && this.mouseY < this.paramAreaY + this.paramAreaH;
    }

    private Layer layerOrNull() {
        if (this.selected >= 0 && this.selected < this.scene.layers.size()) {
            return this.scene.layers.get(this.selected);
        }
        return null;
    }

    private void button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean active, String id) {
        boolean hovered = active && isHover(x, y, w, h);
        Ui.button(g, this.font, x, y, w, h, label, hovered, active);
        if (active) {
            hot(id, x, y, w, h);
        }
    }

    private void status(String message) {
        this.status = message;
        this.statusTicks = 90;
    }

    private static int parseInt(String text, int fallback) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int clamp(int value, int min, int max) {
        return value < min ? min : (value > max ? max : value);
    }

    private static double clamp(double value, double min, double max) {
        return value < min ? min : (value > max ? max : value);
    }

    private static int nextPaletteColor(int current) {
        int index = 0;
        for (int i = 0; i < PALETTE.length; i++) {
            if (PALETTE[i] == (current & 0xFFFFFF)) {
                index = i;
                break;
            }
        }
        return PALETTE[(index + 1) % PALETTE.length];
    }

    // ------------------------------------------------------------------
    // development helpers (used by DevAutoTest only)
    // ------------------------------------------------------------------

    public boolean devClick(String id) {
        for (int i = this.hots.size() - 1; i >= 0; i--) {
            if (this.hots.get(i).id.equals(id)) {
                action(id);
                return true;
            }
        }
        return false;
    }

    public boolean devClickPrefix(String prefix) {
        for (int i = this.hots.size() - 1; i >= 0; i--) {
            if (this.hots.get(i).id.startsWith(prefix)) {
                action(this.hots.get(i).id);
                return true;
            }
        }
        return false;
    }

    public void devScrollParam(int delta) {
        this.paramScroll = clamp(this.paramScroll + delta, 0, this.maxParamScroll);
    }

    public void devType(String field, String text) {
        startEdit(field);
        this.editBuffer = text;
        this.editCursor = text.length();
        commitEdit();
    }

    /** Exercises the real keyboard input path (keyPressed / charTyped) for a field. */
    public String devTypeKeys(String field, String text) {
        startEdit(field);
        for (char c : text.toCharArray()) {
            charTyped(new CharacterEvent(c));
        }
        keyPressed(new KeyEvent(KEY_ENTER, 0, 0));
        Layer layer = layerOrNull();
        return layer == null ? "no-layer" : (field + "=" + currentFieldText(field, layer));
    }

    public String devSummary() {
        return "layers=" + this.scene.layers.size() + " sel=" + this.selected
                + " scroll=" + this.paramScroll + "/" + this.maxParamScroll
                + " presetHots=" + this.hots.stream().filter(h -> h.id.startsWith("preset:")).count();
    }

    private record Hot(String id, int x, int y, int w, int h) {
    }
}
