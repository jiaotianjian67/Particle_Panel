// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.particlepanel.ParticlePanelClient;
import com.particlepanel.panel.ColorFrame;
import com.particlepanel.panel.CommandExport;
import com.particlepanel.panel.ColorMode;
import com.particlepanel.panel.FireworkFamily;
import com.particlepanel.panel.FireworkPreset;
import com.particlepanel.panel.FireworkRegistry;
import com.particlepanel.panel.OriginMode;
import com.particlepanel.panel.Runner;
import com.particlepanel.panel.Shot;
import com.particlepanel.panel.Show;
import com.particlepanel.panel.ShowCodec;
import com.particlepanel.panel.ShowGenerator;
import com.particlepanel.panel.ShowRunner;
import com.particlepanel.panel.ShowStore;
import com.particlepanel.viewport.EditorCamera;
import com.particlepanel.viewport.GizmoMath;
import com.particlepanel.viewport.GizmoRenderer;
import com.particlepanel.viewport.ViewportController;
import com.particlepanel.viewport.ViewportScreen;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Random;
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
 * Fireworks show editor.
 *
 * <p>Left: firework library with rendered thumbnails. Right: shot inspector (timing, position,
 * random spread, size, custom colour keyframes, text for text shells). Bottom: draggable clip
 * timeline. Playback supports launch trails, blast sounds and looping.</p>
 */
public class FireworkScreen extends Screen implements ViewportScreen {
    private enum PointTarget {
        BURST,
        LAUNCH
    }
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
            0x33AAFF, 0x3366FF, 0xAA66FF, 0xFF66CC, 0xCCDDFF, 0x888888,
            0xFF4444, 0x44FF44, 0x4444FF, 0x220022
    };
    private static final Random RANDOM = new Random();
    private static boolean reportedDrawFailure;

    private final List<Hot> hots = new ArrayList<>();
    private final List<String> showFiles = new ArrayList<>();
    private final List<FireworkPreset> filtered = new ArrayList<>();

    private Show show;
    private int selectedShot;
    private int categoryIndex;
    private int festivalIndex;
    private int lastFilteredCategory = -1;
    private int lastFilteredFestival = -1;
    private int presetScroll;
    private int presetMaxScroll;
    private int presetListY;
    private int presetListH;
    private int libraryPanelX;
    private int libraryPanelW;
    private int editorPanelX;
    private int editorPanelW;
    private int editorScroll;
    private int editorMaxScroll;
    private int editorY;
    private int editorH;
    private int timelineX;
    private int timelineY;
    private int timelineW;
    private int timelineH;
    private int timelineTrackX;
    private int timelineTrackY;
    private int timelineTrackW;
    private int timelineOffset;
    private final int[] libraryScrollRect = new int[4];
    private final int[] editorScrollRect = new int[4];
    private final int[] timelineScrollRect = new int[4];
    private int scrollDrag;
    private int[] timelineLanes = new int[0];
    private int timelineLaneHeight = 12;
    private double timelineScale;
    private int timelineSpan;
    private Shot dragShot;
    private int dragMode;

    private String editKey;
    private String editBuffer = "";
    private int editCursor;
    private boolean editSelectAll;

    private String status = "";
    private int statusTicks;
    private boolean loadOpen;
    private int dialogScroll;

    private boolean exportOpen;
    private boolean exportChoiceOpen;
    private final ShortcutConfig shortcuts = ShortcutConfig.get();
    private boolean guideActive;
    private int guideStep;
    private String exportPathInput = "";
    private String importPathInput = "";
    private boolean shortcutsOpen;
    private String rebindingAction;
    private Shot copiedShot;
    private final Deque<String> undoStack = new ArrayDeque<>();
    private final Deque<String> redoStack = new ArrayDeque<>();
    private boolean aiOpen;
    private int aiDuration = 60;
    private int aiTheme;
    private int aiFestival;
    private int aiDensity = 1;
    private int aiScale = 1;
    private int aiPattern = 30;
    private boolean aiFinale = true;
    private String exportTitle = "";
    private final List<String> exportLines = new ArrayList<>();
    private boolean pickerOpen;
    private ColorFrame pickerFrame;
    private int pickerRgb;
    private int pickerOriginal;
    private int pickerBarX;
    private int pickerBarY;
    private int pickerBarW;
    private int pickerBarH = 12;
    private int pickerBarGap = 17;

    private int mouseX;
    private int mouseY;

    private final ViewportController viewport = WorkspaceState.viewport(this, new ShotViewportAdapter());
    private final UiThemeDialog themeDialog = new UiThemeDialog();
    private final UiLayoutDialog layoutDialog = new UiLayoutDialog();
    private PointTarget selectedPoint = PointTarget.BURST;
    private boolean soloPointMode;
    private boolean showAllTrajectories = true;
    private boolean presetGalleryOpen;
    private int presetGalleryScroll;
    private int presetGalleryMaxScroll;
    private int presetGalleryY;
    private int presetGalleryH;
    private int topBarH = 15;

    private Shot snapShot;
    private double snapOrigOffX;
    private double snapOrigOffY;
    private double snapOrigOffZ;
    private boolean snapOrigCustomLaunch;
    private double snapOrigLaunchX;
    private double snapOrigLaunchY;
    private double snapOrigLaunchZ;
    private double snapOrigResolvedLaunchX;
    private double snapOrigResolvedLaunchY;
    private double snapOrigResolvedLaunchZ;

    public FireworkScreen() {
        super(Component.literal("烟花秀"));
        this.show = WorkspaceState.fireworkShow(Minecraft.getInstance());
        this.selectedShot = 0;
        if (!TutorialState.guideSeen()) {
            this.guideActive = true;
            TutorialState.markGuideSeen();
        }
    }

    @Override
    protected void init() {
        super.init();
        Minecraft client = Minecraft.getInstance();
        double[] base = ShowRunner.resolveOrigin(client, this.show);
        Shot shot = selectedShot();
        double[] target = shot == null ? base : ShowRunner.shotBurstPosition(base, shot);
        EditorCamera.activate(client, new Vec3(target[0], target[1], target[2]));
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
        return this.loadOpen || this.pickerOpen || this.exportOpen || this.exportChoiceOpen
                || this.aiOpen || this.shortcutsOpen || this.presetGalleryOpen
                || this.themeDialog.isOpen() || this.layoutDialog.isOpen();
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
            if (this.selectedShot >= this.show.shots.size()) {
                this.selectedShot = this.show.shots.size() - 1;
            }
            if (this.selectedShot < 0) {
                this.selectedShot = 0;
            }
            rebuildFiltered();
            drawMain(graphics);
            this.viewport.updateFrame(Minecraft.getInstance(), mouseX, mouseY, this.width, this.height);
            if (!hasModalDialog()) {
                boolean alt = ViewportController.isAltDown(Minecraft.getInstance()) || this.soloPointMode;
                String pt = this.selectedPoint == PointTarget.LAUNCH ? "发射点" : "爆炸点";
                String mode = (alt ? "Alt单点(" + pt + ")" : "整体移动(" + pt + ")");
                this.viewport.drawOverlayHud(graphics, this.font, Minecraft.getInstance(), mode);
            }
            if (this.loadOpen) {
                drawLoadDialog(graphics);
            }
            if (this.pickerOpen) {
                drawColorPicker(graphics);
            }
            if (this.exportChoiceOpen) {
                drawExportChoice(graphics);
            }
            if (this.exportOpen) {
                drawExportDialog(graphics);
            }
            if (this.aiOpen) {
                drawAiDialog(graphics);
            }
            if (this.shortcutsOpen) {
                drawShortcutsDialog(graphics);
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
            if (this.guideActive) {
                drawGuide(graphics);
            }
        } catch (RuntimeException e) {
            if (!reportedDrawFailure) {
                reportedDrawFailure = true;
                ParticlePanelClient.LOGGER.error("[ParticlePanel] fireworks GUI draw failed", e);
            }
            this.hots.clear();
            graphics.text(this.font, "烟花秀面板绘制出错，请查看日志", 8, 8, 0xFFFF6666);
        }
    }

    private void rebuildFiltered() {
        if (!this.filtered.isEmpty() && this.lastFilteredCategory == this.categoryIndex
                && this.lastFilteredFestival == this.festivalIndex) {
            return;
        }
        this.lastFilteredCategory = this.categoryIndex;
        this.lastFilteredFestival = this.festivalIndex;
        this.filtered.clear();
        if (this.categoryIndex <= 0) {
            this.filtered.addAll(FireworkRegistry.all());
        } else {
            String category = FireworkRegistry.categories()[Math.min(this.categoryIndex - 1, FireworkRegistry.categories().length - 1)];
            if ("节日".equals(category)) {
                if (this.festivalIndex <= 0) {
                    this.filtered.addAll(FireworkRegistry.byCategory("节日"));
                } else {
                    int index = Math.min(this.festivalIndex - 1, FireworkRegistry.festivals().size() - 1);
                    this.filtered.addAll(FireworkRegistry.byFestival(FireworkRegistry.festivals().get(index).id()));
                }
            } else {
                this.filtered.addAll(FireworkRegistry.byCategory(category));
            }
        }
    }

    private void hot(String id, int x, int y, int w, int h) {
        this.hots.add(new Hot(id, x, y, w, h));
    }

    private boolean hover(int x, int y, int w, int h) {
        return this.mouseX >= x && this.mouseX < x + w && this.mouseY >= y && this.mouseY < y + h;
    }

    // ------------------------------------------------------------------
    // drawing
    // ------------------------------------------------------------------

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
        bx = topTab(g, bx, 2, "粒子系统", "ws:particle", false);
        int tab2X = bx;
        bx = topTab(g, bx, 2, "烟花秀", "ws:firework", true);
        int tab2W = bx - tab2X - 2;
        Ui.slidingIndicator(g, "ind:wsTab", tab2X + 3, Math.max(8, tab2W - 6), topH - 2, 2, cfg.accent2());
        g.fill(bx, 2, bx + 1, topH - 2, cfg.border());
        bx += 4;

        int nameW = Math.min(64, Math.max(38, this.width / 12));
        boolean editingName = "NAME".equals(this.editKey);
        drawValueBox(g, bx, 2, nameW, 11, "NAME", editingName ? this.editBuffer : this.show.name, 0);
        hot("e:NAME", bx, 2, nameW, 11);
        bx += nameW + 4;

        bx = topPill(g, bx, 2, "外观", "vp:theme", this.themeDialog.isOpen());
        bx = topPill(g, bx, 2, "布局", "vp:layout", this.layoutDialog.isOpen());
        boolean altHeld = ViewportController.isAltDown(Minecraft.getInstance()) || this.soloPointMode;
        bx = topPill(g, bx, 2, altHeld ? "单点(Alt)" : "整体", "vp:solo", altHeld);
        String ptLabel = this.selectedPoint == PointTarget.LAUNCH ? "点:射" : "点:爆";
        bx = topPill(g, bx, 2, ptLabel, "vp:pt", this.selectedPoint == PointTarget.LAUNCH);
        bx = topPill(g, bx, 2, this.showAllTrajectories ? "轨迹:全" : "轨迹:选", "vp:traj", this.showAllTrajectories);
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

        String info;
        int infoColor;
        if (ShowRunner.isPlaying()) {
            int age = ShowRunner.age();
            int duration = Math.max(1, ShowRunner.duration());
            info = "播放 " + Ui.fmt(age / 20.0, 1) + "/" + Ui.fmt(duration / 20.0, 1) + "s";
            infoColor = cfg.ok();
        } else if (this.statusTicks > 0) {
            info = this.status;
            infoColor = cfg.warn();
        } else {
            info = this.show.shots.size() + "发 · " + Ui.fmt(this.show.durationTicks() / 20.0, 1) + "s";
            infoColor = cfg.textDim();
        }
        int infoAvail = rightCtrlX - bx - 6;
        if (infoAvail > 24) {
            String fittedInfo = Ui.fit(this.font, info, infoAvail);
            Ui.text(g, this.font, fittedInfo, rightCtrlX - 4 - Ui.textWidth(this.font, fittedInfo), 4, infoColor);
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
                        this.libraryPanelW = 0;
                        this.presetListH = 0;
                    } else if (id == UiLayoutConfig.DockId.INSPECTOR) {
                        this.editorPanelW = 0;
                        this.editorH = 0;
                    } else {
                        this.timelineW = 0;
                        this.timelineH = 0;
                    }
                    continue;
                }
                g.enableScissor(r[0], r[1], r[0] + r[2], r[1] + r[3]);
                switch (id) {
                    case LIBRARY -> drawLibrary(g, r[0], r[1], r[2], r[3]);
                    case INSPECTOR -> drawEditor(g, r[0], r[1], r[2], r[3]);
                    case TIMELINE -> drawTimeline(g, r[0], r[1], r[2], r[3]);
                }
                g.disableScissor();
            }
        }
        if (!hidden) {
            int fy = this.height - footerH;
            Ui.roundedFill(g, 0, fy, this.width, footerH, 0, cfg.topBarBg());
            g.fill(0, fy, this.width, fy + 1, cfg.border());
            drawFooter(g, pad, fy + 2, this.width - pad * 2);
            dock.renderOverlay(g, this.font);
        }
    }

    private int topTab(GuiGraphicsExtractor g, int x, int y, String label, String id, boolean active) {
        UiThemeConfig cfg = Ui.theme();
        int w = Ui.textWidth(this.font, label) + 10;
        boolean hov = hover(x, y, w, 11);
        float hovT = UiAnimator.hoverLevel("fwtab:" + id, hov);
        int fill = active ? cfg.headerBg(true) : Ui.lerpColor(0x00000000, cfg.btnFill(true, true), hovT);
        int border = active ? cfg.accent() : Ui.lerpColor(cfg.border(), cfg.borderHover(), hovT);
        Ui.roundedFrame(g, x, y, w, 11, cfg.controlRadius(11), fill, border);
        Ui.text(g, this.font, label, x + 5, y + 2, active ? 0xFFFFFFFF : Ui.lerpColor(cfg.textDim(), 0xFFFFFFFF, hovT * 0.7));
        hot(id, x, y, w, 11);
        return x + w + 2;
    }

    private int topPill(GuiGraphicsExtractor g, int x, int y, String label, String id, boolean active) {
        int w = Ui.textWidth(this.font, label) + 6;
        boolean hov = hover(x, y, w, 11);
        Ui.button(g, this.font, x, y, w, 11, label, hov, true, active);
        hot(id, x, y, w, 11);
        return x + w + 2;
    }

    private void drawLibrary(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        UiThemeConfig cfg = Ui.theme();
        this.libraryPanelX = x;
        this.libraryPanelW = w;
        Ui.dockPanel(g, x, y, w, h, true);
        Ui.dockHeader(g, this.font, x + 1, y + 1, w - 2, 12, "烟花库", true, true);
        int galW = 24;
        Ui.button(g, this.font, x + w - 2 - galW, y + 1, galW, 11, "图库",
                hover(x + w - 2 - galW, y + 1, galW, 11), true, this.presetGalleryOpen);
        hot("fwgal:open", x + w - 2 - galW, y + 1, galW, 11);
        String category = this.categoryIndex <= 0 ? "全部" : FireworkRegistry.categories()[this.categoryIndex - 1];
        int catY = y + 15;
        int btn = 11;
        Ui.button(g, this.font, x + 3, catY, btn, 10, "<", hover(x + 3, catY, btn, 10), true);
        Ui.button(g, this.font, x + w - 3 - btn, catY, btn, 10, ">", hover(x + w - 3 - btn, catY, btn, 10), true);
        Ui.text(g, this.font, Ui.fit(this.font, category + " (" + this.filtered.size() + ")", w - 32), x + 17, catY + 1, cfg.text());
        hot("cat:prev", x + 3, catY, btn, 10);
        hot("cat:next", x + w - 3 - btn, catY, btn, 10);

        int listY = catY + 12;
        if ("节日".equals(category)) {
            int festY = catY + 11;
            Ui.button(g, this.font, x + 3, festY, btn, 10, "<", hover(x + 3, festY, btn, 10), true);
            Ui.button(g, this.font, x + w - 3 - btn, festY, btn, 10, ">", hover(x + w - 3 - btn, festY, btn, 10), true);
            String festName = this.festivalIndex <= 0 ? "全部节日"
                    : FireworkRegistry.festivals().get(Math.min(this.festivalIndex - 1, FireworkRegistry.festivals().size() - 1)).zh();
            Ui.text(g, this.font, Ui.fit(this.font, festName, w - 36), x + 17, festY + 1, cfg.warn());
            hot("fest:prev", x + 3, festY, btn, 10);
            hot("fest:next", x + w - 3 - btn, festY, btn, 10);
            listY = festY + 12;
        }
        int listH = h - (listY - y) - 2;
        this.presetListY = listY;
        this.presetListH = listH;
        int rowH = 22;
        int total = this.filtered.size() * rowH;
        this.presetMaxScroll = Math.max(0, total - listH);
        if (this.presetScroll > this.presetMaxScroll) {
            this.presetScroll = this.presetMaxScroll;
        }
        int thumbW = 30;
        int thumbH = 18;
        int rowR = cfg.microRadius(rowH);
        g.enableScissor(x + 1, listY, x + w - 1, listY + listH);
        int ry = listY - this.presetScroll;
        for (int i = 0; i < this.filtered.size(); i++) {
            FireworkPreset preset = this.filtered.get(i);
            boolean visible = ry + rowH > listY && ry < listY + listH;
            boolean hov = visible && hover(x + 1, ry, w - 6, rowH - 1);
            if (visible) {
                float hovT = UiAnimator.hoverLevel("fwrow:" + i, hov);
                if (hovT > 0.02f) {
                    Ui.roundedFill(g, x + 2, ry, w - 7, rowH - 1, rowR, UiAnimator.withAlpha(cfg.rowHoverFill(), hovT));
                }
                int tx = x + 3;
                int ty = ry + 2;
                PresetPreviewAtlas.drawFirework(g, preset, tx, ty, thumbW, thumbH);
                Ui.text(g, this.font, Ui.fit(this.font, preset.zh, w - thumbW - 11), tx + thumbW + 4, ry + 2, hov ? 0xFFFFFFFF : cfg.text());
                Ui.text(g, this.font, Ui.fit(this.font, preset.family.en, w - thumbW - 11), tx + thumbW + 4, ry + 11, cfg.textDim());
                hot("fw:" + i, x + 1, ry, w - 2, rowH - 1);
                hot("fwgal:preview:" + i, tx, ty, thumbW, thumbH);
            }
            ry += rowH;
        }
        g.disableScissor();
        this.libraryScrollRect[0] = x + w - 5;
        this.libraryScrollRect[1] = listY;
        this.libraryScrollRect[2] = 5;
        this.libraryScrollRect[3] = listH;
        drawScrollBar(g, x + w - 5, listY, 5, listH, this.presetScroll, this.presetMaxScroll, total);
    }

    private void drawPresetGallery(GuiGraphicsExtractor g) {
        UiThemeConfig cfg = Ui.theme();
        float openT = UiAnimator.smooth("modal:fwgal", 1.0f, 20.0f, 0.0f);
        int w = Math.min(476, this.width - 14);
        int h = Math.min(276, this.height - 14);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2 + Math.round((1.0f - UiAnimator.easeOutCubic(openT)) * 6.0f);
        Ui.roundedFill(g, x + 3, y + 4, w, h, cfg.panelRadius(), UiAnimator.withAlpha(0x55000000, openT));
        Ui.roundedFrame(g, x, y, w, h, cfg.panelRadius(), UiAnimator.withAlpha(cfg.panelBgElevated(), openT), UiAnimator.withAlpha(cfg.accent(), openT));
        Ui.dockHeader(g, this.font, x + 1, y + 1, w - 2, 14, "烟花预设图库 · 按住预览图可 3D 拖拽旋转（双击复位）", true);

        // Category filter tabs across the top
        String[] cats = FireworkRegistry.categories();
        int ty = y + 18;
        int tx = x + 6;
        int closeBtnW = 36;
        int maxCatRight = x + w - closeBtnW - 10;
        int activeCatX = tx;
        int activeCatW = 24;
        for (int i = 0; i <= cats.length; i++) {
            String label = i == 0 ? "全部" : cats[i - 1];
            int tw = Math.max(24, Ui.textWidth(this.font, label) + 8);
            if (tx + tw > maxCatRight) {
                break;
            }
            if (this.categoryIndex == i) {
                activeCatX = tx;
                activeCatW = tw;
            }
            Ui.button(g, this.font, tx, ty, tw, 12, label,
                    hover(tx, ty, tw, 12), true, this.categoryIndex == i);
            hot("fwgal:cat:" + i, tx, ty, tw, 12);
            tx += tw + 3;
        }
        Ui.slidingIndicator(g, "ind:fwgalCat", activeCatX + 3, Math.max(8, activeCatW - 6), ty + 11, 2, cfg.accent2());
        Ui.button(g, this.font, x + w - 6 - closeBtnW, ty, closeBtnW, 12, "关闭",
                hover(x + w - 6 - closeBtnW, ty, closeBtnW, 12), true);
        hot("fwgal:close", x + w - 6 - closeBtnW, ty, closeBtnW, 12);

        int gridY = ty + 16;
        String activeCategory = this.categoryIndex <= 0 ? "全部"
                : cats[Math.min(this.categoryIndex - 1, cats.length - 1)];
        if ("节日".equals(activeCategory)) {
            int fy = ty + 15;
            Ui.button(g, this.font, x + 6, fy, 14, 11, "<", hover(x + 6, fy, 14, 11), true);
            Ui.button(g, this.font, x + 152, fy, 14, 11, ">", hover(x + 152, fy, 14, 11), true);
            String festName = this.festivalIndex <= 0 ? "全部节日 (" + this.filtered.size() + ")"
                    : FireworkRegistry.festivals().get(Math.min(this.festivalIndex - 1, FireworkRegistry.festivals().size() - 1)).zh()
                    + " (" + this.filtered.size() + ")";
            Ui.text(g, this.font, Ui.fit(this.font, festName, 126), x + 23, fy + 1, cfg.warn());
            hot("fwgal:fest:prev", x + 6, fy, 14, 11);
            hot("fwgal:fest:next", x + 152, fy, 14, 11);
            gridY = fy + 14;
        }

        int gridH = h - (gridY - y) - 6;
        this.presetGalleryY = gridY;
        this.presetGalleryH = gridH;

        int cols = Math.max(2, Math.min(3, (w - 16) / 138));
        int gap = 5;
        int cardW = (w - 14 - gap * (cols - 1)) / cols;
        int cardH = 98;
        int rows = (this.filtered.size() + cols - 1) / cols;
        int totalH = rows * (cardH + gap);
        this.presetGalleryMaxScroll = Math.max(0, totalH - gridH);
        if (this.presetGalleryScroll > this.presetGalleryMaxScroll) {
            this.presetGalleryScroll = this.presetGalleryMaxScroll;
        }

        int cardR = cfg.cardRadius();
        InteractivePresetPreview.beginGalleryRender();
        g.enableScissor(x + 4, gridY, x + w - 4, gridY + gridH);
        for (int i = 0; i < this.filtered.size(); i++) {
            FireworkPreset preset = this.filtered.get(i);
            int c = i % cols;
            int r = i / cols;
            int cx = x + 6 + c * (cardW + gap);
            int cy = gridY + r * (cardH + gap) - this.presetGalleryScroll;
            if (cy + cardH <= gridY || cy >= gridY + gridH) {
                continue;
            }
            boolean hov = hover(cx, cy, cardW, cardH) && this.mouseY >= gridY && this.mouseY < gridY + gridH;
            float hovT = UiAnimator.hoverLevel("fwgcard:" + i, hov);
            Ui.roundedFrame(g, cx, cy, cardW, cardH, cardR,
                    Ui.lerpColor(cfg.panelBg(), cfg.panelBgElevated(), hovT),
                    Ui.lerpColor(cfg.border(), cfg.accent(), hovT));
            int imgW = cardW - 8;
            int imgH = 56;
            boolean imgHov = hover(cx + 4, cy + 4, imgW, imgH) && this.mouseY >= gridY && this.mouseY < gridY + gridH;
            InteractivePresetPreview.drawFirework(g, this.font, preset, i, cx + 4, cy + 4, imgW, imgH, imgHov);
            Ui.text(g, this.font, Ui.fit(this.font, preset.zh, cardW - 8), cx + 4, cy + 63, cfg.text());
            Ui.text(g, this.font, Ui.fit(this.font, preset.family.en + " · " + preset.category, cardW - 8),
                    cx + 4, cy + 73, cfg.textDim());
            int bw = (cardW - 12) / 2;
            int by = cy + 84;
            Ui.button(g, this.font, cx + 4, by, bw, 11, "试放预览", hover(cx + 4, by, bw, 11), true);
            Ui.button(g, this.font, cx + 8 + bw, by, bw, 11, "+ 加入时间线", hover(cx + 8 + bw, by, bw, 11), true, true);
            hot("fwgal:spawn:" + i, cx + 4, by, bw, 11);
            hot("fwgal:add:" + i, cx + 8 + bw, by, bw, 11);
        }
        g.disableScissor();
        drawScrollBar(g, x + w - 5, gridY, 3, gridH, this.presetGalleryScroll, this.presetGalleryMaxScroll, totalH);
    }

    private void drawEditor(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        UiThemeConfig cfg = Ui.theme();
        this.editorPanelX = x;
        this.editorPanelW = w;
        Ui.dockPanel(g, x, y, w, h, false);
        Shot shot = selectedShot();
        Ui.dockHeader(g, this.font, x + 1, y + 1, w - 2, 12, shot == null ? "镜头参数" : "参数 · " + shot.preset().zh, true, true);
        int listY = y + 14;
        int listH = h - 15;
        this.editorY = listY;
        this.editorH = listH;
        if (shot == null) {
            Ui.text(g, this.font, "左侧点击烟花加入时间线", x + 6, listY + 4, cfg.textDim());
            this.editorMaxScroll = 0;
            return;
        }
        int innerX = x + 4;
        int innerW = w - 10;
        int labelW = Math.min(56, Math.max(40, innerW / 4));
        boolean textShot = shot.preset().family == FireworkFamily.TEXT;
        boolean colorOn = !shot.colorFrames.isEmpty();
        int frames = shot.colorFrames.size();
        int rows = 3 + (textShot ? 1 : 0) + 3 + 10 + 6 + 3 + 1 + frames + (colorOn && frames < 5 ? 1 : 0) + 1;
        int contentHeight = rows * 12 + 8 * 11 + 10;
        this.editorMaxScroll = Math.max(0, contentHeight - listH);
        if (this.editorScroll > this.editorMaxScroll) {
            this.editorScroll = this.editorMaxScroll;
        }
        g.enableScissor(x + 1, listY, x + w - 1, listY + listH);
        int ry = listY - this.editorScroll;

        ry = section(g, innerX, ry, innerW, "烟花");
        rowText(g, innerX, ry, innerW, labelW, "预设", shot.preset().zh);
        ry += 12;
        rowText(g, innerX, ry, innerW, labelW, "类型", shot.preset().family.zh + " / " + shot.preset().family.en);
        ry += 12;
        rowText(g, innerX, ry, innerW, labelW, "颜色", presetColorText(shot));
        ry += 12;
        if (textShot) {
            boolean editingText = "TEXT".equals(this.editKey);
            int tx = innerX + labelW;
            int tw = innerW - labelW;
            Ui.text(g, this.font, "文本", innerX, ry + 1, Ui.TEXT_DIM);
            String display = editingText ? this.editBuffer : (shot.text.isBlank() ? shot.preset().defaultText : shot.text);
            int cyc = 14;
            drawValueBox(g, tx, ry, tw - cyc - 2, 11, "TEXT", display, 0);
            hot("e:TEXT", tx, ry, tw - cyc - 2, 11);
            Ui.button(g, this.font, tx + tw - cyc, ry, cyc, 11, "例", hover(tx + tw - cyc, ry, cyc, 11) && inEditor(), true);
            hot("act:textcycle", tx + tw - cyc, ry, cyc, 11);
            ry += 12;
        }

        ry = section(g, innerX, ry, innerW, "时间");
        ry = valueRow(g, innerX, ry, innerW, labelW, "时间", "TIME", Ui.fmt(shot.time / 20.0, 1) + "s");
        ry = valueRow(g, innerX, ry, innerW, labelW, "时长", "DURATION", shot.duration > 0 ? Ui.fmt(shot.duration / 20.0, 1) + "s" : "自动");
        ry = valueRow(g, innerX, ry, innerW, labelW, "尺寸", "SCALE", Ui.fmt(shot.scale, 2));

        ry = section(g, innerX, ry, innerW, "爆炸位置");
        ry = valueRow(g, innerX, ry, innerW, labelW, "爆炸 X", "X", Ui.fmt(shot.offX, 1));
        ry = valueRow(g, innerX, ry, innerW, labelW, "爆炸 Y", "Y", Ui.fmt(shot.offY, 1));
        ry = valueRow(g, innerX, ry, innerW, labelW, "爆炸 Z", "Z", Ui.fmt(shot.offZ, 1));

        ry = section(g, innerX, ry, innerW, "发射位置" + (shot.customLaunch ? " (自定义)" : " (贴地)"));
        double[] lpOff = resolvedLaunchOffset(shot);
        ry = valueRow(g, innerX, ry, innerW, labelW, "发射 X", "LX", Ui.fmt(lpOff[0], 1));
        ry = valueRow(g, innerX, ry, innerW, labelW, "发射 Y", "LY", Ui.fmt(lpOff[1], 1));
        ry = valueRow(g, innerX, ry, innerW, labelW, "发射 Z", "LZ", Ui.fmt(lpOff[2], 1));
        if (inEditorView(ry)) {
            boolean rstHov = hover(innerX, ry, innerW, 11) && inEditor();
            Ui.button(g, this.font, innerX, ry, innerW, 11, "重置发射到地面", rstHov, shot.customLaunch);
            if (shot.customLaunch) {
                hot("act:resetlaunch", innerX, ry, innerW, 11);
            }
        }
        ry += 12;
        ry = valueRow(g, innerX, ry, innerW, labelW, "随机 X", "JX", Ui.fmt(shot.spreadX, 1));
        ry = valueRow(g, innerX, ry, innerW, labelW, "随机 Y", "JY", Ui.fmt(shot.spreadY, 1));
        ry = valueRow(g, innerX, ry, innerW, labelW, "随机 Z", "JZ", Ui.fmt(shot.spreadZ, 1));

        ry = section(g, innerX, ry, innerW, "物理效果");
        ry = valueRow(g, innerX, ry, innerW, labelW, "重力", "GRAV", Ui.fmt(shot.effects.gravity, 2));
        ry = valueRow(g, innerX, ry, innerW, labelW, "闪烁", "TWINKLE", Ui.fmt(shot.effects.twinkle, 2));
        ry = valueRow(g, innerX, ry, innerW, labelW, "尾焰", "TRAIL", Ui.fmt(shot.effects.trail, 2));
        ry = valueRow(g, innerX, ry, innerW, labelW, "碎屑", "DEBRIS", Ui.fmt(shot.effects.debris, 2));
        ry = valueRow(g, innerX, ry, innerW, labelW, "烟尘", "SMOKE", Ui.fmt(shot.effects.smoke, 2));
        ry = valueRow(g, innerX, ry, innerW, labelW, "金粉", "GLITTER", Ui.fmt(shot.effects.glitter, 2));

        ry = section(g, innerX, ry, innerW, "开关");
        ry = toggleRow(g, innerX, ry, innerW, "升空尾迹", shot.launch, "tgl:launch");
        ry = toggleRow(g, innerX, ry, innerW, "爆炸音效", shot.sound, "tgl:sound");
        ry = toggleRow(g, innerX, ry, innerW, "启用该发", shot.enabled, "tgl:enabled");

        ry = section(g, innerX, ry, innerW, "颜色");
        ry = toggleRow(g, innerX, ry, innerW, "自定义颜色", colorOn, "tgl:color");
        if (colorOn) {
            for (int i = 0; i < shot.colorFrames.size(); i++) {
                ColorFrame frame = shot.colorFrames.get(i);
                Ui.text(g, this.font, "帧" + (i + 1), innerX, ry + 1, Ui.TEXT_DIM);
                int bx = innerX + 22;
                int sw = 14;
                g.fill(bx, ry, bx + sw, ry + 10, 0xFF000000 | frame.rgb);
                g.fill(bx, ry, bx + sw, ry + 1, 0x55FFFFFF);
                hot("cp:open:" + i, bx, ry, sw, 10);
                int minusX = bx + sw + 3;
                int plusX = minusX + 13;
                Ui.button(g, this.font, minusX, ry, 10, 10, "-", hover(minusX, ry, 10, 10) && inEditor(), true);
                Ui.button(g, this.font, plusX, ry, 10, 10, "+", hover(plusX, ry, 10, 10) && inEditor(), true);
                hot("cp:at:-1:" + i, minusX, ry, 10, 10);
                hot("cp:at:1:" + i, plusX, ry, 10, 10);
                Ui.text(g, this.font, Math.round(frame.at * 100) + "%", plusX + 13, ry + 1, Ui.TEXT);
                int delX = innerX + innerW - 10;
                Ui.button(g, this.font, delX, ry, 10, 10, "x", hover(delX, ry, 10, 10) && inEditor(), true);
                hot("cp:del:" + i, delX, ry, 10, 10);
                ry += 12;
            }
            if (shot.colorFrames.size() < 5) {
                boolean hov = hover(innerX, ry, 70, 11) && inEditor();
                Ui.button(g, this.font, innerX, ry, 70, 11, "添加过渡帧", hov, true);
                hot("cp:add", innerX, ry, 70, 11);
                ry += 12;
            }
        }

        boolean hov = hover(innerX, ry, innerW, 12);
        Ui.button(g, this.font, innerX, ry, innerW, 12, "预览这一发", hov, true);
        hot("act:preview", innerX, ry, innerW, 12);
        g.disableScissor();
        this.editorScrollRect[0] = x + w - 6;
        this.editorScrollRect[1] = listY;
        this.editorScrollRect[2] = 6;
        this.editorScrollRect[3] = listH;
        drawScrollBar(g, x + w - 6, listY, 6, listH, this.editorScroll, this.editorMaxScroll, contentHeight);
    }

    private String presetColorText(Shot shot) {
        FireworkPreset preset = shot.preset();
        if (preset == null) {
            return "?";
        }
        if (!shot.colorFrames.isEmpty()) {
            return "自定义 " + shot.colorFrames.size() + " 帧";
        }
        if (preset.colorMode == ColorMode.RAINBOW) {
            return "彩虹";
        }
        return "#" + Integer.toHexString(preset.color1).toUpperCase()
                + (preset.colorMode == ColorMode.GRADIENT ? " → #" + Integer.toHexString(preset.color2).toUpperCase() : "");
    }

    private void drawTimeline(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        UiThemeConfig cfg = Ui.theme();
        this.timelineX = x;
        this.timelineY = y;
        this.timelineW = w;
        this.timelineH = h;
        Ui.dockPanel(g, x, y, w, h, false);
        Ui.dockHeader(g, this.font, x + 1, y + 1, w - 2, 12, "时间线", false, true);
        int zoomX = Math.max(x + 44, x + w - 62);
        int dupX = x + 46;
        if (dupX + 52 <= zoomX - 2) {
            Ui.button(g, this.font, dupX, y + 1, 24, 11, "复制", hover(dupX, y + 1, 24, 11), selectedShot() != null);
            Ui.button(g, this.font, dupX + 26, y + 1, 24, 11, "删除", hover(dupX + 26, y + 1, 24, 11), selectedShot() != null);
            if (selectedShot() != null) {
                hot("shot:dup", dupX, y + 1, 24, 11);
                hot("shot:del", dupX + 26, y + 1, 24, 11);
            }
        }
        int stashX = dupX + 54;
        if (stashX + 90 <= zoomX - 2) {
            Ui.button(g, this.font, stashX, y + 1, 28, 11, "预览", hover(stashX, y + 1, 28, 11), true);
            Ui.button(g, this.font, stashX + 30, y + 1, 28, 11, "暂存", hover(stashX + 30, y + 1, 28, 11), true);
            Ui.button(g, this.font, stashX + 60, y + 1, 28, 11, "恢复", hover(stashX + 60, y + 1, 28, 11),
                    ShowStore.loadStash() != null);
            hot("act:previewshow", stashX, y + 1, 28, 11);
            hot("act:stash", stashX + 30, y + 1, 28, 11);
            hot("act:stashload", stashX + 60, y + 1, 28, 11);
        }
        Ui.button(g, this.font, zoomX, y + 1, 12, 11, "-", hover(zoomX, y + 1, 12, 11), true);
        Ui.button(g, this.font, zoomX + 46, y + 1, 12, 11, "+", hover(zoomX + 46, y + 1, 12, 11), true);
        hot("tl:zoomout", zoomX, y + 1, 12, 11);
        hot("tl:zoomin", zoomX + 46, y + 1, 12, 11);
        int end = timelineEnd();
        int span = this.timelineSpan > 0 ? Math.min(this.timelineSpan, end) : end;
        span = Math.max(40, span);
        this.timelineOffset = clamp(this.timelineOffset, 0, Math.max(0, end - span));
        String spanTxt = Ui.fmt(span / 20.0, 1) + "s";
        Ui.text(g, this.font, spanTxt, zoomX + 12 + (34 - Ui.textWidth(this.font, spanTxt)) / 2, y + 3, cfg.textDim());

        Shot selInfo = selectedShot();
        if (selInfo != null) {
            int infoX = stashX + 94;
            int infoW = zoomX - infoX - 6;
            if (infoW > 40) {
                String infoText = selInfo.preset().zh + " · " + Ui.fmt(selInfo.effectiveDuration() / 20.0, 1) + "s";
                Ui.text(g, this.font, Ui.fit(this.font, infoText, infoW), infoX, y + 3, cfg.textDim());
            }
        }

        int trackX = x + 4;
        int trackW = w - 8;
        int trackY = y + 15;
        int trackH = Math.max(18, h - 20);
        this.timelineTrackX = trackX;
        this.timelineTrackY = trackY;
        this.timelineTrackW = trackW;
        this.timelineScale = trackW / (double) Math.max(1, span);
        Ui.roundedFill(g, trackX, trackY, trackW, trackH, cfg.microRadius(trackH), cfg.inputBg(false));
        g.enableScissor(trackX, trackY, trackX + trackW, trackY + trackH);

        int step = 20;
        if (this.timelineScale * step < 6) {
            step = 100;
        }
        int firstTick = (this.timelineOffset / step) * step;
        for (int tick = firstTick; tick <= this.timelineOffset + span; tick += step) {
            int tx = trackX + (int) ((tick - this.timelineOffset) * this.timelineScale);
            if (tx < trackX || tx > trackX + trackW) {
                continue;
            }
            boolean major = tick % (step * 5) == 0;
            g.fill(tx, trackY, tx + 1, trackY + (major ? 6 : 3), major ? 0xFF6E7E9E : 0xFF3A4560);
            if (major && tx + 18 < trackX + trackW) {
                Ui.text(g, this.font, (tick / 20) + "s", tx + 2, trackY + 1, Ui.TEXT_DIM);
            }
        }
        computeTimelineLanes();
        int laneCount = 1;
        for (int lane : this.timelineLanes) {
            laneCount = Math.max(laneCount, lane + 1);
        }
        int lanesTop = trackY + 9;
        int lanesH = Math.max(8, trackH - 9);
        int laneH = Math.max(4, lanesH / Math.max(1, laneCount));
        this.timelineLaneHeight = laneH;
        int clipH = Math.max(4, laneH - 2);
        int clipR = cfg.microRadius(clipH);
        for (int i = 0; i < this.show.shots.size(); i++) {
            Shot shot = this.show.shots.get(i);
            FireworkPreset preset = shot.preset();
            int color = preset == null ? 0xFFFFFF : preset.color1;
            int cx = trackX + (int) ((shot.time - this.timelineOffset) * this.timelineScale);
            int cw = Math.max(6, (int) (shot.effectiveDuration() * this.timelineScale));
            int lane = i < this.timelineLanes.length ? this.timelineLanes[i] : 0;
            int clipY = lanesTop + lane * laneH;
            boolean selected = i == this.selectedShot;
            int fill = 0xFF000000 | darken(color, 0.42);
            Ui.roundedFrame(g, cx, clipY, cw, clipH, clipR, fill, selected ? 0xFFFFFFFF : 0xFF3A4560);
            if (selected && cw > 4) {
                g.fill(cx + Math.min(1, clipR), clipY, cx + cw - Math.min(1, clipR), clipY + 1, Ui.ACCENT2);
            }
            if (cw > 40 && clipH >= 9) {
                String label = "时长 " + Ui.fmt(shot.effectiveDuration() / 20.0, 1) + "s " + preset.zh;
                Ui.text(g, this.font, Ui.fit(this.font, label, cw - 4), cx + 2, clipY + (clipH - Ui.lineHeight(this.font)) / 2, 0xFFF2F5FF);
            }
            g.fill(cx + cw - 2, clipY, cx + cw, clipY + clipH, selected ? 0xFFFFFFFF : 0x66FFFFFF);
        }
        int head = ShowRunner.isPlaying() ? ShowRunner.age() : (selectedShot() == null ? 0 : selectedShot().time);
        int hx = trackX + (int) ((head - this.timelineOffset) * this.timelineScale);
        g.fill(hx, trackY, hx + 1, trackY + trackH, 0xFFFF6688);
        g.disableScissor();
        this.timelineScrollRect[0] = trackX;
        this.timelineScrollRect[1] = y + h - 6;
        this.timelineScrollRect[2] = trackW;
        this.timelineScrollRect[3] = 4;
        if (end > span) {
            int barY = y + h - 6;
            int sr = Math.min(1, cfg.microRadius(4));
            Ui.roundedFill(g, trackX, barY, trackW, 4, sr, 0x66000000);
            int thumbW = Math.max(14, (int) ((long) trackW * span / end));
            int barX = trackX + (int) ((long) (trackW - thumbW) * this.timelineOffset / Math.max(1, end - span));
            Ui.roundedFill(g, barX, barY, thumbW, 4, sr, 0xFF8FA6C8);
        }
    }

    private int timelineEnd() {
        int max = 200;
        for (Shot shot : this.show.shots) {
            max = Math.max(max, shot.time + shot.effectiveDuration());
        }
        max = Math.max(max, this.show.durationTicks());
        if (this.timelineSpan > 0) {
            max = Math.max(max, this.timelineSpan);
        }
        return max;
    }

    private void drawFooter(GuiGraphicsExtractor g, int x, int y, int w) {
        UiThemeConfig cfg = Ui.theme();
        int oy = y;
        Ui.text(g, this.font, "原点", x, oy + 2, cfg.textDim());
        int bx = x + 22;
        int bw = 34;
        for (OriginMode mode : OriginMode.values()) {
            boolean active = this.show.originMode == mode;
            boolean hov = hover(bx, oy, bw, 11);
            Ui.button(g, this.font, bx, oy, bw, 11, mode.zh, hov, true, active);
            hot("origin:" + mode.name(), bx, oy, bw, 11);
            bx += bw + 2;
        }
        if (this.show.originMode == OriginMode.MANUAL) {
            bx += 3;
            bx = manualField(g, bx, oy, "X", "M_X", this.show.manualX, 30);
            bx = manualField(g, bx, oy, "Y", "M_Y", this.show.manualY, 30);
            bx = manualField(g, bx, oy, "Z", "M_Z", this.show.manualZ, 30);
        } else {
            String hint = switch (this.show.originMode) {
                case PLAYER -> "播放时取玩家前方 30 格";
                case CROSSHAIR -> "播放时取准星命中点";
                case FEET -> "播放时取脚下";
                default -> "";
            };
            Ui.text(g, this.font, hint, bx + 4, oy + 2, cfg.textDim());
        }
        int rightX = x + w;
        int toggleW = 42;
        int loopX = rightX - toggleW;
        Ui.toggle(g, this.font, loopX, oy, toggleW, 11, "循环", this.show.loop, hover(loopX, oy, toggleW, 11));
        hot("tgl:loop", loopX, oy, toggleW, 11);
        int pickW = 54;
        int pickX = loopX - pickW - 3;
        Ui.button(g, this.font, pickX, oy, pickW, 11, "视角取点", hover(pickX, oy, pickW, 11), true);
        hot("act:pick", pickX, oy, pickW, 11);
        int keyX = pickX - 32;
        Ui.button(g, this.font, keyX, oy, 29, 11, "键位", hover(keyX, oy, 29, 11), true);
        hot("act:shortcuts", keyX, oy, 29, 11);

        // Parallel workspace: Particle System tab lives in top bar (no subordinate back button here)
        int ay = y + 13;
        int ax = x;
        ax = actionButton(g, ax, ay, 36, "播放", "act:play", ShowRunner.isPlaying() ? cfg.ok() : cfg.text());
        ax = actionButton(g, ax, ay, 32, "停止", "act:stop", cfg.warn());
        ax = actionButton(g, ax, ay, 46, "清空粒子", "act:clear", cfg.err());
        ax = actionButton(g, ax, ay, 46, "自动编排", "act:auto", cfg.accent());
        ax = actionButton(g, ax, ay, 46, "AI编排", "act:ai", cfg.accent2());
        ax = actionButton(g, ax, ay, 32, "保存", "act:save", cfg.text());
        ax = actionButton(g, ax, ay, 32, "读取", "act:load", cfg.text());
        ax = actionButton(g, ax, ay, 32, "导出", "act:export", cfg.accent2());
        ax = actionButton(g, ax, ay, 32, "教程", "act:tutorial", cfg.text());
        ax = actionButton(g, ax, ay, 32, "关闭", "act:close", cfg.text());
    }

    private int manualField(GuiGraphicsExtractor g, int x, int y, String label, String field, double value, int w) {
        Ui.text(g, this.font, label, x, y + 2, Ui.theme().textDim());
        int vx = x + 9;
        boolean editing = field.equals(this.editKey);
        drawValueBox(g, vx, y, w, 11, field, editing ? this.editBuffer : Ui.fmt(value, 0), 0);
        hot("e:" + field, vx, y, w, 11);
        return vx + w + 3;
    }

    private int actionButton(GuiGraphicsExtractor g, int x, int y, int w, String label, String id, int color) {
        UiThemeConfig cfg = Ui.theme();
        boolean hov = hover(x, y, w, 12);
        float hovT = UiAnimator.hoverLevel("fwact:" + id, hov);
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

    private int section(GuiGraphicsExtractor g, int x, int y, int w, String title) {
        if (y + 10 > this.editorY - 20 && y < this.editorY + this.editorH + 20) {
            Ui.sectionHeader(g, this.font, x, y, w, 10, title);
        }
        return y + 11;
    }

    private void rowText(GuiGraphicsExtractor g, int x, int y, int w, int labelW, String label, String value) {
        if (!inEditorView(y)) {
            return;
        }
        Ui.text(g, this.font, label, x, y + 1, Ui.TEXT_DIM);
        Ui.text(g, this.font, Ui.fit(this.font, value, w - labelW), x + labelW, y + 1, Ui.TEXT);
    }

    private int valueRow(GuiGraphicsExtractor g, int x, int y, int w, int labelW, String label, String field, String display) {
        if (!inEditorView(y)) {
            return y + 12;
        }
        Ui.text(g, this.font, label, x, y + 1, Ui.TEXT_DIM);
        int bx = x + labelW;
        int bw = w - labelW;
        int btn = 12;
        int vw = Math.min(90, Math.max(22, bw - btn * 2 - 4));
        boolean hm = hover(bx, y, btn, 11) && inEditor();
        boolean hp = hover(bx + btn + vw + 2, y, btn, 11) && inEditor();
        Ui.button(g, this.font, bx, y, btn, 11, "-", hm, true);
        Ui.button(g, this.font, bx + btn + vw + 2, y, btn, 11, "+", hp, true);
        boolean editing = field.equals(this.editKey);
        drawValueBox(g, bx + btn + 1, y, vw, 11, field, editing ? this.editBuffer : display, 0);
        hot("f:" + field + ":-1", bx, y, btn, 11);
        hot("f:" + field + ":1", bx + btn + vw + 2, y, btn, 11);
        hot("e:" + field, bx + btn + 1, y, vw, 11);
        return y + 12;
    }

    private int toggleRow(GuiGraphicsExtractor g, int x, int y, int w, String label, boolean on, String id) {
        if (!inEditorView(y)) {
            return y + 12;
        }
        int tw = Math.min(w, 104);
        Ui.toggle(g, this.font, x, y, tw, 11, label, on, hover(x, y, tw, 11) && inEditor());
        hot(id, x, y, tw, 11);
        return y + 12;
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

    private void drawScrollBar(GuiGraphicsExtractor g, int x, int y, int w, int h, int scroll, int maxScroll, int total) {
        int sr = Math.min(2, Ui.theme().microRadius(w));
        Ui.roundedFill(g, x, y, w, h, sr, 0x66000000);
        if (maxScroll <= 0 || total <= 0 || h <= 0) {
            return;
        }
        int barH = Math.max(10, (int) ((long) h * h / total));
        int barY = y + (int) ((long) (h - barH) * scroll / maxScroll);
        Ui.roundedFill(g, x, barY, w, barH, sr, 0xFF8FA6C8);
    }

    private static boolean inRect(int[] rect, double mx, double my) {
        return rect[2] > 0 && mx >= rect[0] - 1 && mx < rect[0] + rect[2] + 1
                && my >= rect[1] && my < rect[1] + rect[3];
    }

    private void updateScroll(int target, double mx, double my) {
        if (target == 1 && this.libraryScrollRect[3] > 0) {
            double t = (my - this.libraryScrollRect[1]) / Math.max(1, this.libraryScrollRect[3]);
            this.presetScroll = (int) clamp(t * this.presetMaxScroll, 0, this.presetMaxScroll);
        } else if (target == 2 && this.editorScrollRect[3] > 0) {
            double t = (my - this.editorScrollRect[1]) / Math.max(1, this.editorScrollRect[3]);
            this.editorScroll = (int) clamp(t * this.editorMaxScroll, 0, this.editorMaxScroll);
        } else if (target == 3) {
            int end = timelineEnd();
            int span = this.timelineSpan > 0 ? Math.min(this.timelineSpan, end) : end;
            if (end > span && this.timelineScrollRect[2] > 0) {
                double t = (mx - this.timelineScrollRect[0]) / Math.max(1, this.timelineScrollRect[2]);
                this.timelineOffset = (int) clamp(t * (end - span), 0, end - span);
            }
        }
    }

    private void drawLoadDialog(GuiGraphicsExtractor g) {
        int w = Math.min(250, this.width - 30);
        int h = Math.min(200, this.height - 30);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        Ui.frame(g, x, y, w, h, 0xF0181E2B, Ui.ACCENT2);
        Ui.text(g, this.font, "读取烟花秀", x + 6, y + 5, Ui.ACCENT2);
        Ui.text(g, this.font, "目录: config/particlepanel/shows", x + 6, y + 16, Ui.TEXT_DIM);
        if (this.showFiles.isEmpty()) {
            Ui.text(g, this.font, "还没有保存过烟花秀", x + 6, y + 32, Ui.WARN);
        }
        int listY = y + 28;
        int listH = h - 84;
        int rowH = 13;
        int total = this.showFiles.size() * rowH;
        int maxScroll = Math.max(0, total - listH);
        if (this.dialogScroll > maxScroll) {
            this.dialogScroll = maxScroll;
        }
        g.enableScissor(x + 1, listY, x + w - 1, listY + listH);
        int ry = listY - this.dialogScroll;
        for (int i = 0; i < this.showFiles.size(); i++) {
            String name = this.showFiles.get(i);
            boolean visible = ry + rowH > listY && ry < listY + listH;
            boolean hov = visible && hover(x + 2, ry, w - 4, rowH - 1);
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
        int iy = y + h - 40;
        Ui.text(g, this.font, "路径", x + 6, iy + 2, Ui.TEXT_DIM);
        drawValueBox(g, x + 30, iy, w - 116, 12, "IMPORT_PATH", this.importPathInput, 0);
        hot("e:IMPORT_PATH", x + 30, iy, w - 116, 12);
        Ui.button(g, this.font, x + w - 82, iy, 32, 12, "浏览", hover(x + w - 82, iy, 32, 12), true);
        hot("dlg:pickfile", x + w - 82, iy, 32, 12);
        Ui.button(g, this.font, x + w - 46, iy, 40, 12, "导入", hover(x + w - 46, iy, 40, 12), true);
        hot("dlg:import", x + w - 46, iy, 40, 12);
        int by = y + h - 22;
        Ui.button(g, this.font, x + w / 2 - 30, by, 60, 15, "关闭", hover(x + w / 2 - 30, by, 60, 15), true);
        hot("dlg:close", x + w / 2 - 30, by, 60, 15);
    }

    private static final String[][] GUIDE_STEPS = {
            {"① 添加烟花", "点击左侧烟花库中的任意一项，把它加入时间线。\n也可以先在分类里挑一个节日。"},
            {"② 排时间线", "在底部时间线上左右拖动色块改时间，拖色块右边缘改持续时长。\n滚轮或拖动滚动条可以平移视图。"},
            {"③ 调物理参数", "在右侧「物理效果」里调重力、碎屑、烟尘、金粉等。\n数字可直接点击输入。"},
            {"④ 预览整场", "点下方「播放」预览整场。播放结束后会自动暂存当前时间线。"},
            {"⑤ 保存或导出", "点「导出」可生成带按钮的命令方块结构；点「AI编排」可让 AI 生成整场。"}
    };

    private void startGuide() {
        this.guideActive = true;
        this.guideStep = 0;
        TutorialState.markGuideSeen();
    }

    private String guidePrefix() {
        return switch (this.guideStep) {
            case 0 -> "fw:";
            case 2 -> "f:";
            case 3 -> "act:play";
            case 4 -> "act:export";
            default -> "";
        };
    }

    private void advanceGuide() {
        this.guideStep++;
        if (this.guideStep >= GUIDE_STEPS.length) {
            this.guideActive = false;
            this.status("教程完成，玩得开心！");
        }
    }

    private int[] guideTargetRect() {
        switch (this.guideStep) {
            case 0 -> {
                for (Hot hot : this.hots) {
                    if (hot.id.startsWith("fw:")) {
                        return new int[]{hot.x, hot.y, hot.w, hot.h};
                    }
                }
                return new int[]{this.presetListY, this.presetListY, 120, 80};
            }
            case 1 -> {
                return new int[]{this.timelineX, this.timelineY, this.timelineW, this.timelineH};
            }
            case 2 -> {
                return new int[]{Math.max(0, this.editorPanelX), this.editorY, Math.max(60, this.editorPanelW), Math.max(40, this.editorH)};
            }
            case 3, 4 -> {
                for (Hot hot : this.hots) {
                    String prefix = this.guideStep == 3 ? "act:play" : "act:export";
                    if (hot.id.equals(prefix)) {
                        return new int[]{hot.x, hot.y, hot.w, hot.h};
                    }
                }
                return new int[]{this.width / 2 - 80, this.height - 80, 160, 30};
            }
            default -> {
                return new int[]{this.width / 2 - 100, this.height / 2 - 40, 200, 80};
            }
        }
    }

    private void drawGuide(GuiGraphicsExtractor g) {
        if (this.loadOpen || this.pickerOpen || this.exportOpen || this.exportChoiceOpen
                || this.aiOpen || this.shortcutsOpen) {
            return;
        }
        int[] rect = guideTargetRect();
        int x = Math.max(0, rect[0] - 3);
        int y = Math.max(0, rect[1] - 3);
        int w = Math.min(this.width - x, rect[2] + 6);
        int h = Math.min(this.height - y, rect[3] + 6);
        int dim = 0x99000000;
        g.fill(0, 0, this.width, y, dim);
        g.fill(0, y + h, this.width, this.height, dim);
        g.fill(0, y, x, y + h, dim);
        g.fill(x + w, y, this.width, y + h, dim);
        g.fill(x, y, x + w, y + 1, Ui.ACCENT2);
        g.fill(x, y + h - 1, x + w, y + h, Ui.ACCENT2);
        g.fill(x, y, x + 1, y + h, Ui.ACCENT2);
        g.fill(x + w - 1, y, x + w, y + h, Ui.ACCENT2);

        String[] step = GUIDE_STEPS[this.guideStep];
        int boxW = Math.min(340, this.width - 20);
        int boxH = 74;
        int bx = Math.max(6, Math.min(this.width - boxW - 6, x));
        int by = y + h + 8;
        if (by + boxH > this.height - 6) {
            by = Math.max(6, y - boxH - 8);
        }
        Ui.frame(g, bx, by, boxW, boxH, 0xF0141A26, Ui.ACCENT2);
        Ui.text(g, this.font, step[0], bx + 6, by + 5, Ui.ACCENT2);
        int lineY = by + 18;
        for (String line : step[1].split("\n")) {
            Ui.text(g, this.font, Ui.fit(this.font, line, boxW - 12), bx + 6, lineY, Ui.TEXT);
            lineY += 11;
        }
        int btnY = by + boxH - 17;
        int nextW = 52;
        int exitW = 42;
        Ui.button(g, this.font, bx + 6, btnY, nextW, 12, "下一步", hover(bx + 6, btnY, nextW, 12), true);
        Ui.button(g, this.font, bx + boxW - exitW - 6, btnY, exitW, 12, "结束", hover(bx + boxW - exitW - 6, btnY, exitW, 12), true);
        hot("guide:next", bx + 6, btnY, nextW, 12);
        hot("guide:exit", bx + boxW - exitW - 6, btnY, exitW, 12);
        Ui.text(g, this.font, (this.guideStep + 1) + "/" + GUIDE_STEPS.length,
                bx + boxW - exitW - 10 - this.font.width("1/5"), by + 5, Ui.TEXT_DIM);
    }

    private boolean shouldSnapshot(String id) {
        return id.startsWith("fw:") || id.startsWith("shot:") || id.startsWith("f:")
                || id.startsWith("cp:") || id.startsWith("tgl:") || id.startsWith("shot:dup")
                || "ai:generate".equals(id) || "btn".equals(id);
    }

    private void pushUndo() {
        try {
            this.undoStack.push(ShowCodec.compact(this.show));
            while (this.undoStack.size() > 40) {
                this.undoStack.removeLast();
            }
            this.redoStack.clear();
        } catch (RuntimeException ignored) {
            // Best effort.
        }
    }

    private void undo() {
        if (this.undoStack.isEmpty()) {
            status("没有可撤销的操作");
            return;
        }
        try {
            this.redoStack.push(ShowCodec.compact(this.show));
            Show previous = ShowCodec.fromJson(this.undoStack.pop());
            if (previous != null) {
                this.show = previous;
                WorkspaceState.setFireworkShow(previous);
                this.selectedShot = Math.min(this.selectedShot, Math.max(0, this.show.shots.size() - 1));
                status("已撤销");
            }
        } catch (RuntimeException e) {
            status("撤销失败：" + e.getMessage());
        }
    }

    private void redo() {
        if (this.redoStack.isEmpty()) {
            status("没有可重做的操作");
            return;
        }
        try {
            this.undoStack.push(ShowCodec.compact(this.show));
            Show next = ShowCodec.fromJson(this.redoStack.pop());
            if (next != null) {
                this.show = next;
                WorkspaceState.setFireworkShow(next);
                this.selectedShot = Math.min(this.selectedShot, Math.max(0, this.show.shots.size() - 1));
                status("已重做");
            }
        } catch (RuntimeException e) {
            status("重做失败：" + e.getMessage());
        }
    }

    private void copySelectedShot() {
        Shot shot = selectedShot();
        if (shot == null) {
            status("没有选中的镜头");
            return;
        }
        this.copiedShot = shot.copy();
        status("已复制镜头：" + shot.preset().zh);
    }

    private void pasteShot() {
        if (this.copiedShot == null) {
            status("剪贴板里没有镜头");
            return;
        }
        pushUndo();
        Shot shot = this.copiedShot.copy();
        int base = selectedShot() == null ? 0 : selectedShot().time;
        shot.time = base + 10;
        this.show.shots.add(shot);
        this.show.sort();
        this.selectedShot = this.show.shots.indexOf(shot);
        status("已粘贴镜头");
    }

    private void deleteSelectedShot() {
        if (selectedShot() == null) {
            status("没有选中的镜头");
            return;
        }
        pushUndo();
        this.show.shots.remove(this.selectedShot);
        this.selectedShot = Math.max(0, this.selectedShot - 1);
        status("已删除镜头");
    }

    private void drawShortcutsDialog(GuiGraphicsExtractor g) {
        int w = Math.min(360, this.width - 16);
        int h = Math.min(240, this.height - 16);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        Ui.frame(g, x, y, w, h, 0xFA141A26, Ui.ACCENT2);
        Ui.text(g, this.font, "快捷键（点击一行后按新按键）", x + 8, y + 6, Ui.ACCENT2);
        int ry = y + 22;
        for (int i = 0; i < ShortcutConfig.ACTIONS.length; i++) {
            String action = ShortcutConfig.ACTIONS[i];
            boolean rebinding = action.equals(this.rebindingAction);
            boolean hov = hover(x + 6, ry, w - 12, 16);
            Ui.frame(g, x + 6, ry, w - 12, 16, rebinding ? 0xFF2A4A33 : (hov ? Ui.BTN_HOVER : Ui.BTN), Ui.BORDER);
            Ui.text(g, this.font, ShortcutConfig.LABELS[i], x + 10, ry + 3, Ui.TEXT);
            String keyText = rebinding ? "按新键…" : this.shortcuts.display(action);
            Ui.text(g, this.font, keyText, x + w - 14 - this.font.width(keyText), ry + 3, rebinding ? Ui.OK : Ui.ACCENT2);
            hot("sc:" + action, x + 6, ry, w - 12, 16);
            ry += 18;
        }
        int by = y + h - 20;
        Ui.button(g, this.font, x + w - 70, by, 62, 14, "关闭", hover(x + w - 70, by, 62, 14), true);
        hot("sc:close", x + w - 70, by, 62, 14);
    }

    private void generateAiShow() {
        ShowGenerator.Settings settings = new ShowGenerator.Settings();
        settings.durationSeconds = this.aiDuration;
        settings.theme = this.aiTheme;
        settings.festivalId = this.aiFestival <= 0 ? null
                : FireworkRegistry.festivals().get(Math.min(this.aiFestival - 1, FireworkRegistry.festivals().size() - 1)).id();
        settings.density = this.aiDensity;
        settings.scale = this.aiScale;
        settings.patternPercent = this.aiPattern;
        settings.finale = this.aiFinale;
        try {
            Show generated = ShowGenerator.generate(settings);
            generated.originMode = this.show.originMode;
            generated.manualX = this.show.manualX;
            generated.manualY = this.show.manualY;
            generated.manualZ = this.show.manualZ;
            ShowStore.stash(this.show);
            this.show = generated;
            WorkspaceState.setFireworkShow(generated);
            this.selectedShot = 0;
            this.editorScroll = 0;
            this.aiOpen = false;
            status("AI 已生成 " + generated.shots.size() + " 发 / " + this.aiDuration + "s：" + generated.name);
        } catch (RuntimeException e) {
            this.aiOpen = false;
            status("AI 生成失败：" + e.getMessage());
        }
    }

    /** Native-ish Swing directory/file picker (AWT dialogs are not available for GLFW windows). */
    private String choosePath(boolean directory) {
        try {
            final String[] result = {null};
            javax.swing.SwingUtilities.invokeAndWait(() -> {
                javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
                chooser.setDialogTitle(directory ? "选择导出目录" : "选择烟花秀方案 JSON");
                chooser.setFileSelectionMode(directory
                        ? javax.swing.JFileChooser.DIRECTORIES_ONLY : javax.swing.JFileChooser.FILES_ONLY);
                chooser.setCurrentDirectory(Minecraft.getInstance().gameDirectory);
                if (chooser.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION
                        && chooser.getSelectedFile() != null) {
                    result[0] = chooser.getSelectedFile().getAbsolutePath();
                }
            });
            return result[0];
        } catch (Throwable t) {
            status("无法打开文件选择器：" + t.getMessage());
            return null;
        }
    }

    private void showExportResult(CommandExport.Result result) {
        this.exportTitle = result.ok() ? "导出成功" : "导出失败";
        this.exportLines.clear();
        if (!result.ok()) {
            this.exportLines.add(result.message());
        }
        this.exportLines.addAll(result.lines());
        this.exportOpen = true;
        status(result.message());
    }

    private void drawAiDialog(GuiGraphicsExtractor g) {
        int w = Math.min(380, this.width - 16);
        int h = Math.min(170, this.height - 16);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        Ui.frame(g, x, y, w, h, 0xFA141A26, Ui.ACCENT2);
        Ui.text(g, this.font, "AI 编排烟花秀", x + 8, y + 6, Ui.ACCENT2);
        Ui.text(g, this.font, "设置后一键生成整场时间线", x + 100, y + 6, Ui.TEXT_DIM);
        int ry = y + 22;
        int rowW = w - 16;
        String themeName = ShowGenerator.Theme.values()[Math.max(0, Math.min(ShowGenerator.Theme.values().length - 1, this.aiTheme))].zh;
        String festivalName = this.aiFestival <= 0 ? "无"
                : FireworkRegistry.festivals().get(Math.min(this.aiFestival - 1, FireworkRegistry.festivals().size() - 1)).zh();
        String densityName = switch (this.aiDensity) { case 0 -> "稀疏"; case 2 -> "密集"; default -> "标准"; };
        String scaleName = switch (this.aiScale) { case 0 -> "小"; case 2 -> "大"; default -> "标准"; };
        ry = aiRow(g, x + 8, ry, rowW, "总时长", this.aiDuration + "s", "duration");
        ry = aiRow(g, x + 8, ry, rowW, "主题", themeName, "theme");
        ry = aiRow(g, x + 8, ry, rowW, "节日", festivalName, "festival");
        ry = aiRow(g, x + 8, ry, rowW, "密度", densityName, "density");
        ry = aiRow(g, x + 8, ry, rowW, "规模", scaleName, "scale");
        ry = aiRow(g, x + 8, ry, rowW, "图案占比", this.aiPattern + "%", "pattern");
        int tw = rowW;
        Ui.toggle(g, this.font, x + 8, ry, tw, 11, "结尾齐射", this.aiFinale, hover(x + 8, ry, tw, 11));
        hot("ai:finale", x + 8, ry, tw, 11);
        ry += 15;
        int by = y + 140;
        Ui.button(g, this.font, x + 8, by, 70, 15, "生成整场", hover(x + 8, by, 70, 15), true);
        Ui.button(g, this.font, x + w - 78, by, 70, 15, "取消", hover(x + w - 78, by, 70, 15), true);
        hot("ai:generate", x + 8, by, 70, 15);
        hot("ai:cancel", x + w - 78, by, 70, 15);
    }

    private int aiRow(GuiGraphicsExtractor g, int x, int y, int w, String label, String value, String field) {
        Ui.text(g, this.font, label, x, y + 1, Ui.TEXT_DIM);
        int bx = x + 62;
        int bw = w - 62;
        int btn = 12;
        int vw = bw - btn * 2 - 6;
        Ui.button(g, this.font, bx, y, btn, 11, "-", hover(bx, y, btn, 11), true);
        Ui.button(g, this.font, bx + btn + vw + 4, y, btn, 11, "+", hover(bx + btn + vw + 4, y, btn, 11), true);
        drawValueBox(g, bx + btn + 1, y, vw, 11, "ai:" + field, value, 0);
        hot("ai:" + field + ":-1", bx, y, btn, 11);
        hot("ai:" + field + ":1", bx + btn + vw + 4, y, btn, 11);
        return y + 14;
    }

    private void drawExportChoice(GuiGraphicsExtractor g) {
        int w = Math.min(340, this.width - 20);
        int h = 120;
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        Ui.frame(g, x, y, w, h, 0xFA141A26, Ui.ACCENT2);
        Ui.text(g, this.font, "选择导出格式", x + 8, y + 6, Ui.ACCENT2);
        Ui.text(g, this.font, "两种结构都带按钮 + 命令方块，点击后自动复制召唤指令", x + 8, y + 18, Ui.TEXT_DIM);
        Ui.text(g, this.font, "导出目录", x + 8, y + 32, Ui.TEXT_DIM);
        drawValueBox(g, x + 44, y + 30, w - 96, 12, "EXPORT_DIR",
                this.exportPathInput.isBlank() ? "默认 config/particlepanel/exports" : this.exportPathInput, 0);
        hot("e:EXPORT_DIR", x + 44, y + 30, w - 96, 12);
        Ui.button(g, this.font, x + w - 48, y + 30, 40, 12, "浏览…", hover(x + w - 48, y + 30, 40, 12), true);
        hot("exp:pickdir", x + w - 48, y + 30, 40, 12);
        int by = y + 47;
        Ui.button(g, this.font, x + 8, by, w - 16, 15, "原版结构 .nbt（结构方块 / place template）",
                hover(x + 8, by, w - 16, 15), true);
        hot("exp:fmt:vanilla", x + 8, by, w - 16, 15);
        Ui.button(g, this.font, x + 8, by + 19, w - 16, 15, "Litematica 投影 .litematic（schematics 目录）",
                hover(x + 8, by + 19, w - 16, 15), true);
        hot("exp:fmt:litematic", x + 8, by + 19, w - 16, 15);
        Ui.button(g, this.font, x + w / 2 - 30, y + h - 18, 60, 13, "取消", hover(x + w / 2 - 30, y + h - 18, 60, 13), true);
        hot("exp:cancel", x + w / 2 - 30, y + h - 18, 60, 13);
    }

    private void drawExportDialog(GuiGraphicsExtractor g) {
        int w = Math.min(430, this.width - 16);
        int lineHeight = 10;
        int h = Math.min(220, 38 + this.exportLines.size() * lineHeight);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        Ui.frame(g, x, y, w, h, 0xFA141A26, Ui.ACCENT2);
        Ui.text(g, this.font, this.exportTitle, x + 8, y + 6, Ui.ACCENT2);
        int ry = y + 20;
        for (String line : this.exportLines) {
            if (ry + lineHeight > y + h - 24) {
                break;
            }
            Ui.text(g, this.font, Ui.fit(this.font, line, w - 16), x + 8, ry, Ui.TEXT);
            ry += lineHeight;
        }
        int by = y + h - 20;
        Ui.button(g, this.font, x + w - 70, by, 62, 14, "关闭", hover(x + w - 70, by, 62, 14), true);
        hot("exp:close", x + w - 70, by, 62, 14);
    }

    private void drawColorPicker(GuiGraphicsExtractor g) {
        int w = Math.min(320, this.width - 20);
        int h = Math.min(190, this.height - 20);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        Ui.frame(g, x, y, w, h, 0xF0181E2B, Ui.ACCENT2);
        Ui.text(g, this.font, "取色器", x + 6, y + 5, Ui.ACCENT2);
        int preview = 34;
        g.fill(x + 6, y + 18, x + 6 + preview, y + 18 + preview, 0xFF000000 | this.pickerRgb);
        g.fill(x + 6, y + 18, x + 6 + preview, y + 19, 0x55FFFFFF);
        Ui.text(g, this.font, "#" + String.format(Locale.ROOT, "%06X", this.pickerRgb), x + 44, y + 20, Ui.TEXT);
        Ui.text(g, this.font, "点击色条或色块调整", x + 44, y + 31, Ui.TEXT_DIM);

        int barX = x + 44;
        int barY = y + 44;
        int barW = w - 56;
        this.pickerBarX = barX;
        this.pickerBarY = barY;
        this.pickerBarW = barW;
        for (int ch = 0; ch < 3; ch++) {
            channelBar(g, barX, barY + ch * this.pickerBarGap, barW, ch);
        }
        boolean editingHex = "picker.hex".equals(this.editKey);
        String hex = editingHex ? this.editBuffer : String.format(Locale.ROOT, "%06X", this.pickerRgb);
        int hexY = y + 44 + 3 * this.pickerBarGap + 4;
        Ui.text(g, this.font, "HEX", barX - 22, hexY + 2, Ui.TEXT_DIM);
        drawValueBox(g, barX, hexY, 66, 11, "picker.hex", hex, 0);
        hot("e:picker.hex", barX, hexY, 66, 11);

        int palY = hexY + 15;
        int sw = 14;
        for (int i = 0; i < PALETTE.length; i++) {
            int sx = barX + (i % 8) * (sw + 2);
            int sy = palY + (i / 8) * (sw + 2);
            g.fill(sx, sy, sx + sw, sy + sw, 0xFF000000 | PALETTE[i]);
            boolean sel = (PALETTE[i] & 0xFFFFFF) == (this.pickerRgb & 0xFFFFFF);
            if (sel) {
                g.fill(sx - 1, sy - 1, sx + sw + 1, sy, 0xFFFFFFFF);
                g.fill(sx - 1, sy + sw, sx + sw + 1, sy + sw + 1, 0xFFFFFFFF);
                g.fill(sx - 1, sy - 1, sx, sy + sw + 1, 0xFFFFFFFF);
                g.fill(sx + sw, sy - 1, sx + sw + 1, sy + sw + 1, 0xFFFFFFFF);
            }
            hot("cp:pal:" + i, sx, sy, sw, sw);
        }
        int by = y + h - 22;
        Ui.button(g, this.font, x + w - 130, by, 58, 15, "取消", hover(x + w - 130, by, 58, 15), true);
        Ui.button(g, this.font, x + w - 68, by, 58, 15, "确定", hover(x + w - 68, by, 58, 15), true);
        hot("cp:cancel", x + w - 130, by, 58, 15);
        hot("cp:ok", x + w - 68, by, 58, 15);
    }

    private void channelBar(GuiGraphicsExtractor g, int x, int y, int w, int channel) {
        int value = (this.pickerRgb >> (16 - channel * 8)) & 0xFF;
        int base = 0xFF000000;
        int full = channel == 0 ? 0xFFFF0000 : (channel == 1 ? 0xFF00FF00 : 0xFF0000FF);
        int seg = 24;
        for (int i = 0; i < seg; i++) {
            int c = Ui.lerpColor(base, full, i / (double) (seg - 1));
            int sx = x + (int) ((long) w * i / seg);
            int ex = x + (int) ((long) w * (i + 1) / seg);
            g.fill(sx, y, ex, y + this.pickerBarH, c);
        }
        int marker = x + (int) ((long) w * value / 255);
        g.fill(marker - 1, y - 1, marker + 1, y + this.pickerBarH + 1, 0xFFFFFFFF);
        Ui.text(g, this.font, channel == 0 ? "R" : (channel == 1 ? "G" : "B"), x - 10, y + 2, Ui.TEXT_DIM);
    }

    private boolean inEditorView(int rowY) {
        return rowY + 12 > this.editorY && rowY < this.editorY + this.editorH;
    }

    private boolean inEditor() {
        return this.mouseX >= this.editorPanelX && this.mouseX < this.editorPanelX + this.editorPanelW
                && this.mouseY >= this.editorY && this.mouseY < this.editorY + this.editorH;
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
                if (!hot.id.startsWith("fwgal:")) {
                    continue;
                }
                if (mx >= hot.x && mx < hot.x + hot.w && my >= hot.y && my < hot.y + hot.h) {
                    action(hot.id);
                    return true;
                }
            }
            return true;
        }
        if (this.pickerOpen) {
            if (event.button() != 0) {
                return true;
            }
            if (this.editKey != null) {
                commitEdit();
            }
            for (int ch = 0; ch < 3; ch++) {
                int by = this.pickerBarY + ch * this.pickerBarGap;
                if (mx >= this.pickerBarX && mx < this.pickerBarX + this.pickerBarW
                        && my >= by && my < by + this.pickerBarH) {
                    int value = (int) Math.max(0, Math.min(255, (mx - this.pickerBarX) * 255.0 / this.pickerBarW));
                    int shift = 16 - ch * 8;
                    this.pickerRgb = (this.pickerRgb & ~(0xFF << shift)) | (value << shift);
                    applyPickerColor();
                    return true;
                }
            }
            for (int i = this.hots.size() - 1; i >= 0; i--) {
                Hot hot = this.hots.get(i);
                if (!hot.id.startsWith("cp:") && !hot.id.startsWith("e:picker")) {
                    continue;
                }
                if (mx >= hot.x && mx < hot.x + hot.w && my >= hot.y && my < hot.y + hot.h) {
                    action(hot.id);
                    return true;
                }
            }
            return true;
        }
        if (this.shortcutsOpen) {
            if (event.button() != 0) {
                return true;
            }
            for (int i = this.hots.size() - 1; i >= 0; i--) {
                Hot hot = this.hots.get(i);
                if (!hot.id.startsWith("sc:")) {
                    continue;
                }
                if (mx >= hot.x && mx < hot.x + hot.w && my >= hot.y && my < hot.y + hot.h) {
                    action(hot.id);
                    return true;
                }
            }
            return true;
        }
        if (this.aiOpen) {
            if (event.button() != 0) {
                return true;
            }
            for (int i = this.hots.size() - 1; i >= 0; i--) {
                Hot hot = this.hots.get(i);
                if (!hot.id.startsWith("ai:")) {
                    continue;
                }
                if (mx >= hot.x && mx < hot.x + hot.w && my >= hot.y && my < hot.y + hot.h) {
                    action(hot.id);
                    return true;
                }
            }
            return true;
        }
        if (this.exportOpen || this.exportChoiceOpen) {
            if (event.button() != 0) {
                return true;
            }
            if (this.editKey != null) {
                commitEdit();
            }
            for (int i = this.hots.size() - 1; i >= 0; i--) {
                Hot hot = this.hots.get(i);
                if (!hot.id.startsWith("exp:") && !"e:EXPORT_DIR".equals(hot.id)) {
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
        if (!this.loadOpen && this.viewport.mouseClicked(client, event, this.width, this.height)) {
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
        if (!this.loadOpen && inRect(this.libraryScrollRect, mx, my)) {
            this.scrollDrag = 1;
            updateScroll(1, mx, my);
            return true;
        }
        if (!this.loadOpen && inRect(this.editorScrollRect, mx, my)) {
            this.scrollDrag = 2;
            updateScroll(2, mx, my);
            return true;
        }
        if (!this.loadOpen && inRect(this.timelineScrollRect, mx, my)) {
            this.scrollDrag = 3;
            updateScroll(3, mx, my);
            return true;
        }
        if (!this.loadOpen && this.timelineW > 0 && mx >= this.timelineTrackX && mx < this.timelineTrackX + this.timelineTrackW
                && my >= this.timelineTrackY + 8 && my < this.timelineTrackY + this.timelineH - 4) {
            int index = clipAt(mx, my);
            if (index >= 0) {
                this.selectedShot = index;
                Shot shot = this.show.shots.get(index);
                int cx = this.timelineTrackX + (int) ((shot.time - this.timelineOffset) * this.timelineScale);
                int cw = Math.max(6, (int) (shot.effectiveDuration() * this.timelineScale));
                pushUndo();
                this.dragShot = shot;
                this.dragMode = (mx >= cx + cw - 6) ? 1 : 0;
                return true;
            }
        }
        boolean dialog = this.loadOpen;
        if (dialog && this.editKey != null) {
            commitEdit();
        }
        for (int i = this.hots.size() - 1; i >= 0; i--) {
            Hot hot = this.hots.get(i);
            boolean dialogHot = hot.id.startsWith("dlg:") || (dialog && hot.id.startsWith("e:IMPORT"));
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

    private void computeTimelineLanes() {
        int n = this.show.shots.size();
        this.timelineLanes = new int[n];
        int[] laneEnd = new int[64];
        for (int i = 0; i < n; i++) {
            Shot shot = this.show.shots.get(i);
            int end = shot.time + Math.max(10, shot.effectiveDuration());
            int lane = 0;
            while (lane < laneEnd.length && laneEnd[lane] > shot.time) {
                lane++;
            }
            if (lane >= laneEnd.length) {
                lane = laneEnd.length - 1;
            }
            this.timelineLanes[i] = lane;
            laneEnd[lane] = end;
        }
    }

    private int clipAt(double mx, double my) {
        int laneCount = 1;
        for (int lane : this.timelineLanes) {
            laneCount = Math.max(laneCount, lane + 1);
        }
        int trackY = this.timelineTrackY;
        int trackH = this.timelineH - 24;
        int lanesTop = trackY + 9;
        int lanesH = Math.max(8, trackH - 9);
        int laneH = Math.max(4, lanesH / Math.max(1, laneCount));
        for (int i = this.show.shots.size() - 1; i >= 0; i--) {
            Shot shot = this.show.shots.get(i);
            int cx = this.timelineTrackX + (int) ((shot.time - this.timelineOffset) * this.timelineScale);
            int cw = Math.max(6, (int) (shot.effectiveDuration() * this.timelineScale));
            int lane = i < this.timelineLanes.length ? this.timelineLanes[i] : 0;
            int clipY = lanesTop + lane * laneH;
            int clipH = Math.max(4, laneH - 2);
            if (mx >= cx - 1 && mx < cx + cw + 1 && my >= clipY - 1 && my < clipY + clipH + 1) {
                return i;
            }
        }
        return -1;
    }

    private boolean hitsHeaderAction(double mx, double my) {
        if (my < this.topBarH) {
            return false;
        }
        for (int i = this.hots.size() - 1; i >= 0; i--) {
            Hot h = this.hots.get(i);
            if (h.y >= this.topBarH && h.h <= 12
                    && (h.id.equals("fwgal:open") || h.id.startsWith("shot:") || h.id.startsWith("tl:")
                    || h.id.equals("act:previewshow") || h.id.equals("act:stash") || h.id.equals("act:stashload"))) {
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
        if (this.scrollDrag > 0) {
            updateScroll(this.scrollDrag, event.x(), event.y());
            return true;
        }
        if (this.dragShot != null && event.button() == 0) {
            double scale = this.timelineScale <= 0 ? 1 : this.timelineScale;
            if (this.dragMode == 0) {
                this.dragShot.time = (int) clamp(Math.round(this.dragShot.time + dx / scale), 0, 36000);
            } else {
                int base = this.dragShot.duration > 0 ? this.dragShot.duration : this.dragShot.effectiveDuration();
                this.dragShot.duration = (int) clamp(Math.round(base + dx / scale), 20, 800);
            }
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
        if (this.scrollDrag > 0) {
            this.scrollDrag = 0;
            return true;
        }
        if (this.dragShot != null) {
            Shot shot = this.dragShot;
            this.dragShot = null;
            this.show.sort();
            this.selectedShot = this.show.shots.indexOf(shot);
            if (this.guideActive && this.guideStep == 1) {
                advanceGuide();
            }
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int delta = (int) Math.round(scrollY * 28);
        double mx = x;
        double my = y;
        if (this.loadOpen) {
            this.dialogScroll = clamp(this.dialogScroll - delta, 0, Math.max(0, this.dialogScroll + 2000));
            return true;
        }
        if (this.themeDialog.isOpen()) {
            this.themeDialog.mouseScrolled(mx, my, scrollY);
            return true;
        }
        if (this.presetGalleryOpen) {
            this.presetGalleryScroll = clamp(this.presetGalleryScroll - delta, 0, this.presetGalleryMaxScroll);
            return true;
        }
        if (this.layoutDialog.isOpen() || this.pickerOpen || this.aiOpen || this.exportOpen || this.exportChoiceOpen) {
            return true;
        }
        boolean inLibrary = mx >= this.libraryPanelX && mx <= this.libraryPanelX + this.libraryPanelW
                && my >= this.presetListY && my < this.presetListY + this.presetListH;
        boolean inEditor = mx >= this.editorPanelX && mx <= this.editorPanelX + this.editorPanelW
                && my >= this.editorY && my < this.editorY + this.editorH;
        if (inRect(this.libraryScrollRect, mx, my) || inLibrary) {
            this.presetScroll = clamp(this.presetScroll - delta, 0, this.presetMaxScroll);
            return true;
        }
        if (inRect(this.editorScrollRect, mx, my) || inEditor) {
            this.editorScroll = clamp(this.editorScroll - delta, 0, this.editorMaxScroll);
            return true;
        }
        if (this.timelineW > 0 && mx >= this.timelineX && mx < this.timelineX + this.timelineW
                && my >= this.timelineY && my < this.timelineY + this.timelineH) {
            int end = timelineEnd();
            int span = this.timelineSpan > 0 ? Math.min(this.timelineSpan, end) : end;
            this.timelineOffset = clamp(this.timelineOffset + (int) (delta * 4.0), 0, Math.max(0, end - span));
            return true;
        }
        if (this.viewport.mouseScrolled(mx, my, scrollY)) {
            return true;
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (this.shortcutsOpen && this.rebindingAction != null) {
            if (key != 256) {
                this.shortcuts.bind(this.rebindingAction, key,
                        (event.modifiers() & org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL) != 0);
                this.rebindingAction = null;
            }
            return true;
        }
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
            if (this.pickerOpen) {
                cancelPicker();
            }
            this.presetGalleryOpen = false;
            InteractivePresetPreview.resetDrag();
            this.shortcutsOpen = false;
            this.aiOpen = false;
            this.exportChoiceOpen = false;
            this.exportOpen = false;
            this.loadOpen = false;
            ParticlePanelClient.markClosedByKey();
            this.onClose();
            return true;
        }
        if (this.themeDialog.keyPressed(event)) {
            return true;
        }
        if (!this.shortcutsOpen && !this.pickerOpen && !this.loadOpen && !this.exportOpen
                && !this.exportChoiceOpen && !this.aiOpen && !this.presetGalleryOpen && !this.layoutDialog.isOpen()) {
            ShortcutConfig shortcuts = ShortcutConfig.get();
            if (shortcuts.matches("delete", key, event.modifiers())) {
                deleteSelectedShot();
                return true;
            }
            if (shortcuts.matches("copy", key, event.modifiers())) {
                copySelectedShot();
                return true;
            }
            if (shortcuts.matches("paste", key, event.modifiers())) {
                pasteShot();
                return true;
            }
            if (shortcuts.matches("duplicate", key, event.modifiers())) {
                copySelectedShot();
                pasteShot();
                return true;
            }
            if (shortcuts.matches("save", key, event.modifiers())) {
                this.show.clampValues();
                status(ShowStore.save(this.show) ? "已保存" : "保存失败");
                return true;
            }
            if (shortcuts.matches("undo", key, event.modifiers())) {
                undo();
                return true;
            }
            if (shortcuts.matches("redo", key, event.modifiers())) {
                redo();
                return true;
            }
            if (shortcuts.matches("play", key, event.modifiers())) {
                doAction(ShowRunner.isPlaying() ? "stop" : "play");
                return true;
            }
        }
        if (this.shortcutsOpen) {
            if (event.isEscape()) {
                this.shortcutsOpen = false;
                return true;
            }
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
            if (this.aiOpen) {
                this.aiOpen = false;
                return true;
            }
            if (this.exportChoiceOpen) {
                this.exportChoiceOpen = false;
                return true;
            }
            if (this.exportOpen) {
                this.exportOpen = false;
                return true;
            }
            if (this.pickerOpen) {
                cancelPicker();
                return true;
            }
            if (this.loadOpen) {
                this.loadOpen = false;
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
        return c >= 32 && c != 127;
    }

    // ------------------------------------------------------------------
    // actions
    // ------------------------------------------------------------------

    private Shot selectedShot() {
        if (this.selectedShot >= 0 && this.selectedShot < this.show.shots.size()) {
            return this.show.shots.get(this.selectedShot);
        }
        return null;
    }

    private void action(String id) {
        if (this.themeDialog.handleAction(id)) {
            return;
        }
        if (this.layoutDialog.action(id)) {
            return;
        }
        if (id.startsWith("fwgal:")) {
            String sub = id.substring(6);
            if ("open".equals(sub) || sub.startsWith("preview:")) {
                this.presetGalleryOpen = "open".equals(sub) ? !this.presetGalleryOpen : true;
                if (this.presetGalleryOpen) {
                    UiAnimator.reset("modal:fwgal");
                }
                if (sub.startsWith("preview:")) {
                    int idx = parseInt(sub.substring(8), 0);
                    int cols = Math.max(2, Math.min(3, (Math.min(476, this.width - 14) - 16) / 138));
                    this.presetGalleryScroll = Math.max(0, (idx / cols) * 103);
                } else {
                    this.presetGalleryScroll = 0;
                }
            } else if ("close".equals(sub)) {
                this.presetGalleryOpen = false;
                InteractivePresetPreview.resetDrag();
            } else if (sub.startsWith("cat:")) {
                int total = FireworkRegistry.categories().length + 1;
                this.categoryIndex = Math.max(0, Math.min(total - 1, parseInt(sub.substring(4), 0)));
                this.festivalIndex = 0;
                this.presetScroll = 0;
                this.presetGalleryScroll = 0;
            } else if ("fest:prev".equals(sub) || "fest:next".equals(sub)) {
                int total = FireworkRegistry.festivals().size() + 1;
                this.festivalIndex = "fest:next".equals(sub)
                        ? (this.festivalIndex + 1) % total
                        : (this.festivalIndex - 1 + total) % total;
                this.presetScroll = 0;
                this.presetGalleryScroll = 0;
            } else if (sub.startsWith("add:")) {
                int idx = parseInt(sub.substring(4), -1);
                if (idx >= 0 && idx < this.filtered.size()) {
                    pushUndo();
                    addShot(this.filtered.get(idx));
                    this.presetGalleryOpen = false;
                    InteractivePresetPreview.resetDrag();
                }
            } else if (sub.startsWith("spawn:")) {
                int idx = parseInt(sub.substring(6), -1);
                Minecraft client = Minecraft.getInstance();
                if (idx >= 0 && idx < this.filtered.size() && client.level != null && client.player != null) {
                    FireworkPreset preset = this.filtered.get(idx);
                    Shot previewShot = new Shot(preset.id, 0);
                    previewShot.scale = 3.0;
                    previewShot.offY = 10.0;
                    previewShot.launch = true;
                    previewShot.sound = true;
                    ShowRunner.preview(this.show, previewShot, client);
                    status("已试放烟花：" + preset.zh);
                } else {
                    status("请先进入世界");
                }
            }
            return;
        }
        if (id.startsWith("ws:")) {
            if (id.equals("ws:particle")) {
                WorkspaceState.switchTo(Minecraft.getInstance(), WorkspaceState.Kind.PARTICLE);
            }
            return;
        }
        if (shouldSnapshot(id)) {
            pushUndo();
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
                case "solo" -> this.soloPointMode = !this.soloPointMode;
                case "pt" -> this.selectedPoint = this.selectedPoint == PointTarget.BURST ? PointTarget.LAUNCH : PointTarget.BURST;
                case "traj" -> this.showAllTrajectories = !this.showAllTrajectories;
                case "focus" -> EditorCamera.focusOn(new ShotViewportAdapter().focusTarget());
                case "tab" -> this.viewport.togglePanelsHidden();
                case "cl" -> WorkspaceState.dockLayout().toggleCollapsed(UiLayoutConfig.DockId.LIBRARY);
                case "cb" -> WorkspaceState.dockLayout().toggleCollapsed(UiLayoutConfig.DockId.TIMELINE);
                case "cr" -> WorkspaceState.dockLayout().toggleCollapsed(UiLayoutConfig.DockId.INSPECTOR);
                default -> {
                }
            }
            return;
        }
        if (id.equals("sc:close")) {
            this.shortcutsOpen = false;
            return;
        }
        if (id.startsWith("sc:")) {
            this.rebindingAction = id.substring(3);
            return;
        }
        if (id.equals("guide:next")) {
            advanceGuide();
            return;
        }
        if (id.equals("guide:exit")) {
            this.guideActive = false;
            return;
        }
        if (this.guideActive) {
            String target = guidePrefix();
            if (!target.isEmpty() && id.startsWith(target)) {
                advanceGuide();
            }
        }
        if (id.equals("exp:close")) {
            this.exportOpen = false;
            return;
        }
        if (id.startsWith("exp:")) {
            doAction(id);
            return;
        }
        if (id.startsWith("dlg:")) {
            if (id.equals("dlg:close")) {
                this.loadOpen = false;
            } else if (id.equals("dlg:pickfile")) {
                String chosen = choosePath(false);
                if (chosen != null) {
                    this.importPathInput = chosen;
                    status("方案文件：" + chosen);
                }
            } else if (id.equals("dlg:import")) {
                try {
                    java.nio.file.Path path = java.nio.file.Path.of(this.importPathInput.trim());
                    if (!path.isAbsolute()) {
                        path = Minecraft.getInstance().gameDirectory.toPath().resolve(path);
                    }
                    Show imported = ShowStore.loadFromPath(path);
                    if (imported != null) {
                        this.show = imported;
                        WorkspaceState.setFireworkShow(imported);
                        this.selectedShot = 0;
                        this.editorScroll = 0;
                        this.loadOpen = false;
                        status("已导入：" + imported.name);
                    } else {
                        status("导入失败，请检查路径");
                    }
                } catch (RuntimeException e) {
                    status("导入失败：" + e.getMessage());
                }
            } else if (id.startsWith("dlg:load:")) {
                int index = parseInt(id.substring("dlg:load:".length()), -1);
                if (index >= 0 && index < this.showFiles.size()) {
                    Show loaded = ShowStore.load(this.showFiles.get(index));
                    if (loaded != null) {
                        this.show = loaded;
                        WorkspaceState.setFireworkShow(loaded);
                        this.selectedShot = 0;
                        this.editorScroll = 0;
                        this.loadOpen = false;
                        status("已读取：" + loaded.name);
                    } else {
                        status("读取失败");
                    }
                }
            }
            return;
        }
        if (id.startsWith("cp:")) {
            handleColorAction(id);
            return;
        }
        if (id.startsWith("tl:")) {
            int base = this.timelineSpan > 0 ? this.timelineSpan : timelineEnd();
            if (id.endsWith("in")) {
                this.timelineSpan = (int) clamp(base / 1.5, 120, 20000);
            } else {
                this.timelineSpan = (int) clamp(base * 1.5, 120, 20000);
            }
            return;
        }
        if (id.startsWith("fest:")) {
            int total = FireworkRegistry.festivals().size() + 1;
            this.festivalIndex = id.endsWith("next")
                    ? (this.festivalIndex + 1) % total
                    : (this.festivalIndex - 1 + total) % total;
            this.presetScroll = 0;
            return;
        }
        if (id.startsWith("ai:")) {
            if ("ai:generate".equals(id)) {
                generateAiShow();
                return;
            }
            if ("ai:cancel".equals(id)) {
                this.aiOpen = false;
                return;
            }
            String[] parts = id.split(":");
            if (parts.length == 3) {
                int direction = parseInt(parts[2], 1);
                switch (parts[1]) {
                    case "duration" -> this.aiDuration = (int) clamp(this.aiDuration + direction * 10, 10, 600);
                    case "theme" -> this.aiTheme = (this.aiTheme + direction + ShowGenerator.Theme.values().length)
                            % ShowGenerator.Theme.values().length;
                    case "festival" -> this.aiFestival = (this.aiFestival + direction + FireworkRegistry.festivals().size() + 1)
                            % (FireworkRegistry.festivals().size() + 1);
                    case "density" -> this.aiDensity = (this.aiDensity + direction + 3) % 3;
                    case "scale" -> this.aiScale = (this.aiScale + direction + 3) % 3;
                    case "pattern" -> this.aiPattern = (int) clamp(this.aiPattern + direction * 10, 0, 100);
                    default -> {
                    }
                }
            } else if ("ai:finale".equals(id)) {
                this.aiFinale = !this.aiFinale;
            }
            return;
        }
        if (id.startsWith("cat:")) {
            int total = FireworkRegistry.categories().length + 1;
            this.categoryIndex = id.endsWith("next")
                    ? (this.categoryIndex + 1) % total
                    : (this.categoryIndex - 1 + total) % total;
            this.presetScroll = 0;
            this.festivalIndex = 0;
            return;
        }
        if (id.startsWith("fw:")) {
            int index = parseInt(id.substring(3), -1);
            if (index >= 0 && index < this.filtered.size()) {
                addShot(this.filtered.get(index));
            }
            return;
        }
        if (id.startsWith("shot:")) {
            if (id.equals("shot:del")) {
                if (selectedShot() != null) {
                    this.show.shots.remove(this.selectedShot);
                    this.selectedShot = Math.max(0, this.selectedShot - 1);
                    status("已删除镜头");
                }
                return;
            }
            if (id.equals("shot:dup")) {
                Shot shot = selectedShot();
                if (shot != null) {
                    Shot copy = shot.copy();
                    copy.time = shot.time + 10;
                    this.show.shots.add(copy);
                    this.show.sort();
                    this.selectedShot = this.show.shots.indexOf(copy);
                    status("已复制镜头");
                }
                return;
            }
            int index = parseInt(id.substring(5), -1);
            if (index >= 0 && index < this.show.shots.size()) {
                this.selectedShot = index;
            }
            return;
        }
        if (id.startsWith("origin:")) {
            this.show.originMode = OriginMode.valueOf(id.substring(7));
            return;
        }
        if (id.startsWith("tgl:")) {
            switch (id.substring(4)) {
                case "launch" -> {
                    Shot shot = selectedShot();
                    if (shot != null) {
                        shot.launch = !shot.launch;
                    }
                }
                case "sound" -> {
                    Shot shot = selectedShot();
                    if (shot != null) {
                        shot.sound = !shot.sound;
                    }
                }
                case "enabled" -> {
                    Shot shot = selectedShot();
                    if (shot != null) {
                        shot.enabled = !shot.enabled;
                    }
                }
                case "loop" -> this.show.loop = !this.show.loop;
                case "color" -> toggleCustomColor();
                default -> {
                }
            }
            return;
        }
        if (id.startsWith("f:")) {
            String[] parts = id.split(":");
            if (parts.length == 3) {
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

    private void handleColorAction(String id) {
        if (id.equals("cp:ok")) {
            if (this.pickerFrame != null) {
                this.pickerFrame.rgb = this.pickerRgb & 0xFFFFFF;
            }
            this.pickerOpen = false;
            this.pickerFrame = null;
            return;
        }
        if (id.equals("cp:cancel")) {
            cancelPicker();
            return;
        }
        if (id.startsWith("cp:pal:")) {
            int index = parseInt(id.substring(7), -1);
            if (index >= 0 && index < PALETTE.length) {
                this.pickerRgb = PALETTE[index];
                applyPickerColor();
            }
            return;
        }
        if (id.startsWith("cp:open:")) {
            int index = parseInt(id.substring(8), -1);
            Shot shot = selectedShot();
            if (shot != null && index >= 0 && index < shot.colorFrames.size()) {
                this.pickerFrame = shot.colorFrames.get(index);
                this.pickerOriginal = this.pickerFrame.rgb & 0xFFFFFF;
                this.pickerRgb = this.pickerOriginal;
                this.pickerOpen = true;
            }
            return;
        }
        if (id.startsWith("cp:del:")) {
            int index = parseInt(id.substring(7), -1);
            Shot shot = selectedShot();
            if (shot != null && index >= 0 && index < shot.colorFrames.size()) {
                shot.colorFrames.remove(index);
            }
            return;
        }
        if (id.equals("cp:add")) {
            Shot shot = selectedShot();
            if (shot != null && shot.colorFrames.size() < 5) {
                shot.colorFrames.add(new ColorFrame(0.5f, 0xFFFFFF));
                shot.clampValues();
            }
            return;
        }
        if (id.startsWith("cp:at:")) {
            String[] parts = id.split(":");
            if (parts.length == 4) {
                int direction = parseInt(parts[2], 1);
                int index = parseInt(parts[3], -1);
                Shot shot = selectedShot();
                if (shot != null && index >= 0 && index < shot.colorFrames.size()) {
                    ColorFrame frame = shot.colorFrames.get(index);
                    frame.at = (float) clamp(frame.at + direction * 0.05, 0, 1);
                    shot.clampValues();
                }
            }
        }
    }

    private void applyPickerColor() {
        if (this.pickerFrame != null) {
            this.pickerFrame.rgb = this.pickerRgb & 0xFFFFFF;
        }
    }

    private void cancelPicker() {
        if (this.pickerFrame != null) {
            this.pickerFrame.rgb = this.pickerOriginal & 0xFFFFFF;
        }
        this.pickerOpen = false;
        this.pickerFrame = null;
    }

    private void toggleCustomColor() {
        Shot shot = selectedShot();
        if (shot == null) {
            return;
        }
        if (!shot.colorFrames.isEmpty()) {
            shot.colorFrames.clear();
        } else {
            shot.colorFrames.add(new ColorFrame(0f, shot.preset().color1));
            shot.colorFrames.add(new ColorFrame(0.85f, shot.preset().color2));
        }
    }

    private void addShot(FireworkPreset preset) {
        int time = this.show.maxTime() + 12;
        Shot shot = new Shot(preset.id, time);
        shot.offX = (RANDOM.nextDouble() * 2.0 - 1.0) * 8.0;
        shot.offY = 5.0 + RANDOM.nextDouble() * 11.0;
        shot.offZ = (RANDOM.nextDouble() * 2.0 - 1.0) * 3.0;
        shot.duration = 80 + RANDOM.nextInt(120);
        shot.spreadX = 1.0;
        shot.spreadY = 0.6;
        shot.scale = 3.0;
        shot.launch = this.show.launchTrails;
        shot.sound = this.show.sounds;
        if (preset.family == FireworkFamily.TEXT) {
            shot.text = preset.defaultText;
        }
        this.show.shots.add(shot);
        this.show.sort();
        this.selectedShot = this.show.shots.indexOf(shot);
        status("已加入：" + preset.zh + " @ " + Ui.fmt(time / 20.0, 1) + "s");
    }

    private void doAction(String action) {
        Minecraft client = Minecraft.getInstance();
        switch (action) {
            case "previewshow" -> {
                if (client.level == null || client.player == null) {
                    status("请先进入世界");
                    return;
                }
                ShowRunner.play(this.show, client);
                status("预览整场");
            }
            case "export" -> this.exportChoiceOpen = true;
            case "exp:fmt:vanilla" -> {
                this.exportChoiceOpen = false;
                showExportResult(CommandExport.export(this.show, client, CommandExport.Format.VANILLA, this.exportPathInput));
            }
            case "exp:fmt:litematic" -> {
                this.exportChoiceOpen = false;
                showExportResult(CommandExport.export(this.show, client, CommandExport.Format.LITEMATIC, this.exportPathInput));
            }
            case "exp:cancel" -> this.exportChoiceOpen = false;
            case "exp:pickdir" -> {
                String chosen = choosePath(true);
                if (chosen != null) {
                    this.exportPathInput = chosen;
                    status("导出目录：" + chosen);
                }
            }
            case "dlg:pickfile" -> {
                String chosen = choosePath(false);
                if (chosen != null) {
                    this.importPathInput = chosen;
                    status("方案文件：" + chosen);
                }
            }
            case "ai" -> this.aiOpen = true;
            case "shortcuts" -> this.shortcutsOpen = true;
            case "ai:generate" -> generateAiShow();
            case "ai:cancel" -> this.aiOpen = false;
            case "stash" -> {
                this.show.clampValues();
                boolean ok = ShowStore.stash(this.show);
                status(ok ? "已暂存（预览结束也会自动暂存）" : "暂存失败");
            }
            case "stashload" -> {
                Show stashed = ShowStore.loadStash();
                if (stashed != null) {
                    this.show = stashed;
                    WorkspaceState.setFireworkShow(stashed);
                    this.selectedShot = 0;
                    this.editorScroll = 0;
                    status("已恢复暂存");
                } else {
                    status("没有可恢复的暂存");
                }
            }
            case "play" -> {
                if (client.level == null || client.player == null) {
                    status("请先进入世界");
                    return;
                }
                ShowRunner.play(this.show, client);
                status("开始播放烟花秀");
            }
            case "stop" -> {
                ShowRunner.stop();
                status("已停止播放");
            }
            case "clear" -> {
                ShowRunner.stop();
                Runner.clearAll();
                status("已清空所有粒子");
            }
            case "auto" -> {
                this.show.autoArrange(30, 900, RANDOM);
                this.selectedShot = 0;
                status("已自动编排 30 发 / 45 秒");
            }
            case "save" -> {
                this.show.clampValues();
                boolean ok = ShowStore.save(this.show);
                status(ok ? "已保存：" + ShowStore.sanitize(this.show.name) : "保存失败");
            }
            case "load" -> {
                this.showFiles.clear();
                this.showFiles.addAll(ShowStore.list());
                this.dialogScroll = 0;
                this.loadOpen = true;
            }
            case "preview" -> {
                Shot shot = selectedShot();
                if (shot != null && client.level != null) {
                    boolean ok = ShowRunner.preview(this.show, shot, client);
                    status(ok ? "已释放预览" : "预览失败");
                } else {
                    status("请先进入世界并选中镜头");
                }
            }
            case "pick" -> {
                if (client.player != null) {
                    Vec3 eye = client.player.getEyePosition();
                    Vec3 look = client.player.getLookAngle();
                    this.show.originMode = OriginMode.MANUAL;
                    this.show.manualX = eye.x + look.x * 45.0;
                    this.show.manualY = eye.y + look.y * 45.0 + 18.0;
                    this.show.manualZ = eye.z + look.z * 45.0;
                    status("已按当前视角取点");
                } else {
                    status("请先进入世界");
                }
            }
            case "textcycle" -> {
                Shot shot = selectedShot();
                if (shot != null) {
                    String[] samples = {"LOVE", "2026", "你好", "新年快乐", "MC", "❤", "生日快乐"};
                    int index = 0;
                    for (int i = 0; i < samples.length; i++) {
                        if (samples[i].equals(shot.text)) {
                            index = i;
                            break;
                        }
                    }
                    shot.text = samples[(index + 1) % samples.length];
                }
            }
            case "tutorial" -> startGuide();
            case "resetlaunch" -> {
                Shot shot = selectedShot();
                if (shot != null) {
                    pushUndo();
                    shot.customLaunch = false;
                    status("已重置发射点到地面");
                }
            }
            case "back" -> WorkspaceState.switchTo(client, WorkspaceState.Kind.PARTICLE);
            case "close" -> this.onClose();
            default -> {
            }
        }
    }

    private void adjustField(String field, double direction) {
        Shot shot = selectedShot();
        switch (field) {
            case "NAME" -> {
                return;
            }
            case "M_X" -> this.show.manualX += direction;
            case "M_Y" -> this.show.manualY += direction;
            case "M_Z" -> this.show.manualZ += direction;
            default -> {
                if (shot == null) {
                    return;
                }
                switch (field) {
                    case "TIME" -> {
                        shot.time = (int) clamp(shot.time + direction * 2, 0, 36000);
                        this.show.sort();
                        this.selectedShot = this.show.shots.indexOf(shot);
                    }
                    case "DURATION" -> {
                        int base = shot.duration > 0 ? shot.duration : shot.effectiveDuration();
                        shot.duration = (int) clamp(base + direction * 10, 20, 800);
                    }
                    case "X" -> shot.offX += direction * 0.5;
                    case "Y" -> shot.offY += direction * 0.5;
                    case "Z" -> shot.offZ += direction * 0.5;
                    case "LX" -> {
                        ensureCustomLaunch(shot);
                        shot.launchX = clamp(shot.launchX + direction * 0.5, -160, 160);
                    }
                    case "LY" -> {
                        ensureCustomLaunch(shot);
                        shot.launchY = clamp(shot.launchY + direction * 0.5, -64, 160);
                    }
                    case "LZ" -> {
                        ensureCustomLaunch(shot);
                        shot.launchZ = clamp(shot.launchZ + direction * 0.5, -160, 160);
                    }
                    case "JX" -> shot.spreadX = clamp(shot.spreadX + direction, 0, 64);
                    case "JY" -> shot.spreadY = clamp(shot.spreadY + direction, 0, 64);
                    case "JZ" -> shot.spreadZ = clamp(shot.spreadZ + direction, 0, 64);
                    case "SCALE" -> shot.scale = clamp(shot.scale + direction * 0.1, 0.3, 3.0);
                    case "GRAV" -> shot.effects.gravity = clamp(shot.effects.gravity + direction * 0.1, 0, 2.5);
                    case "TWINKLE" -> shot.effects.twinkle = clamp(shot.effects.twinkle + direction * 0.1, 0, 2.5);
                    case "TRAIL" -> shot.effects.trail = clamp(shot.effects.trail + direction * 0.1, 0, 2.0);
                    case "DEBRIS" -> shot.effects.debris = clamp(shot.effects.debris + direction * 0.1, 0, 2.5);
                    case "SMOKE" -> shot.effects.smoke = clamp(shot.effects.smoke + direction * 0.1, 0, 2.0);
                    case "GLITTER" -> shot.effects.glitter = clamp(shot.effects.glitter + direction * 0.1, 0, 2.5);
                    default -> {
                    }
                }
            }
        }
    }

    private void startEdit(String field) {
        Shot shot = selectedShot();
        if (field.equals("NAME")) {
            this.editKey = field;
            this.editBuffer = this.show.name;
        } else if (field.equals("EXPORT_DIR")) {
            this.editKey = field;
            this.editBuffer = this.exportPathInput;
        } else if (field.equals("IMPORT_PATH")) {
            this.editKey = field;
            this.editBuffer = this.importPathInput;
        } else if (field.equals("picker.hex")) {
            this.editKey = field;
            this.editBuffer = String.format(Locale.ROOT, "%06X", this.pickerRgb);
        } else if (field.startsWith("M_")) {
            this.editKey = field;
            this.editBuffer = Ui.fmt(field.equals("M_X") ? this.show.manualX : (field.equals("M_Y") ? this.show.manualY : this.show.manualZ), 1);
        } else if (shot != null) {
            this.editKey = field;
            this.editBuffer = switch (field) {
                case "TIME" -> Ui.fmt(shot.time / 20.0, 1);
                case "DURATION" -> Ui.fmt(shot.effectiveDuration() / 20.0, 1);
                case "X" -> Ui.fmt(shot.offX, 1);
                case "Y" -> Ui.fmt(shot.offY, 1);
                case "Z" -> Ui.fmt(shot.offZ, 1);
                case "LX" -> Ui.fmt(resolvedLaunchOffset(shot)[0], 1);
                case "LY" -> Ui.fmt(resolvedLaunchOffset(shot)[1], 1);
                case "LZ" -> Ui.fmt(resolvedLaunchOffset(shot)[2], 1);
                case "JX" -> Ui.fmt(shot.spreadX, 1);
                case "JY" -> Ui.fmt(shot.spreadY, 1);
                case "JZ" -> Ui.fmt(shot.spreadZ, 1);
                case "SCALE" -> Ui.fmt(shot.scale, 2);
                case "GRAV" -> Ui.fmt(shot.effects.gravity, 2);
                case "TWINKLE" -> Ui.fmt(shot.effects.twinkle, 2);
                case "TRAIL" -> Ui.fmt(shot.effects.trail, 2);
                case "DEBRIS" -> Ui.fmt(shot.effects.debris, 2);
                case "SMOKE" -> Ui.fmt(shot.effects.smoke, 2);
                case "GLITTER" -> Ui.fmt(shot.effects.glitter, 2);
                case "TEXT" -> shot.text.isBlank() ? shot.preset().defaultText : shot.text;
                default -> "";
            };
        }
        this.editCursor = this.editBuffer.length();
        this.editSelectAll = true;
    }

    private void commitEdit() {
        if (this.editKey == null) {
            return;
        }
        String key = this.editKey;
        String text = this.editBuffer.trim();
        this.editKey = null;
        try {
            if (!text.equals(this.editBuffer)) {
                pushUndo();
            }
        } catch (RuntimeException ignored) {
            // Best effort.
        }
        this.editSelectAll = false;
        Shot shot = selectedShot();
        if (key.equals("NAME")) {
            if (!text.isBlank()) {
                this.show.name = text;
            }
            return;
        }
        if (key.equals("EXPORT_DIR")) {
            this.exportPathInput = text;
            return;
        }
        if (key.equals("IMPORT_PATH")) {
            this.importPathInput = text;
            return;
        }
        if (key.equals("TEXT")) {
            if (shot != null) {
                shot.text = text.length() > 24 ? text.substring(0, 24) : text;
            }
            return;
        }
        if (key.equals("picker.hex")) {
            String cleaned = text.startsWith("#") ? text.substring(1) : text;
            try {
                this.pickerRgb = Integer.parseInt(cleaned, 16) & 0xFFFFFF;
                applyPickerColor();
            } catch (NumberFormatException e) {
                status("无效颜色：" + text);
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
            case "M_X" -> this.show.manualX = value;
            case "M_Y" -> this.show.manualY = value;
            case "M_Z" -> this.show.manualZ = value;
            case "TIME" -> {
                if (shot != null) {
                    shot.time = (int) clamp(Math.round(value * 20.0), 0, 36000);
                    this.show.sort();
                    this.selectedShot = this.show.shots.indexOf(shot);
                }
            }
            case "DURATION" -> {
                if (shot != null) {
                    shot.duration = (int) clamp(Math.round(value * 20.0), 20, 800);
                }
            }
            case "X" -> {
                if (shot != null) {
                    shot.offX = value;
                }
            }
            case "Y" -> {
                if (shot != null) {
                    shot.offY = value;
                }
            }
            case "Z" -> {
                if (shot != null) {
                    shot.offZ = value;
                }
            }
            case "LX" -> {
                if (shot != null) {
                    ensureCustomLaunch(shot);
                    shot.launchX = clamp(value, -160, 160);
                }
            }
            case "LY" -> {
                if (shot != null) {
                    ensureCustomLaunch(shot);
                    shot.launchY = clamp(value, -64, 160);
                }
            }
            case "LZ" -> {
                if (shot != null) {
                    ensureCustomLaunch(shot);
                    shot.launchZ = clamp(value, -160, 160);
                }
            }
            case "JX" -> {
                if (shot != null) {
                    shot.spreadX = clamp(value, 0, 64);
                }
            }
            case "JY" -> {
                if (shot != null) {
                    shot.spreadY = clamp(value, 0, 64);
                }
            }
            case "JZ" -> {
                if (shot != null) {
                    shot.spreadZ = clamp(value, 0, 64);
                }
            }
            case "SCALE" -> {
                if (shot != null) {
                    shot.scale = clamp(value, 0.3, 3.0);
                }
            }
            case "GRAV" -> {
                if (shot != null) {
                    shot.effects.gravity = clamp(value, 0, 2.5);
                }
            }
            case "TWINKLE" -> {
                if (shot != null) {
                    shot.effects.twinkle = clamp(value, 0, 2.5);
                }
            }
            case "TRAIL" -> {
                if (shot != null) {
                    shot.effects.trail = clamp(value, 0, 2.0);
                }
            }
            case "DEBRIS" -> {
                if (shot != null) {
                    shot.effects.debris = clamp(value, 0, 2.5);
                }
            }
            case "SMOKE" -> {
                if (shot != null) {
                    shot.effects.smoke = clamp(value, 0, 2.0);
                }
            }
            case "GLITTER" -> {
                if (shot != null) {
                    shot.effects.glitter = clamp(value, 0, 2.5);
                }
            }
            default -> {
            }
        }
    }

    private void cancelEdit() {
        this.editKey = null;
        this.editSelectAll = false;
    }

    private void status(String message) {
        this.status = message;
        this.statusTicks = 100;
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

    private static int darken(int rgb, double factor) {
        int r = (int) (((rgb >> 16) & 0xFF) * factor);
        int g = (int) (((rgb >> 8) & 0xFF) * factor);
        int b = (int) ((rgb & 0xFF) * factor);
        return (r << 16) | (g << 8) | b;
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

    public String devSummary() {
        return "shots=" + this.show.shots.size() + " sel=" + this.selectedShot
                + " playing=" + ShowRunner.isPlaying()
                + " total=" + FireworkRegistry.count() + " filtered=" + this.filtered.size()
                + " timeline=" + Ui.fmt(timelineEnd() / 20.0, 1) + "s";
    }

    public Show devShow() {
        return this.show;
    }

    /** Development helper: jump to the festival category with the first festival selected. */
    public boolean devOpenFestival() {
        this.categoryIndex = FireworkRegistry.categories().length;
        this.festivalIndex = 1;
        this.presetScroll = 0;
        return true;
    }

    public int devEditorScroll() {
        return this.editorScroll;
    }

    /** Development helper: scroll the shot editor. */
    public void devScrollEditor(int delta) {
        this.editorScroll = clamp(this.editorScroll + delta, 0, this.editorMaxScroll);
    }

    /** Development helper: add a preset by id (bypasses the category scroll). */
    public boolean devAddPreset(String presetId) {
        FireworkPreset preset = FireworkRegistry.byId(presetId);
        if (preset == null) {
            return false;
        }
        addShot(preset);
        return true;
    }

    /** Development helper: exercises the real keyboard input path for a field. */
    public String devTypeKeys(String field, String text) {
        startEdit(field);
        for (char c : text.toCharArray()) {
            charTyped(new CharacterEvent(c));
        }
        keyPressed(new KeyEvent(KEY_ENTER, 0, 0));
        return field + " done";
    }

    /** Development helper: move a clip by ticks through the drag path. */
    public void devDragClip(int index, int ticks) {
        if (index < 0 || index >= this.show.shots.size()) {
            return;
        }
        Shot shot = this.show.shots.get(index);
        this.dragShot = shot;
        this.dragMode = 0;
        this.selectedShot = index;
        if (this.timelineScale <= 0) {
            this.timelineScale = 0.5;
        }
        this.dragShot.time = (int) clamp(this.dragShot.time + ticks, 0, 36000);
        this.dragShot = null;
    }

    public int[] devViewportRect() {
        return viewportRect();
    }

    public boolean devSelectPoint(boolean launch) {
        this.selectedPoint = launch ? PointTarget.LAUNCH : PointTarget.BURST;
        return true;
    }

    public boolean devViewportGizmoDrag(double dx, double dy, double dz, boolean altSolo, boolean ctrlSnap) {
        if (selectedShot() == null) {
            return false;
        }
        ShotViewportAdapter adapter = new ShotViewportAdapter();
        adapter.beginDrag(altSolo);
        adapter.applyDragDelta(dx, dy, dz, altSolo, ctrlSnap);
        adapter.endDrag();
        return true;
    }

    private double[] resolvedLaunchOffset(Shot shot) {
        if (shot.customLaunch) {
            return new double[]{shot.launchX, shot.launchY, shot.launchZ};
        }
        Minecraft client = Minecraft.getInstance();
        double[] base = ShowRunner.resolveOrigin(client, this.show);
        double[] lp = ShowRunner.shotLaunchPosition(client, base, shot);
        return new double[]{lp[0] - base[0], lp[1] - base[1], lp[2] - base[2]};
    }

    private void ensureCustomLaunch(Shot shot) {
        if (!shot.customLaunch) {
            double[] lpOff = resolvedLaunchOffset(shot);
            shot.launchX = lpOff[0];
            shot.launchY = lpOff[1];
            shot.launchZ = lpOff[2];
            shot.customLaunch = true;
        }
    }

    @Override
    public void renderWorldGizmos(Minecraft client, Camera camera) {
        if (client == null || client.level == null) {
            return;
        }
        double[] base = ShowRunner.resolveOrigin(client, this.show);
        GizmoRenderer.drawMarker(new Vec3(base[0], base[1], base[2]), 0.20, 0xFF7E9EC2, 0x387E9EC2, "原点", true);

        for (int i = 0; i < this.show.shots.size(); i++) {
            Shot shot = this.show.shots.get(i);
            if (!shot.enabled) {
                continue;
            }
            boolean sel = i == this.selectedShot;
            if (!sel && !this.showAllTrajectories) {
                continue;
            }
            double[] burst = ShowRunner.shotBurstPosition(base, shot);
            double[] launch = ShowRunner.shotLaunchPosition(client, base, shot);

            int lineArgb = sel ? 0xBBC8A86C : 0x48889CB4;
            GizmoRenderer.drawParabola(launch, burst, lineArgb, sel ? 1.5f : 1.0f, true);

            double bSize = sel ? 0.26 : 0.16;
            int bStroke = sel ? 0xFFD49764 : 0x668C9EB2;
            int bFill = sel ? 0x55D49764 : 0x228C9EB2;
            GizmoRenderer.drawMarker(new Vec3(burst[0], burst[1], burst[2]), bSize, bStroke, bFill,
                    sel ? ("#" + (i + 1) + " 爆") : null, true);

            double lSize = sel ? 0.22 : 0.13;
            int lStroke = sel ? 0xFF6FA3B5 : 0x557A93A6;
            int lFill = sel ? 0x556FA3B5 : 0x207A93A6;
            GizmoRenderer.drawMarker(new Vec3(launch[0], launch[1], launch[2]), lSize, lStroke, lFill,
                    sel ? ("#" + (i + 1) + (shot.customLaunch ? " 射" : " 地")) : null, true);
        }

        Shot selShot = selectedShot();
        if (selShot != null) {
            double[] anchorArr = this.selectedPoint == PointTarget.LAUNCH
                    ? ShowRunner.shotLaunchPosition(client, base, selShot)
                    : ShowRunner.shotBurstPosition(base, selShot);
            Vec3 anchor = new Vec3(anchorArr[0], anchorArr[1], anchorArr[2]);
            double scale = GizmoMath.gizmoScale(camera, anchor);
            String tag = this.selectedPoint == PointTarget.LAUNCH ? "发射位置" : "爆炸位置";
            GizmoRenderer.drawTranslateGizmo(anchor, scale, this.viewport.hoveredHandle(), this.viewport.activeHandle(), tag);
        }
    }

    private final class ShotViewportAdapter implements ViewportController.TargetAdapter {
        @Override
        public Vec3 gizmoAnchor() {
            Shot shot = selectedShot();
            if (shot == null) {
                return null;
            }
            Minecraft client = Minecraft.getInstance();
            double[] base = ShowRunner.resolveOrigin(client, show);
            double[] p = selectedPoint == PointTarget.LAUNCH
                    ? ShowRunner.shotLaunchPosition(client, base, shot)
                    : ShowRunner.shotBurstPosition(base, shot);
            return new Vec3(p[0], p[1], p[2]);
        }

        @Override
        public void beginDrag(boolean altHeld) {
            Shot shot = selectedShot();
            if (shot == null) {
                return;
            }
            pushUndo();
            snapShot = shot;
            snapOrigOffX = shot.offX;
            snapOrigOffY = shot.offY;
            snapOrigOffZ = shot.offZ;
            snapOrigCustomLaunch = shot.customLaunch;
            snapOrigLaunchX = shot.launchX;
            snapOrigLaunchY = shot.launchY;
            snapOrigLaunchZ = shot.launchZ;
            double[] lp = resolvedLaunchOffset(shot);
            snapOrigResolvedLaunchX = lp[0];
            snapOrigResolvedLaunchY = lp[1];
            snapOrigResolvedLaunchZ = lp[2];
        }

        @Override
        public void applyDragDelta(double dx, double dy, double dz, boolean altHeld, boolean snap) {
            Shot shot = snapShot;
            if (shot == null) {
                return;
            }
            boolean solo = altHeld || soloPointMode;
            if (!solo) {
                double px = selectedPoint == PointTarget.LAUNCH ? snapOrigResolvedLaunchX : snapOrigOffX;
                double py = selectedPoint == PointTarget.LAUNCH ? snapOrigResolvedLaunchY : snapOrigOffY;
                double pz = selectedPoint == PointTarget.LAUNCH ? snapOrigResolvedLaunchZ : snapOrigOffZ;
                double adx = (snap ? GizmoMath.snap(px + dx, 0.5) : px + dx) - px;
                double ady = (snap ? GizmoMath.snap(py + dy, 0.5) : py + dy) - py;
                double adz = (snap ? GizmoMath.snap(pz + dz, 0.5) : pz + dz) - pz;
                shot.offX = snapOrigOffX + adx;
                shot.offY = snapOrigOffY + ady;
                shot.offZ = snapOrigOffZ + adz;
                shot.customLaunch = true;
                shot.launchX = snapOrigResolvedLaunchX + adx;
                shot.launchY = snapOrigResolvedLaunchY + ady;
                shot.launchZ = snapOrigResolvedLaunchZ + adz;
            } else {
                shot.customLaunch = true;
                if (selectedPoint == PointTarget.LAUNCH) {
                    shot.offX = snapOrigOffX;
                    shot.offY = snapOrigOffY;
                    shot.offZ = snapOrigOffZ;
                    shot.launchX = snap ? GizmoMath.snap(snapOrigResolvedLaunchX + dx, 0.5) : snapOrigResolvedLaunchX + dx;
                    shot.launchY = snap ? GizmoMath.snap(snapOrigResolvedLaunchY + dy, 0.5) : snapOrigResolvedLaunchY + dy;
                    shot.launchZ = snap ? GizmoMath.snap(snapOrigResolvedLaunchZ + dz, 0.5) : snapOrigResolvedLaunchZ + dz;
                } else {
                    shot.offX = snap ? GizmoMath.snap(snapOrigOffX + dx, 0.5) : snapOrigOffX + dx;
                    shot.offY = snap ? GizmoMath.snap(snapOrigOffY + dy, 0.5) : snapOrigOffY + dy;
                    shot.offZ = snap ? GizmoMath.snap(snapOrigOffZ + dz, 0.5) : snapOrigOffZ + dz;
                    shot.launchX = snapOrigResolvedLaunchX;
                    shot.launchY = snapOrigResolvedLaunchY;
                    shot.launchZ = snapOrigResolvedLaunchZ;
                }
            }
            shot.clampValues();
        }

        @Override
        public void cancelDrag() {
            Shot shot = snapShot;
            if (shot != null) {
                shot.offX = snapOrigOffX;
                shot.offY = snapOrigOffY;
                shot.offZ = snapOrigOffZ;
                shot.customLaunch = snapOrigCustomLaunch;
                shot.launchX = snapOrigLaunchX;
                shot.launchY = snapOrigLaunchY;
                shot.launchZ = snapOrigLaunchZ;
                snapShot = null;
            }
        }

        @Override
        public void endDrag() {
            snapShot = null;
        }

        @Override
        public boolean pickWorldObject(Camera camera, double mx, double my, int guiW, int guiH) {
            Minecraft client = Minecraft.getInstance();
            double[] base = ShowRunner.resolveOrigin(client, show);
            double bestDist = 16.0;
            int bestShot = -1;
            PointTarget bestPoint = PointTarget.BURST;
            for (int i = 0; i < show.shots.size(); i++) {
                Shot s = show.shots.get(i);
                if (!s.enabled) {
                    continue;
                }
                double[] b = ShowRunner.shotBurstPosition(base, s);
                double[] bp = GizmoMath.project(camera, new Vec3(b[0], b[1], b[2]), guiW, guiH);
                if (bp != null) {
                    double d = Math.hypot(mx - bp[0], my - bp[1]);
                    if (d < bestDist) {
                        bestDist = d;
                        bestShot = i;
                        bestPoint = PointTarget.BURST;
                    }
                }
                double[] l = ShowRunner.shotLaunchPosition(client, base, s);
                double[] lp = GizmoMath.project(camera, new Vec3(l[0], l[1], l[2]), guiW, guiH);
                if (lp != null) {
                    double d = Math.hypot(mx - lp[0], my - lp[1]);
                    if (d < bestDist) {
                        bestDist = d;
                        bestShot = i;
                        bestPoint = PointTarget.LAUNCH;
                    }
                }
            }
            if (bestShot >= 0) {
                selectedShot = bestShot;
                selectedPoint = bestPoint;
                return true;
            }
            return false;
        }

        @Override
        public Vec3 focusTarget() {
            Vec3 a = gizmoAnchor();
            if (a != null) {
                return a;
            }
            double[] base = ShowRunner.resolveOrigin(Minecraft.getInstance(), show);
            return new Vec3(base[0], base[1], base[2]);
        }
    }

    private record Hot(String id, int x, int y, int w, int h) {
    }
}
