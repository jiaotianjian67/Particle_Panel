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
import com.particlepanel.viewport.EditorCamera;
import com.particlepanel.viewport.GizmoMath;
import com.particlepanel.viewport.GizmoRenderer;
import com.particlepanel.viewport.ViewportController;
import com.particlepanel.viewport.ViewportScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/**
 * The particle preset panel.
 *
 * <p>The whole UI is drawn with {@link GuiGraphicsExtractor} primitives. Hit boxes are
 * collected during drawing and consumed by the mouse handlers (immediate mode), which keeps
 * the layout logic in one place and avoids depending on the (fast moving) widget classes.</p>
 */
public class PanelScreen extends Screen implements ViewportScreen {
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

    private final ViewportController viewport = WorkspaceState.viewport(this, new LayerViewportAdapter());
    private final UiThemeDialog themeDialog = new UiThemeDialog();
    private final UiLayoutDialog layoutDialog = new UiLayoutDialog();
    private int presetCategory; // 0=全部, 1=基础几何, 2=螺旋流体, 3=天体特效
    private boolean presetGalleryOpen;
    private int presetGalleryScroll;
    private int presetGalleryMaxScroll;
    private int presetGalleryY;
    private int presetGalleryH;
    private boolean altOriginMode;
    private int topBarH = 15;
    private int presetAreaX;
    private int presetAreaW;
    private int layerAreaX;
    private int layerAreaW;
    private int paramAreaX;
    private int paramAreaW;

    private Layer snapLayer;
    private boolean snapDragOrigin;
    private double snapOrigX;
    private double snapOrigY;
    private double snapOrigZ;
    private OriginMode snapOrigMode;

    public PanelScreen() {
        super(Component.literal("粒子面板"));
        this.scene = WorkspaceState.particleScene();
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
    protected void init() {
        super.init();
        Minecraft client = Minecraft.getInstance();
        double[] base = Runner.resolveOrigin(client, this.scene);
        Layer layer = layerOrNull();
        Vec3 target = layer == null
                ? new Vec3(base[0], base[1], base[2])
                : new Vec3(base[0] + layer.offX, base[1] + layer.offY, base[2] + layer.offZ);
        EditorCamera.activate(client, target);
    }

    @Override
    public void removed() {
        EditorCamera.deactivate();
        super.removed();
    }

    @Override
    public void onClose() {
        WorkspaceState.dockLayout().mouseReleased(false);
        UiAnimator.clear();
        EditorCamera.deactivate();
        super.onClose();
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
    public int[] viewportRect() {
        return WorkspaceState.dockLayout().viewportRect();
    }

    @Override
    public boolean isPointInViewport(double mx, double my) {
        return !hasModalDialog() && WorkspaceState.dockLayout().isPointInViewport(mx, my);
    }

    @Override
    public boolean hasModalDialog() {
        return this.loadOpen || this.helpOpen || this.themeDialog.isOpen() || this.layoutDialog.isOpen() || this.presetGalleryOpen;
    }

    @Override
    public boolean isTextEditing() {
        return this.editKey != null || this.themeDialog.isEditingHex();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (hasModalDialog()) {
            graphics.fill(0, 0, this.width, this.height, 0x77000000);
        }
    }

    // ------------------------------------------------------------------
    // drawing
    // ------------------------------------------------------------------

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        try {
            UiAnimator.beginFrame();
            PresetPreviewAtlas.beginFrame();
            SystemFontRenderer.beginFrame();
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
            this.viewport.updateFrame(Minecraft.getInstance(), mouseX, mouseY, this.width, this.height);
            if (!hasModalDialog()) {
                boolean alt = ViewportController.isAltDown(Minecraft.getInstance()) || this.altOriginMode;
                this.viewport.drawOverlayHud(graphics, this.font, Minecraft.getInstance(),
                        alt ? "Alt移动场景原点" : "移动选中层");
            }
            if (this.loadOpen) {
                drawLoadDialog(graphics);
            }
            if (this.helpOpen) {
                drawHelp(graphics);
            }
            if (this.presetGalleryOpen) {
                drawPresetGallery(graphics);
            }
            if (this.layoutDialog.isOpen()) {
                this.layoutDialog.render(graphics, this.font, this.width, this.height, mouseX, mouseY, this::hot);
            }
            if (this.themeDialog.isOpen()) {
                this.themeDialog.render(graphics, this.font, this.width, this.height, mouseX, mouseY, this::hot);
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
        UiThemeConfig cfg = Ui.theme();
        DockLayoutManager dock = WorkspaceState.dockLayout();
        int tileGap = cfg.tileGapPx();
        int pad = 2;
        int topH = 15;
        int footerH = 29;
        this.topBarH = topH;
        boolean hidden = this.viewport.panelsHidden();
        dock.resolve(this.width, this.height, topH, footerH, tileGap, hidden);
        if (!hasModalDialog()) {
            dock.updateHover(this.mouseX, this.mouseY);
        }

        // Sleek Axiom-style top menu bar with two parallel equal-tier workspace tabs
        g.fill(0, 0, this.width, topH, cfg.topBarBg());
        g.fill(0, topH - 1, this.width, topH, cfg.border());

        int bx = 2;
        int tab1X = bx;
        bx = topTab(g, bx, 2, "粒子系统", "ws:particle", true);
        int tab1W = bx - tab1X - 2;
        bx = topTab(g, bx, 2, "烟花秀", "ws:firework", false);
        Ui.slidingIndicator(g, "ind:wsTab", tab1X + 3, Math.max(8, tab1W - 6), topH - 2, 2, cfg.accent2());
        g.fill(bx, 2, bx + 1, topH - 2, cfg.border());
        bx += 4;

        int nameW = Math.min(72, Math.max(42, this.width / 11));
        boolean editingName = "NAME".equals(this.editKey);
        drawValueBox(g, bx, 2, nameW, 11, "NAME", editingName ? this.editBuffer : this.scene.name, 0);
        hot("e:NAME", bx, 2, nameW, 11);
        bx += nameW + 4;

        bx = topPill(g, bx, 2, "外观", "vp:theme", this.themeDialog.isOpen());
        bx = topPill(g, bx, 2, "布局", "vp:layout", this.layoutDialog.isOpen());
        boolean altMode = ViewportController.isAltDown(Minecraft.getInstance()) || this.altOriginMode;
        bx = topPill(g, bx, 2, altMode ? "轴:原点(Alt)" : "轴:层", "vp:origin", altMode);
        bx = topPill(g, bx, 2, "聚焦F", "vp:focus", false);
        bx = topPill(g, bx, 2, hidden ? "显UI" : "隐UI", "vp:tab", hidden);

        boolean colLib = dock.isCollapsed(UiLayoutConfig.DockId.LIBRARY);
        boolean colTl = dock.isCollapsed(UiLayoutConfig.DockId.TIMELINE);
        boolean colIns = dock.isCollapsed(UiLayoutConfig.DockId.INSPECTOR);
        int rightCtrlX = this.width - 70;
        topPill(g, rightCtrlX, 2, colLib ? "+左" : "左", "vp:cl", !colLib);
        topPill(g, rightCtrlX + 18, 2, colTl ? "+下" : "下", "vp:cb", !colTl);
        topPill(g, rightCtrlX + 36, 2, colIns ? "+右" : "右", "vp:cr", !colIns);
        topPill(g, rightCtrlX + 54, 2, "×", "act:close", false);

        String info = this.statusTicks > 0 ? this.status
                : ("粒子 " + Runner.trackedCount() + "/" + this.scene.totalParticles()
                + (Runner.isLooping() ? " · 循环" : ""));
        int infoColor = this.statusTicks > 0 ? cfg.warn() : cfg.textDim();
        int infoAvail = rightCtrlX - bx - 6;
        if (infoAvail > 24) {
            String infoText = Ui.fit(this.font, info, infoAvail);
            Ui.text(g, this.font, infoText, rightCtrlX - 4 - Ui.textWidth(this.font, infoText), 4, infoColor);
        }

        // Draw docked panels first, then floating panels so floating frames stack cleanly above
        UiLayoutConfig.LayoutSnapshot snap = UiLayoutConfig.get().active();
        for (int pass = 0; pass < 2; pass++) {
            boolean drawFloating = (pass == 1);
            for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
                boolean isFloating = snap.get(id).zone == UiLayoutConfig.DockZone.FLOATING;
                if (isFloating != drawFloating) {
                    continue;
                }
                int[] r = dock.rect(id);
                if (r[2] <= 0 || r[3] <= 0) {
                    if (id == UiLayoutConfig.DockId.LIBRARY) {
                        this.presetAreaW = 0;
                        this.presetListH = 0;
                    } else if (id == UiLayoutConfig.DockId.INSPECTOR) {
                        this.paramAreaW = 0;
                        this.paramAreaH = 0;
                    } else {
                        this.layerAreaW = 0;
                        this.layerListH = 0;
                    }
                    continue;
                }
                g.enableScissor(r[0], r[1], r[0] + r[2], r[1] + r[3]);
                switch (id) {
                    case LIBRARY -> {
                        this.presetAreaX = r[0];
                        this.presetAreaW = r[2];
                        drawPresetColumn(g, r[0], r[1], r[2], r[3]);
                    }
                    case INSPECTOR -> {
                        this.paramAreaX = r[0];
                        this.paramAreaW = r[2];
                        drawParamColumn(g, r[0], r[1], r[2], r[3]);
                    }
                    case TIMELINE -> {
                        this.layerAreaX = r[0];
                        this.layerAreaW = r[2];
                        drawLayerColumn(g, r[0], r[1], r[2], r[3]);
                    }
                }
                g.disableScissor();
            }
        }
        if (!hidden) {
            int fy = this.height - footerH;
            Ui.roundedFill(g, 0, fy, this.width, footerH, 0, cfg.topBarBg());
            g.fill(0, fy, this.width, fy + 1, cfg.border());
            drawFooter(g, pad, fy + 2, this.width - pad * 2, footerH - 3);
            dock.renderOverlay(g, this.font);
        }
    }

    private int topTab(GuiGraphicsExtractor g, int x, int y, String label, String id, boolean active) {
        UiThemeConfig cfg = Ui.theme();
        int w = Ui.textWidth(this.font, label) + 10;
        boolean hov = isHover(x, y, w, 11);
        float hovT = UiAnimator.hoverLevel("tab:" + id, hov);
        int fill = active ? cfg.headerBg(true) : Ui.lerpColor(0x00000000, cfg.btnFill(true, true), hovT);
        int border = active ? cfg.accent() : Ui.lerpColor(cfg.border(), cfg.borderHover(), hovT);
        Ui.roundedFrame(g, x, y, w, 11, cfg.controlRadius(11), fill, border);
        Ui.text(g, this.font, label, x + 5, y + 2, active ? 0xFFFFFFFF : Ui.lerpColor(cfg.textDim(), 0xFFFFFFFF, hovT * 0.7));
        hot(id, x, y, w, 11);
        return x + w + 2;
    }

    private int topPill(GuiGraphicsExtractor g, int x, int y, String label, String id, boolean active) {
        int w = Ui.textWidth(this.font, label) + 6;
        boolean hov = isHover(x, y, w, 11);
        Ui.button(g, this.font, x, y, w, 11, label, hov, true, active);
        hot(id, x, y, w, 11);
        return x + w + 2;
    }

    private static final String[] PRESET_CAT_NAMES = {"全部", "基础几何", "螺旋流体", "天体特效"};

    private List<PresetKind> filteredPresets() {
        if (this.presetCategory <= 0) {
            return List.of(PresetKind.values());
        }
        List<PresetKind> out = new ArrayList<>();
        for (PresetKind k : PresetKind.values()) {
            int cat = switch (k) {
                case SPHERE, RING, HEART, STAR, SNOWFLAKE, CUBE -> 1;
                case HELIX, DNA, WAVE, TORNADO, VORTEX -> 2;
                case GALAXY, FIREWORK, ORBIT -> 3;
            };
            if (cat == this.presetCategory) {
                out.add(k);
            }
        }
        return out;
    }

    private void drawPresetColumn(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        UiThemeConfig cfg = Ui.theme();
        Ui.dockPanel(g, x, y, w, h, true);
        Ui.dockHeader(g, this.font, x + 1, y + 1, w - 2, 12, "预设库", true, true);
        int galW = 24;
        Ui.button(g, this.font, x + w - 2 - galW, y + 1, galW, 11, "图库",
                isHover(x + w - 2 - galW, y + 1, galW, 11), true, this.presetGalleryOpen);
        hot("pcat:gallery", x + w - 2 - galW, y + 1, galW, 11);

        List<PresetKind> list = filteredPresets();
        int catY = y + 14;
        int btn = 11;
        Ui.button(g, this.font, x + 2, catY, btn, 10, "<", isHover(x + 2, catY, btn, 10), true);
        Ui.button(g, this.font, x + w - 2 - btn, catY, btn, 10, ">", isHover(x + w - 2 - btn, catY, btn, 10), true);
        String catLabel = PRESET_CAT_NAMES[Math.max(0, Math.min(PRESET_CAT_NAMES.length - 1, this.presetCategory))] + " (" + list.size() + ")";
        Ui.text(g, this.font, Ui.fit(this.font, catLabel, w - 28), x + 15, catY + 1, cfg.text());
        hot("pcat:prev", x + 2, catY, btn, 10);
        hot("pcat:next", x + w - 2 - btn, catY, btn, 10);

        int listY = catY + 12;
        int listH = h - (listY - y) - 2;
        this.presetListY = listY;
        this.presetListH = listH;
        int rowH = 21;
        int total = list.size() * rowH;
        this.maxPresetScroll = Math.max(0, total - listH);
        if (this.presetScroll > this.maxPresetScroll) {
            this.presetScroll = this.maxPresetScroll;
        }
        int thumbW = 30;
        int thumbH = 17;
        int rowR = cfg.microRadius(rowH);
        g.enableScissor(x + 1, listY, x + w - 1, listY + listH);
        int ry = listY - this.presetScroll;
        for (PresetKind kind : list) {
            boolean visible = ry + rowH > listY && ry < listY + listH;
            boolean hovered = visible && isHover(x + 1, ry, w - 5, rowH - 1) && inList();
            float hovT = visible ? UiAnimator.hoverLevel("prow:" + kind.ordinal(), hovered) : 0.0f;
            if (visible && hovT > 0.02f) {
                Ui.roundedFill(g, x + 2, ry, w - 5, rowH - 1, rowR, UiAnimator.withAlpha(cfg.rowHoverFill(), hovT));
            }
            if (visible) {
                int tx = x + 3;
                int ty = ry + 2;
                PresetPreviewAtlas.drawParticle(g, kind, tx, ty, thumbW, thumbH);
                Ui.text(g, this.font, Ui.fit(this.font, kind.zh, w - thumbW - 18), tx + thumbW + 4, ry + 2, hovered ? 0xFFFFFFFF : cfg.text());
                Ui.text(g, this.font, Ui.fit(this.font, kind.en, w - thumbW - 18), tx + thumbW + 4, ry + 11, cfg.textDim());
                Ui.text(g, this.font, "+", x + w - 9, ry + 5, hovered ? cfg.ok() : cfg.textDim());
                hot("preset:" + kind.ordinal(), x + 1, ry, w - 2, rowH - 1);
                hot("pcat:preview:" + kind.ordinal(), tx, ty, thumbW, thumbH);
            }
            ry += rowH;
        }
        g.disableScissor();
        drawScrollBar(g, x + w - 3, listY, 2, listH, this.presetScroll, this.maxPresetScroll, total);
    }

    private void drawLayerColumn(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        UiThemeConfig cfg = Ui.theme();
        Ui.dockPanel(g, x, y, w, h, false);
        Ui.dockHeader(g, this.font, x + 1, y + 1, w - 2, 12, "组合层 " + this.scene.layers.size(), false, true);

        boolean has = layerOrNull() != null;
        int opX = w >= 180 ? (x + 68) : (x + Math.max(36, w - 104));
        if (w >= 145) {
            button(g, opX, y + 1, 24, 11, "复制", has, "layer:dup");
            button(g, opX + 26, y + 1, 24, 11, "删除", has, "layer:del");
            button(g, opX + 52, y + 1, 24, 11, "上移", has, "layer:up");
            button(g, opX + 78, y + 1, 24, 11, "下移", has, "layer:down");
        } else {
            button(g, x + w - 52, y + 1, 24, 11, "复制", has, "layer:dup");
            button(g, x + w - 26, y + 1, 24, 11, "删除", has, "layer:del");
        }

        int listY = y + 14;
        int listH = Math.max(16, h - 15);
        this.layerListY = listY;
        this.layerListH = listH;
        int cardW = Math.min(92, Math.max(70, w - 10));
        int cardH = 14;
        int cols = Math.max(1, (w - 8) / (cardW + 3));
        int rowCount = (this.scene.layers.size() + cols - 1) / cols;
        int total = rowCount * (cardH + 2);
        this.maxLayerScroll = Math.max(0, total - listH);
        if (this.layerScroll > this.maxLayerScroll) {
            this.layerScroll = this.maxLayerScroll;
        }
        int cardR = Math.min(cfg.cardRadius(), cfg.controlRadius(cardH));
        g.enableScissor(x + 1, listY, x + w - 1, listY + listH);
        for (int i = 0; i < this.scene.layers.size(); i++) {
            Layer layer = this.scene.layers.get(i);
            int col = i % cols;
            int row = i / cols;
            int rx = x + 4 + col * (cardW + 3);
            int ry = listY + row * (cardH + 2) - this.layerScroll;
            boolean visible = ry + cardH > listY && ry < listY + listH;
            if (!visible) {
                continue;
            }
            boolean hovered = isHover(rx, ry, cardW, cardH) && inLayerList();
            boolean sel = i == this.selected;
            float hovT = UiAnimator.hoverLevel("lcard:" + i, hovered);
            int cardFill = sel ? cfg.rowSelectedFill() : Ui.lerpColor(cfg.panelBgElevated(), cfg.rowHoverFill(), hovT);
            Ui.roundedFrame(g, rx, ry, cardW, cardH, cardR,
                    cardFill, sel ? cfg.accent() : Ui.lerpColor(cfg.border(), cfg.borderHover(), hovT));
            int box = 8;
            int bx = rx + 3;
            int by = ry + 3;
            int br = cfg.microRadius(box);
            RoundedRectRenderer.drawFrame(g, bx, by, box, box, br,
                    layer.enabled ? 0xFF18301F : cfg.inputBg(false), layer.enabled ? cfg.ok() : cfg.border());
            if (layer.enabled) {
                RoundedRectRenderer.drawFill(g, bx + 2, by + 2, box - 4, box - 4, Math.max(0, br - 1), cfg.ok());
            }
            String label = (i + 1) + "." + layer.preset.zh;
            Ui.text(g, this.font, Ui.fit(this.font, label, cardW - box - 8), bx + box + 3, ry + 3,
                    layer.enabled ? cfg.text() : cfg.textDim());
            hot("layer:sel:" + i, rx, ry, cardW, cardH);
            hot("layer:ena:" + i, bx, by, box, box);
        }
        g.disableScissor();
        drawScrollBar(g, x + w - 3, listY, 2, listH, this.layerScroll, this.maxLayerScroll, total);
    }

    private void drawParamColumn(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        UiThemeConfig cfg = Ui.theme();
        Ui.dockPanel(g, x, y, w, h, false);
        Layer layer = layerOrNull();
        String title = layer == null ? "参数 · 未选择" : "参数 · 层" + (this.selected + 1) + " · " + layer.preset.zh;
        Ui.dockHeader(g, this.font, x + 1, y + 1, w - 2, 12, title, true, true);
        int listY = y + 14;
        int listH = h - 15;
        this.paramAreaY = listY;
        this.paramAreaH = listH;
        if (layer == null) {
            Ui.text(g, this.font, "点击左侧预设添加一层", x + 6, listY + 4, cfg.textDim());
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
            Ui.sectionHeader(g, this.font, x, y, w, 10, title);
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
        int arrow = 12;
        boolean hp = isHover(bx, y, arrow, 11) && inParamArea();
        boolean hn = isHover(bx + bw - arrow, y, arrow, 11) && inParamArea();
        Ui.button(g, this.font, bx, y, arrow, 11, "<", hp, true);
        Ui.button(g, this.font, bx + bw - arrow, y, arrow, 11, ">", hn, true);
        String fitted = Ui.fit(this.font, value, bw - arrow * 2 - 4);
        Ui.text(g, this.font, fitted, bx + arrow + 2, y + 1, 0xFFFFFFFF);
        hot(prevId, bx, y, arrow, 11);
        hot(nextId, bx + bw - arrow, y, arrow, 11);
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
        int btn = 12;
        int vw = Math.min(90, Math.max(22, bw - btn * 2 - 4));
        boolean hm = isHover(bx, y, btn, 11) && inParamArea();
        boolean hp = isHover(bx + btn + vw + 2, y, btn, 11) && inParamArea();
        Ui.button(g, this.font, bx, y, btn, 11, "-", hm, true);
        Ui.button(g, this.font, bx + btn + vw + 2, y, btn, 11, "+", hp, true);
        boolean editing = field.equals(this.editKey);
        String text = editing ? this.editBuffer : formatField(field, value, decimals);
        drawValueBox(g, bx + btn + 1, y, vw, 11, field, text, 0);
        hot("f:" + field + ":-1", bx, y, btn, 11);
        hot("f:" + field + ":1", bx + btn + vw + 2, y, btn, 11);
        hot("e:" + field, bx + btn + 1, y, vw, 11);
        return y + 12;
    }

    private String formatField(String field, double value, int decimals) {
        if (decimals <= 0) {
            return Long.toString(Math.round(value));
        }
        return Ui.fmt(value, decimals);
    }

    private void drawValueBox(GuiGraphicsExtractor g, int x, int y, int w, int h, String field, String text, int leftPad) {
        UiThemeConfig cfg = Ui.theme();
        boolean editing = field.equals(this.editKey);
        Ui.roundedFrame(g, x, y, w, h, cfg.controlRadius(h), cfg.inputBg(editing), editing ? cfg.accent() : cfg.border());
        String fitted = Ui.fit(this.font, text, w - 4 - leftPad);
        if (editing && this.editSelectAll && !fitted.isEmpty()) {
            g.fill(x + 2 + leftPad, y + 1, x + 2 + leftPad + Ui.textWidth(this.font, fitted), y + h - 1, cfg.rowSelectedFill());
        }
        Ui.text(g, this.font, fitted, x + 2 + leftPad, y + (h - Ui.lineHeight(this.font)) / 2, editing ? 0xFFFFFFFF : cfg.text());
        if (editing && !this.editSelectAll) {
            int caretX = x + 2 + leftPad + Ui.textWidth(this.font, text.substring(0, Math.min(this.editCursor, text.length())));
            g.fill(caretX, y + 2, caretX + 1, y + h - 2, cfg.accent());
        }
    }

    private void drawFooter(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        UiThemeConfig cfg = Ui.theme();
        int rowH = 13;
        // origin row
        int oy = y;
        Ui.text(g, this.font, "原点", x, oy + 2, cfg.textDim());
        int bx = x + 22;
        int bw = 36;
        for (OriginMode mode : OriginMode.values()) {
            boolean active = this.scene.originMode == mode;
            boolean hov = isHover(bx, oy, bw, 11);
            Ui.button(g, this.font, bx, oy, bw, 11, mode.zh, hov, true, active);
            hot("origin:" + mode.name(), bx, oy, bw, 11);
            bx += bw + 2;
        }
        if (this.scene.originMode == OriginMode.MANUAL) {
            bx += 4;
            bx = manualField(g, bx, oy, "X", "M_X", this.scene.manualX, 32);
            bx = manualField(g, bx, oy, "Y", "M_Y", this.scene.manualY, 32);
            bx = manualField(g, bx, oy, "Z", "M_Z", this.scene.manualZ, 32);
        } else {
            String hint = switch (this.scene.originMode) {
                case PLAYER -> "眼睛前方 2.6 格";
                case FEET -> "站在脚下位置";
                case CROSSHAIR -> "取准星命中点";
                default -> "";
            };
            Ui.text(g, this.font, hint, bx + 4, oy + 2, cfg.textDim());
        }

        // action row (parallel workspace: fireworks tab lives in top bar, no subordinate link here)
        int ay = y + rowH;
        int abx = x;
        abx = actionButton(g, abx, ay, 36, "生成", "act:spawn", cfg.ok());
        abx = actionButton(g, abx, ay, 38, Runner.isLooping() ? "循环中" : "循环", "act:loop", Runner.isLooping() ? cfg.accent() : cfg.text());
        abx = actionButton(g, abx, ay, 32, "停止", "act:stop", cfg.warn());
        abx = actionButton(g, abx, ay, 32, "清空", "act:clear", cfg.err());
        abx = actionButton(g, abx, ay, 32, "保存", "act:save", cfg.text());
        abx = actionButton(g, abx, ay, 32, "读取", "act:load", cfg.text());
        abx = actionButton(g, abx, ay, 32, "帮助", "act:help", cfg.text());
        abx = actionButton(g, abx, ay, 32, "关闭", "act:close", cfg.text());

        Ui.text(g, this.font, "间隔", x + w - 58, ay + 2, cfg.textDim());
        int vx = x + w - 32;
        int vw = 32;
        boolean editing = "LOOP".equals(this.editKey);
        drawValueBox(g, vx, ay, vw, 11, "LOOP", editing ? this.editBuffer : Integer.toString(this.scene.loopInterval), 0);
        hot("e:LOOP", vx, ay, vw, 11);
    }

    private int manualField(GuiGraphicsExtractor g, int x, int y, String label, String field, double value, int w) {
        Ui.text(g, this.font, label, x, y + 2, Ui.theme().textDim());
        int vx = x + 9;
        boolean editing = field.equals(this.editKey);
        drawValueBox(g, vx, y, w, 11, field, editing ? this.editBuffer : Ui.fmt(value, 1), 0);
        hot("e:" + field, vx, y, w, 11);
        return vx + w + 4;
    }

    private int actionButton(GuiGraphicsExtractor g, int x, int y, int w, String label, String id, int color) {
        UiThemeConfig cfg = Ui.theme();
        boolean hov = isHover(x, y, w, 12);
        float hovT = UiAnimator.hoverLevel("act:" + id, hov);
        float pulseT = UiAnimator.clickPulseAt(x, y, w, 12);
        int fill = Ui.lerpColor(cfg.btnFill(false, true), cfg.btnFill(true, true), hovT);
        if (pulseT > 0.01f) {
            fill = Ui.lerpColor(fill, cfg.accent2(), pulseT * 0.35);
        }
        int border = Ui.lerpColor(cfg.border(), cfg.accent(), Math.max(hovT, pulseT));
        Ui.roundedFrame(g, x, y, w, 12, cfg.buttonRadius(12), fill, border);
        Ui.text(g, this.font, label, x + (w - Ui.textWidth(this.font, label)) / 2, y + 2, Ui.lerpColor(color, 0xFFFFFFFF, hovT * 0.35));
        hot(id, x, y, w, 12);
        return x + w + 3;
    }

    private void drawScrollBar(GuiGraphicsExtractor g, int x, int y, int w, int h, int scroll, int maxScroll, int total) {
        if (maxScroll <= 0 || total <= 0) {
            return;
        }
        int sr = Math.min(1, Ui.theme().microRadius(w));
        Ui.roundedFill(g, x, y, w, h, sr, 0x33000000);
        int barH = Math.max(8, (int) ((long) h * h / total));
        int barY = y + (int) ((long) (h - barH) * scroll / maxScroll);
        Ui.roundedFill(g, x, barY, w, barH, sr, Ui.BORDER_LIGHT);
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
                    Ui.roundedFill(g, x + 2, ry, w - 4, rowH - 1, Ui.theme().microRadius(rowH), 0x553F6E8E);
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

    private void drawPresetGallery(GuiGraphicsExtractor g) {
        UiThemeConfig cfg = Ui.theme();
        float openT = UiAnimator.smooth("modal:pgal", 1.0f, 20.0f, 0.0f);
        int w = Math.min(470, this.width - 14);
        int h = Math.min(272, this.height - 14);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2 + Math.round((1.0f - UiAnimator.easeOutCubic(openT)) * 6.0f);
        Ui.roundedFill(g, x + 3, y + 4, w, h, cfg.panelRadius(), UiAnimator.withAlpha(0x55000000, openT));
        Ui.roundedFrame(g, x, y, w, h, cfg.panelRadius(), UiAnimator.withAlpha(cfg.panelBgElevated(), openT), UiAnimator.withAlpha(cfg.accent(), openT));
        Ui.dockHeader(g, this.font, x + 1, y + 1, w - 2, 14, "粒子预设图库 · 按住预览图可 3D 拖拽旋转（双击复位）", true);

        // Category tabs inside sub-page
        int ty = y + 18;
        int tx = x + 6;
        int activeCatX = tx;
        for (int i = 0; i < PRESET_CAT_NAMES.length; i++) {
            int tw = 58;
            if (this.presetCategory == i) {
                activeCatX = tx;
            }
            Ui.button(g, this.font, tx, ty, tw, 12, PRESET_CAT_NAMES[i],
                    isHover(tx, ty, tw, 12), true, this.presetCategory == i);
            hot("pgal:cat:" + i, tx, ty, tw, 12);
            tx += tw + 4;
        }
        Ui.slidingIndicator(g, "ind:pgalCat", activeCatX + 4, 50, ty + 11, 2, cfg.accent2());
        Ui.button(g, this.font, x + w - 54, ty, 48, 12, "关闭", isHover(x + w - 54, ty, 48, 12), true);
        hot("pgal:close", x + w - 54, ty, 48, 12);

        List<PresetKind> list = filteredPresets();
        int gridY = ty + 16;
        int gridH = h - (gridY - y) - 6;
        this.presetGalleryY = gridY;
        this.presetGalleryH = gridH;

        int cols = Math.max(2, Math.min(3, (w - 16) / 138));
        int gap = 5;
        int cardW = (w - 14 - gap * (cols - 1)) / cols;
        int cardH = 96;
        int rows = (list.size() + cols - 1) / cols;
        int totalH = rows * (cardH + gap);
        this.presetGalleryMaxScroll = Math.max(0, totalH - gridH);
        if (this.presetGalleryScroll > this.presetGalleryMaxScroll) {
            this.presetGalleryScroll = this.presetGalleryMaxScroll;
        }

        int cardR = cfg.cardRadius();
        InteractivePresetPreview.beginGalleryRender();
        g.enableScissor(x + 4, gridY, x + w - 4, gridY + gridH);
        for (int i = 0; i < list.size(); i++) {
            PresetKind kind = list.get(i);
            int c = i % cols;
            int r = i / cols;
            int cx = x + 6 + c * (cardW + gap);
            int cy = gridY + r * (cardH + gap) - this.presetGalleryScroll;
            if (cy + cardH <= gridY || cy >= gridY + gridH) {
                continue;
            }
            boolean hov = isHover(cx, cy, cardW, cardH) && this.mouseY >= gridY && this.mouseY < gridY + gridH;
            float hovT = UiAnimator.hoverLevel("pgcard:" + kind.ordinal(), hov);
            Ui.roundedFrame(g, cx, cy, cardW, cardH, cardR,
                    Ui.lerpColor(cfg.panelBg(), cfg.panelBgElevated(), hovT),
                    Ui.lerpColor(cfg.border(), cfg.accent(), hovT));
            int imgW = cardW - 8;
            int imgH = 54;
            boolean imgHov = isHover(cx + 4, cy + 4, imgW, imgH) && this.mouseY >= gridY && this.mouseY < gridY + gridH;
            InteractivePresetPreview.drawParticle(g, this.font, kind, i, cx + 4, cy + 4, imgW, imgH, imgHov);
            Ui.text(g, this.font, Ui.fit(this.font, kind.zh + " · " + kind.en, cardW - 8), cx + 4, cy + 61, cfg.text());
            Ui.text(g, this.font, "R:" + Ui.fmt(kind.scale, 1) + "  N:" + kind.count + "  " + kind.life + "t",
                    cx + 4, cy + 71, cfg.textDim());
            int bw = (cardW - 12) / 2;
            int by = cy + 82;
            Ui.button(g, this.font, cx + 4, by, bw, 11, "预览效果", isHover(cx + 4, by, bw, 11), true);
            Ui.button(g, this.font, cx + 8 + bw, by, bw, 11, "+ 添加层", isHover(cx + 8 + bw, by, bw, 11), true, true);
            hot("pgal:spawn:" + kind.ordinal(), cx + 4, by, bw, 11);
            hot("pgal:add:" + kind.ordinal(), cx + 8 + bw, by, bw, 11);
        }
        g.disableScissor();
        drawScrollBar(g, x + w - 5, gridY, 3, gridH, this.presetGalleryScroll, this.presetGalleryMaxScroll, totalH);
    }

    // ------------------------------------------------------------------
    // input
    // ------------------------------------------------------------------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (event.button() == 0) {
            UiAnimator.notifyClick((int) mx, (int) my);
        }
        Minecraft client = Minecraft.getInstance();
        if (this.themeDialog.isOpen()) {
            if (this.themeDialog.mouseClicked(mx, my, event.button())) {
                return true;
            }
            if (event.button() != 0) {
                return true;
            }
            for (int i = this.hots.size() - 1; i >= 0; i--) {
                Hot hot = this.hots.get(i);
                if (!hot.id.startsWith("theme:")) {
                    continue;
                }
                if (mx >= hot.x && mx < hot.x + hot.w && my >= hot.y && my < hot.y + hot.h) {
                    action(hot.id);
                    return true;
                }
            }
            return true;
        }
        if (this.layoutDialog.isOpen()) {
            if (event.button() != 0) {
                return true;
            }
            for (int i = this.hots.size() - 1; i >= 0; i--) {
                Hot hot = this.hots.get(i);
                if (!hot.id.startsWith("layout:")) {
                    continue;
                }
                if (mx >= hot.x && mx < hot.x + hot.w && my >= hot.y && my < hot.y + hot.h) {
                    action(hot.id);
                    return true;
                }
            }
            if (!this.layoutDialog.isPointInside(mx, my)) {
                this.layoutDialog.close();
            }
            return true;
        }
        if (this.presetGalleryOpen) {
            if (InteractivePresetPreview.mouseClicked(mx, my, event.button(), doubleClick)) {
                return true;
            }
            if (event.button() != 0) {
                return true;
            }
            for (int i = this.hots.size() - 1; i >= 0; i--) {
                Hot hot = this.hots.get(i);
                if (!hot.id.startsWith("pgal:")) {
                    continue;
                }
                if (mx >= hot.x && mx < hot.x + hot.w && my >= hot.y && my < hot.y + hot.h) {
                    action(hot.id);
                    return true;
                }
            }
            return true;
        }
        if (!hasModalDialog() && event.button() == 0) {
            boolean headerBtnHit = hitsHeaderAction(mx, my);
            if (WorkspaceState.dockLayout().mouseClicked(mx, my, event.button(), headerBtnHit)) {
                if (this.editKey != null) {
                    commitEdit();
                }
                return true;
            }
        }
        if (!hasModalDialog() && this.viewport.mouseClicked(client, event, this.width, this.height)) {
            if (this.editKey != null) {
                commitEdit();
            }
            return true;
        }
        if (event.button() != 0) {
            return true;
        }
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

    private boolean hitsHeaderAction(double mx, double my) {
        if (my < this.topBarH) {
            return false;
        }
        for (int i = this.hots.size() - 1; i >= 0; i--) {
            Hot h = this.hots.get(i);
            if (h.y >= this.topBarH && h.h <= 12
                    && (h.id.equals("pcat:gallery") || h.id.startsWith("layer:dup") || h.id.startsWith("layer:del")
                    || h.id.startsWith("layer:up") || h.id.startsWith("layer:down"))) {
                if (mx >= h.x && mx < h.x + h.w && my >= h.y && my < h.y + h.h) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.themeDialog.mouseDragged(event.x(), event.y())) {
            return true;
        }
        if (WorkspaceState.dockLayout().mouseDragged(event.x(), event.y(),
                ViewportController.isCtrlDown(Minecraft.getInstance()))) {
            return true;
        }
        if (this.presetGalleryOpen && InteractivePresetPreview.mouseDragged(event.x(), event.y())) {
            return true;
        }
        if (this.viewport.mouseDragged(Minecraft.getInstance(), event, dx, dy, this.width, this.height)) {
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.themeDialog.mouseReleased();
        WorkspaceState.dockLayout().mouseReleased(ViewportController.isCtrlDown(Minecraft.getInstance()));
        InteractivePresetPreview.mouseReleased();
        if (this.viewport.mouseReleased(event)) {
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int delta = (int) Math.round(scrollY * 12);
        if (this.loadOpen) {
            this.dialogScroll = Math.max(0, this.dialogScroll - delta);
            return true;
        }
        if (this.presetGalleryOpen) {
            this.presetGalleryScroll = clamp(this.presetGalleryScroll - delta, 0, this.presetGalleryMaxScroll);
            return true;
        }
        if (this.themeDialog.isOpen()) {
            this.themeDialog.mouseScrolled(x, y, scrollY);
            return true;
        }
        if (this.layoutDialog.isOpen() || this.helpOpen) {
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
        if (this.viewport.mouseScrolled(x, y, scrollY)) {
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
        if (this.themeDialog.isEditingHex() && this.themeDialog.keyPressed(event)) {
            return true;
        }
        if (!this.viewport.isInteracting() && !WorkspaceState.dockLayout().isInteracting()
                && ParticlePanelClient.matchesOpenKey(event)) {
            if (this.themeDialog.isOpen()) {
                this.themeDialog.close();
            }
            if (this.layoutDialog.isOpen()) {
                this.layoutDialog.close();
            }
            this.presetGalleryOpen = false;
            InteractivePresetPreview.resetDrag();
            this.loadOpen = false;
            this.helpOpen = false;
            ParticlePanelClient.markClosedByKey();
            this.onClose();
            return true;
        }
        if (this.themeDialog.keyPressed(event)) {
            return true;
        }
        if (this.viewport.keyPressed(Minecraft.getInstance(), event, this.width, this.height)) {
            return true;
        }
        if (event.isEscape()) {
            if (this.layoutDialog.isOpen()) {
                this.layoutDialog.close();
                return true;
            }
            if (this.presetGalleryOpen) {
                this.presetGalleryOpen = false;
                InteractivePresetPreview.resetDrag();
                return true;
            }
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
    public boolean keyReleased(KeyEvent event) {
        this.viewport.keyReleased(event);
        return super.keyReleased(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (this.themeDialog.charTyped(event)) {
            return true;
        }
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
        if (this.themeDialog.handleAction(id)) {
            return;
        }
        if (this.layoutDialog.action(id)) {
            return;
        }
        if (id.startsWith("pcat:")) {
            String sub = id.substring(5);
            if ("gallery".equals(sub)) {
                this.presetGalleryOpen = !this.presetGalleryOpen;
                this.presetGalleryScroll = 0;
                if (this.presetGalleryOpen) {
                    UiAnimator.reset("modal:pgal");
                }
            } else if ("prev".equals(sub)) {
                this.presetCategory = (this.presetCategory - 1 + PRESET_CAT_NAMES.length) % PRESET_CAT_NAMES.length;
                this.presetScroll = 0;
            } else if ("next".equals(sub)) {
                this.presetCategory = (this.presetCategory + 1) % PRESET_CAT_NAMES.length;
                this.presetScroll = 0;
            } else if (sub.startsWith("preview:")) {
                this.presetGalleryOpen = true;
                this.presetGalleryScroll = 0;
            }
            return;
        }
        if (id.startsWith("pgal:")) {
            String sub = id.substring(5);
            if ("close".equals(sub)) {
                this.presetGalleryOpen = false;
            } else if (sub.startsWith("cat:")) {
                this.presetCategory = Math.max(0, Math.min(PRESET_CAT_NAMES.length - 1, parseInt(sub.substring(4), 0)));
                this.presetGalleryScroll = 0;
            } else if (sub.startsWith("add:")) {
                PresetKind kind = PresetKind.byIndex(parseInt(sub.substring(4), 0));
                Layer layer = new Layer(kind);
                this.scene.layers.add(layer);
                this.selected = this.scene.layers.size() - 1;
                this.paramScroll = 0;
                this.presetGalleryOpen = false;
                status("已添加预设：" + kind.zh);
            } else if (sub.startsWith("spawn:")) {
                PresetKind kind = PresetKind.byIndex(parseInt(sub.substring(6), 0));
                Minecraft client = Minecraft.getInstance();
                if (client.level != null && client.player != null) {
                    Scene previewScene = new Scene();
                    previewScene.originMode = this.scene.originMode;
                    previewScene.manualX = this.scene.manualX;
                    previewScene.manualY = this.scene.manualY;
                    previewScene.manualZ = this.scene.manualZ;
                    previewScene.layers.add(new Layer(kind));
                    Runner.clearAll();
                    Runner.spawnOnce(previewScene, client);
                    status("已预览预设：" + kind.zh);
                } else {
                    status("请先进入世界");
                }
            }
            return;
        }
        if (id.startsWith("ws:")) {
            Minecraft client = Minecraft.getInstance();
            if (id.equals("ws:firework")) {
                WorkspaceState.switchTo(client, WorkspaceState.Kind.FIREWORK);
            }
            return;
        }
        if (id.startsWith("vp:")) {
            switch (id.substring(3)) {
                case "theme" -> {
                    if (this.themeDialog.isOpen()) {
                        this.themeDialog.close();
                    } else {
                        this.layoutDialog.close();
                        this.themeDialog.open();
                    }
                }
                case "layout" -> {
                    if (this.layoutDialog.isOpen()) {
                        this.layoutDialog.close();
                    } else {
                        this.themeDialog.close();
                        this.layoutDialog.open();
                    }
                }
                case "origin" -> this.altOriginMode = !this.altOriginMode;
                case "focus" -> EditorCamera.focusOn(new LayerViewportAdapter().focusTarget());
                case "tab" -> this.viewport.togglePanelsHidden();
                case "cl" -> WorkspaceState.dockLayout().toggleCollapsed(UiLayoutConfig.DockId.LIBRARY);
                case "cb" -> WorkspaceState.dockLayout().toggleCollapsed(UiLayoutConfig.DockId.TIMELINE);
                case "cr" -> WorkspaceState.dockLayout().toggleCollapsed(UiLayoutConfig.DockId.INSPECTOR);
                default -> {
                }
            }
            return;
        }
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
                        WorkspaceState.setParticleScene(loaded);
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
            case "fireworks" -> WorkspaceState.switchTo(client, WorkspaceState.Kind.FIREWORK);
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
        return this.mouseX >= this.presetAreaX && this.mouseX < this.presetAreaX + this.presetAreaW
                && this.mouseY >= this.presetListY && this.mouseY < this.presetListY + this.presetListH;
    }

    private boolean inLayerList() {
        return this.mouseX >= this.layerAreaX && this.mouseX < this.layerAreaX + this.layerAreaW
                && this.mouseY >= this.layerListY && this.mouseY < this.layerListY + this.layerListH;
    }

    private boolean inParamArea() {
        return this.mouseX >= this.paramAreaX && this.mouseX < this.paramAreaX + this.paramAreaW
                && this.mouseY >= this.paramAreaY && this.mouseY < this.paramAreaY + this.paramAreaH;
    }

    private boolean inParamView(int rowY) {
        return rowY + 13 > this.paramAreaY && rowY < this.paramAreaY + this.paramAreaH;
    }

    private boolean mouseInPreset() {
        return inList();
    }

    private boolean mouseInLayerList() {
        return inLayerList();
    }

    private boolean mouseInParam() {
        return inParamArea();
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

    public boolean devViewportGizmoDrag(double dx, double dy, double dz, boolean altOrigin, boolean ctrlSnap) {
        LayerViewportAdapter adapter = new LayerViewportAdapter();
        if (adapter.gizmoAnchor() == null) {
            return false;
        }
        adapter.beginDrag(altOrigin);
        adapter.applyDragDelta(dx, dy, dz, altOrigin, ctrlSnap);
        adapter.endDrag();
        return true;
    }

    @Override
    public void renderWorldGizmos(Minecraft client, Camera camera) {
        if (client == null || client.level == null) {
            return;
        }
        double[] base = Runner.resolveOrigin(client, this.scene);
        boolean alt = ViewportController.isAltDown(client) || this.altOriginMode;
        Layer activeLayer = layerOrNull();
        boolean showOriginTag = alt || activeLayer == null
                || Math.abs(activeLayer.offX) > 0.25 || Math.abs(activeLayer.offY) > 0.25 || Math.abs(activeLayer.offZ) > 0.25;
        GizmoRenderer.drawMarker(new Vec3(base[0], base[1], base[2]), 0.20, 0xFF7E9EC2, 0x387E9EC2,
                showOriginTag ? "场景原点" : null, true);

        for (int i = 0; i < this.scene.layers.size(); i++) {
            Layer layer = this.scene.layers.get(i);
            if (!layer.enabled) {
                continue;
            }
            boolean sel = i == this.selected;
            Vec3 center = new Vec3(base[0] + layer.offX, base[1] + layer.offY, base[2] + layer.offZ);
            GizmoRenderer.drawMarker(center, sel ? 0.24 : 0.14,
                    sel ? 0xFFDCE5F2 : 0x887B92AD, sel ? 0x665B7FA6 : 0x265B7FA6,
                    sel ? ("层" + (i + 1) + ":" + layer.preset.zh) : null, true);
            GizmoRenderer.drawCircleXZ(center, layer.scale, sel ? 0x99C8A86C : 0x447B92AD, sel ? 1.4f : 1.0f);
        }

        Vec3 anchor;
        String tag;
        if (alt || layerOrNull() == null) {
            anchor = new Vec3(base[0], base[1], base[2]);
            tag = "场景原点";
        } else {
            Layer l = layerOrNull();
            anchor = new Vec3(base[0] + l.offX, base[1] + l.offY, base[2] + l.offZ);
            tag = "第" + (this.selected + 1) + "层";
        }
        GizmoRenderer.drawTranslateGizmo(anchor, GizmoMath.gizmoScale(camera, anchor),
                this.viewport.hoveredHandle(), this.viewport.activeHandle(), tag);
    }

    private final class LayerViewportAdapter implements ViewportController.TargetAdapter {
        @Override
        public Vec3 gizmoAnchor() {
            Minecraft client = Minecraft.getInstance();
            double[] base = Runner.resolveOrigin(client, scene);
            boolean alt = ViewportController.isAltDown(client) || altOriginMode;
            Layer layer = layerOrNull();
            if (alt || layer == null) {
                return new Vec3(base[0], base[1], base[2]);
            }
            return new Vec3(base[0] + layer.offX, base[1] + layer.offY, base[2] + layer.offZ);
        }

        @Override
        public void beginDrag(boolean altHeld) {
            Minecraft client = Minecraft.getInstance();
            snapDragOrigin = altHeld || altOriginMode || layerOrNull() == null;
            if (snapDragOrigin) {
                snapOrigMode = scene.originMode;
                double[] base = Runner.resolveOrigin(client, scene);
                snapOrigX = scene.originMode == OriginMode.MANUAL ? scene.manualX : base[0];
                snapOrigY = scene.originMode == OriginMode.MANUAL ? scene.manualY : base[1];
                snapOrigZ = scene.originMode == OriginMode.MANUAL ? scene.manualZ : base[2];
                snapLayer = null;
            } else {
                snapLayer = layerOrNull();
                snapOrigX = snapLayer.offX;
                snapOrigY = snapLayer.offY;
                snapOrigZ = snapLayer.offZ;
            }
        }

        @Override
        public void applyDragDelta(double dx, double dy, double dz, boolean altHeld, boolean snap) {
            if (snapDragOrigin) {
                scene.originMode = OriginMode.MANUAL;
                scene.manualX = clamp(snap ? GizmoMath.snap(snapOrigX + dx, 0.5) : snapOrigX + dx, -30000, 30000);
                scene.manualY = clamp(snap ? GizmoMath.snap(snapOrigY + dy, 0.5) : snapOrigY + dy, -2048, 2048);
                scene.manualZ = clamp(snap ? GizmoMath.snap(snapOrigZ + dz, 0.5) : snapOrigZ + dz, -30000, 30000);
            } else if (snapLayer != null) {
                snapLayer.offX = snap ? GizmoMath.snap(snapOrigX + dx, 0.5) : snapOrigX + dx;
                snapLayer.offY = snap ? GizmoMath.snap(snapOrigY + dy, 0.5) : snapOrigY + dy;
                snapLayer.offZ = snap ? GizmoMath.snap(snapOrigZ + dz, 0.5) : snapOrigZ + dz;
            }
        }

        @Override
        public void cancelDrag() {
            if (snapDragOrigin) {
                scene.originMode = snapOrigMode;
                scene.manualX = snapOrigX;
                scene.manualY = snapOrigY;
                scene.manualZ = snapOrigZ;
            } else if (snapLayer != null) {
                snapLayer.offX = snapOrigX;
                snapLayer.offY = snapOrigY;
                snapLayer.offZ = snapOrigZ;
            }
            snapLayer = null;
        }

        @Override
        public void endDrag() {
            snapLayer = null;
        }

        @Override
        public boolean pickWorldObject(Camera camera, double mx, double my, int guiW, int guiH) {
            Minecraft client = Minecraft.getInstance();
            double[] base = Runner.resolveOrigin(client, scene);
            double bestDist = 16.0;
            int bestIdx = -1;
            for (int i = 0; i < scene.layers.size(); i++) {
                Layer l = scene.layers.get(i);
                if (!l.enabled) {
                    continue;
                }
                double[] pt = GizmoMath.project(camera, new Vec3(base[0] + l.offX, base[1] + l.offY, base[2] + l.offZ), guiW, guiH);
                if (pt != null) {
                    double d = Math.hypot(mx - pt[0], my - pt[1]);
                    if (d < bestDist) {
                        bestDist = d;
                        bestIdx = i;
                    }
                }
            }
            if (bestIdx >= 0) {
                selected = bestIdx;
                return true;
            }
            return false;
        }

        @Override
        public Vec3 focusTarget() {
            return gizmoAnchor();
        }
    }

    private record Hot(String id, int x, int y, int w, int h) {
    }
}
