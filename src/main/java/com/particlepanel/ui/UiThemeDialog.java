// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.particlepanel.panel.ColorUtil;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Shared floating UI appearance customizer with style preset tabs, draggable sliders for
 * opacity and corner radius, font family switcher, per-preset exclusive options, and an
 * interactive 2D HSV Saturation-Value + Hue spectrum color picker on the right.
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

    private static final int SV_TEX_SIZE = 64;
    private static final int HUE_TEX_W = 128;
    private static final Identifier SV_TEX_ID = Identifier.fromNamespaceAndPath("particlepanel", "theme_sv_picker");
    private static final Identifier HUE_TEX_ID = Identifier.fromNamespaceAndPath("particlepanel", "theme_hue_picker");

    private static LinearDynamicTexture svTex;
    private static NativeImage svImg;
    private static LinearDynamicTexture hueTex;
    private static NativeImage hueImg;
    private static boolean pickerTexRegistered;
    private static float renderedHue = -1f;

    private boolean open;
    private boolean editingSecondary;
    private String editingHex; // "pri" or "sec"
    private String hexBuffer = "";

    // Preserved HSV state so dragging through S=0 or V=0 never loses Hue
    private float pickerH = 212f;
    private float pickerS = 0.70f;
    private float pickerV = 0.47f;
    private int syncedFromRgb = -1;

    // Slider & 2D picker bounds for smooth click/drag interaction
    private int opTrackX, opTrackY, opTrackW;
    private int modalOpTrackX, modalOpTrackY, modalOpTrackW;
    private int radTrackX, radTrackY, radTrackW;
    private int fontTrackX, fontTrackY, fontTrackW;
    private int svX, svY, svW, svH;
    private int hueX, hueY, hueW, hueH;
    private int dragTarget; // 0=none, 1=opacity, 2=radius, 3=sv2d, 4=hue, 5=fontSize, 6=modalOpacity, 7=fontDropScroll

    // Font dropdown drawer state
    private boolean fontDropdownOpen;
    private int fontDropdownScroll;
    private int fontDropdownMaxScroll;
    private final SmoothScroll fontDropScrollState = new SmoothScroll();
    private int fontDropX, fontDropY, fontDropW, fontDropH;
    private int dropListX, dropListY, dropListW, dropListH;
    private int dropSbX, dropSbY, dropSbW, dropSbH, dropSbGrab;

    public boolean isOpen() {
        return this.open;
    }

    public boolean isEditingHex() {
        return this.open && this.editingHex != null;
    }

    public boolean isDragging() {
        return this.open && this.dragTarget != 0;
    }

    public void open() {
        this.open = true;
        this.editingHex = null;
        this.hexBuffer = "";
        this.dragTarget = 0;
        this.fontDropdownOpen = false;
        UiAnimator.reset("modal:theme");
        UiAnimator.reset("drawer:font");
        syncHsvFromActiveRgb();
    }

    public void close() {
        commitHex();
        this.dragTarget = 0;
        this.fontDropdownOpen = false;
        UiAnimator.reset("modal:theme");
        UiAnimator.reset("drawer:font");
        this.open = false;
    }

    public void render(GuiGraphicsExtractor g, Font font, int screenW, int screenH, int mouseX, int mouseY, HotSink hots) {
        if (!this.open) {
            return;
        }
        UiThemeConfig cfg = UiThemeConfig.get();
        UiThemePreset active = cfg.active();
        UiThemeConfig.StyleSettings s = cfg.current();
        int activeRgb = this.editingSecondary ? s.secondaryRgb : s.primaryRgb;
        if (this.dragTarget != 3 && this.dragTarget != 4 && activeRgb != this.syncedFromRgb) {
            syncHsvFromActiveRgb();
        }

        float openT = UiAnimator.smooth("modal:theme", 1.0f, 20.0f, 0.0f);
        int w = Math.min(540, screenW - 14);
        int h = Math.min(324, screenH - 12);
        int x = (screenW - w) / 2;
        int y = (screenH - h) / 2 + Math.round((1.0f - UiAnimator.easeOutCubic(openT)) * 6.0f);

        Ui.roundedFill(g, x + 3, y + 4, w, h, cfg.panelRadius(), UiAnimator.withAlpha(0x55000000, openT));
        Ui.roundedFrame(g, x, y, w, h, cfg.panelRadius(), UiAnimator.withAlpha(cfg.modalBg(), openT), UiAnimator.withAlpha(cfg.accent(), openT));
        Ui.dockHeader(g, font, x + 1, y + 1, w - 2, 14, "外观风格设置 · 当前: " + active.zh, true);

        // Preset strip (5 equal buttons across full dialog width)
        int py = y + 19;
        int px = x + 6;
        int availW = w - 12;
        UiThemePreset[] presets = UiThemePreset.values();
        int gap = 3;
        int tabW = (availW - gap * (presets.length - 1)) / presets.length;
        int activeTabX = px;
        for (int i = 0; i < presets.length; i++) {
            UiThemePreset p = presets[i];
            int bx = px + i * (tabW + gap);
            boolean sel = p == active;
            if (sel) {
                activeTabX = bx;
            }
            boolean hov = Ui.hover(mouseX, mouseY, bx, py, tabW, 13);
            Ui.button(g, font, bx, py, tabW, 13, p.zh, hov, true, sel);
            hots.add("theme:preset:" + p.name(), bx, py, tabW, 13);
        }
        Ui.slidingIndicator(g, "ind:themeTab", activeTabX + 3, Math.max(8, tabW - 6), py + 12, 2, cfg.accent2());

        // Split below tabs into Left controls & Right 2D HSV Color Picker
        int rightW = Math.min(200, Math.max(146, w * 38 / 100));
        int leftW = availW - rightW - 8;
        int rightX = px + leftW + 8;
        int topContentY = py + 18;

        // Vertical divider
        g.fill(rightX - 4, topContentY, rightX - 3, y + h - 24, cfg.border());

        // ---- Left column: Sliders, Font/Density, Color target + swatches, Exclusive options ----
        int ry = topContentY;
        ry = drawSlider(g, font, cfg, px, ry, leftW, "透明度", s.opacity + "%", (s.opacity - 35) / 65.0, mouseX, mouseY, 1);
        ry = drawSlider(g, font, cfg, px, ry, leftW, "弹窗透明", s.modalOpacity + "%", (s.modalOpacity - 50) / 50.0, mouseX, mouseY, 6);
        ry = drawSlider(g, font, cfg, px, ry, leftW, "圆角", s.cornerRadius + "px", s.cornerRadius / 8.0, mouseX, mouseY, 2);
        ry = drawSlider(g, font, cfg, px, ry, leftW, "字号", cfg.fontSizePct() + "%", (cfg.fontSizePct() - 75) / 75.0, mouseX, mouseY, 5);

        // Density + Font dropdown drawer trigger row
        String densTxt = switch (s.density) {
            case 1 -> "标准";
            case 2 -> "宽裕";
            default -> "紧凑";
        };
        int densW = 60;
        Ui.button(g, font, px, ry, densW, 13, "尺度:" + densTxt, Ui.hover(mouseX, mouseY, px, ry, densW, 13), true);
        hots.add("theme:density", px, ry, densW, 13);

        int fx = px + densW + 4;
        int fw = leftW - densW - 4;
        this.fontDropX = fx;
        this.fontDropY = ry;
        this.fontDropW = fw;
        this.fontDropH = 13;
        boolean fontHov = Ui.hover(mouseX, mouseY, fx, ry, fw, 13);
        Ui.roundedFrame(g, fx, ry, fw, 13, cfg.buttonRadius(13),
                this.fontDropdownOpen ? cfg.btnActiveFill() : cfg.inputBg(fontHov),
                (this.fontDropdownOpen || fontHov) ? cfg.accent() : cfg.border());
        String fontLabel = "字体: " + UiThemeConfig.displayFontName(cfg.fontFamily());
        Ui.text(g, font, Ui.fit(font, fontLabel, fw - 16), fx + 4, ry + Math.max(1, (13 - Ui.lineHeight(font)) / 2), cfg.text());
        Ui.drawChevron(g, fx + fw - 9, ry + 5, this.fontDropdownOpen ? 0xFFFFFFFF : cfg.textDim(), this.fontDropdownOpen);
        hots.add("theme:font:toggle", fx, ry, fw, 13);
        ry += 17;

        // Target color selector ([主色调] / [副色调]) + quick swatches
        int tabColW = (leftW - 3) / 2;
        Ui.button(g, font, px, ry, tabColW, 13, "主色调 #" + hex(s.primaryRgb),
                Ui.hover(mouseX, mouseY, px, ry, tabColW, 13), true, !this.editingSecondary);
        hots.add("theme:target:pri", px, ry, tabColW, 13);
        Ui.button(g, font, px + tabColW + 3, ry, tabColW, 13, "副色调 #" + hex(s.secondaryRgb),
                Ui.hover(mouseX, mouseY, px + tabColW + 3, ry, tabColW, 13), true, this.editingSecondary);
        hots.add("theme:target:sec", px + tabColW + 3, ry, tabColW, 13);
        ry += 16;

        // 10 quick swatches
        int sw = Math.max(12, (leftW - 2 * (SWATCHES.length - 1)) / SWATCHES.length);
        int swGap = 2;
        for (int i = 0; i < SWATCHES.length; i++) {
            int sx = px + i * (sw + swGap);
            boolean sel = (activeRgb & 0xFFFFFF) == (SWATCHES[i] & 0xFFFFFF);
            boolean hov = Ui.hover(mouseX, mouseY, sx, ry, sw, 11);
            Ui.swatch(g, sx, ry, sw, 11, SWATCHES[i], sel || hov);
            hots.add("theme:" + (this.editingSecondary ? "sec:" : "pri:") + i, sx, ry, sw, 11);
        }
        ry += 16;

        // Exclusive options section
        Ui.sectionHeader(g, font, px, ry, leftW, 12, active.zh + " 独有选项");
        ry += 15;
        switch (active) {
            case AXIOM -> {
                ry = toggleOption(g, font, px, ry, leftW, "经典蓝条标题栏", s.axiomBlueHeaders, "theme:ex:axiomBlue", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, leftW, "分区折叠三角指示", s.axiomDisclosureArrows, "theme:ex:axiomArrows", mouseX, mouseY, hots);
                String gridTxt = switch (s.axiomGridLines) {
                    case 0 -> "弱";
                    case 2 -> "强";
                    default -> "中";
                };
                ry = cycleOption(g, font, px, ry, leftW, "1px 分隔线强度", gridTxt, "theme:ex:axiomGrid", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, leftW, "底部快捷键状态条", s.axiomStatusBar, "theme:ex:axiomStatus", mouseX, mouseY, hots);
            }
            case VS -> {
                ry = toggleOption(g, font, px, ry, leftW, "调试紫状态强调（副色标题/底栏）", s.vsDebugPurple, "theme:ex:vsPurple", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, leftW, "面板顶部 2px 激活指示条", s.vsTabTopBar, "theme:ex:vsTopBar", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, leftW, "经典双线凹槽边框", s.vsBevelDivider, "theme:ex:vsBevel", mouseX, mouseY, hots);
            }
            case VSCODE -> {
                ry = toggleOption(g, font, px, ry, leftW, "左侧活动栏主色竖条", s.vscodeActivityStripe, "theme:ex:vscStripe", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, leftW, "底部状态栏主色填充", s.vscodeTintedStatusBar, "theme:ex:vscStatus", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, leftW, "悬停/聚焦亮色外框", s.vscodeFocusRing, "theme:ex:vscFocus", mouseX, mouseY, hots);
            }
            case GOOGLE -> {
                ry = toggleOption(g, font, px, ry, leftW, "胶囊形大圆角按钮", s.googlePillButtons, "theme:ex:gPill", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, leftW, "无硬边框色调抬升卡片", s.googleBorderlessTonal, "theme:ex:gTonal", mouseX, mouseY, hots);
                String elevTxt = switch (s.googleElevation) {
                    case 0 -> "低";
                    case 2 -> "高";
                    default -> "中";
                };
                ry = cycleOption(g, font, px, ry, leftW, "材质层级亮度差", elevTxt, "theme:ex:gElev", mouseX, mouseY, hots);
            }
            case WINDOWS_TILE -> {
                ry = toggleOption(g, font, px, ry, leftW, "磁贴左侧彩色强调条", s.tileAccentStripe, "theme:ex:tileStripe", mouseX, mouseY, hots);
                String gapTxt = switch (s.tileGap) {
                    case 0 -> "紧 (1px)";
                    case 2 -> "宽 (4px)";
                    default -> "中 (2px)";
                };
                ry = cycleOption(g, font, px, ry, leftW, "磁贴分块间距", gapTxt, "theme:ex:tileGap", mouseX, mouseY, hots);
                ry = toggleOption(g, font, px, ry, leftW, "Fluent 悬停高光边框", s.tileRevealBorder, "theme:ex:tileReveal", mouseX, mouseY, hots);
            }
        }

        // ---- Right column: 2D HSV Saturation-Value Square + Hue Bar + Live Preview ----
        renderRightColorPicker(g, font, cfg, rightX, topContentY, rightW, Math.max(110, Math.min(144, h - 134)), activeRgb, mouseX, mouseY, hots);

        // Bottom actions
        int by = y + h - 20;
        Ui.button(g, font, px, by, 76, 13, "恢复默认", Ui.hover(mouseX, mouseY, px, by, 76, 13), true);
        hots.add("theme:reset", px, by, 76, 13);
        Ui.button(g, font, x + w - 6 - 58, by, 58, 13, "完成", Ui.hover(mouseX, mouseY, x + w - 6 - 58, by, 58, 13), true, true);
        hots.add("theme:close", x + w - 6 - 58, by, 58, 13);

        // Floating font dropdown drawer rendered LAST so it overlaps all controls cleanly
        if (this.fontDropdownOpen) {
            renderFontDropdownDrawer(g, font, cfg, y + h - 6, mouseX, mouseY, hots);
        }
    }

    private void renderFontDropdownDrawer(GuiGraphicsExtractor g, Font font, UiThemeConfig cfg,
            int dialogBottom, int mouseX, int mouseY, HotSink hots) {
        float drawerT = UiAnimator.smooth("drawer:font", 1.0f, 22.0f, 0.0f);
        List<String> fonts = UiThemeConfig.availableFonts();
        int rowH = 13;
        int visibleRows = Math.min(7, Math.max(1, fonts.size()));
        int dw = Math.max(this.fontDropW, 142);
        int targetDh = visibleRows * rowH + 4;
        int dh = Math.max(18, Math.round(targetDh * (0.25f + 0.75f * UiAnimator.easeOutCubic(drawerT))));
        int dx = this.fontDropX;
        int dy = this.fontDropY + this.fontDropH + 2;
        if (dy + targetDh > dialogBottom) {
            dy = Math.max(8, this.fontDropY - dh - 2);
        }
        this.dropListX = dx + 1;
        this.dropListY = dy + 2;
        this.dropListW = dw - 2;
        this.dropListH = dh - 4;

        int totalH = fonts.size() * rowH;
        this.fontDropdownMaxScroll = Math.max(0, totalH - (targetDh - 4));
        this.fontDropScrollState.setMax(this.fontDropdownMaxScroll);
        this.fontDropdownScroll = this.fontDropScrollState.update();

        // Soft backdrop shadow + elevated drawer frame
        int dr = cfg.panelRadius();
        Ui.roundedFill(g, dx + 2, dy + 2, dw, dh, dr, UiAnimator.withAlpha(0x66000000, drawerT));
        Ui.roundedFrame(g, dx, dy, dw, dh, dr, cfg.panelBgElevated(), cfg.accent());

        String currentFam = cfg.fontFamily();
        int scrollBarW = this.fontDropdownMaxScroll > 0 ? (Ui.SCROLLBAR_THICKNESS + 2) : 0;
        int rowR = cfg.microRadius(rowH);
        g.enableScissor(dx + 1, dy + 2, dx + dw - 1, dy + dh - 2);
        for (int i = 0; i < fonts.size(); i++) {
            int rowY = this.dropListY + i * rowH - this.fontDropdownScroll;
            if (rowY + rowH <= this.dropListY || rowY >= this.dropListY + this.dropListH) {
                continue;
            }
            String fam = fonts.get(i);
            boolean sel = fam.equalsIgnoreCase(currentFam);
            boolean hov = Ui.hover(mouseX, mouseY, dx + 2, rowY, dw - 4 - scrollBarW, rowH)
                    && mouseY >= this.dropListY && mouseY < this.dropListY + this.dropListH;
            float rowT = UiAnimator.hoverLevel("fdrow:" + i, hov);
            if (sel) {
                Ui.roundedFill(g, dx + 2, rowY, dw - 4 - scrollBarW, rowH, rowR, cfg.rowSelectedFill());
                Ui.roundedFill(g, dx + 2, rowY + 1, 2, rowH - 2, Math.min(1, rowR), cfg.accent());
            } else if (rowT > 0.02f) {
                Ui.roundedFill(g, dx + 2, rowY, dw - 4 - scrollBarW, rowH, rowR, UiAnimator.withAlpha(cfg.rowHoverFill(), rowT));
            }
            String label = UiThemeConfig.displayFontName(fam);
            Ui.text(g, font, Ui.fit(font, label, dw - 12 - scrollBarW),
                    dx + 7, rowY + Math.max(1, (rowH - Ui.lineHeight(font)) / 2),
                    sel || hov ? 0xFFFFFFFF : cfg.text());
            hots.add("theme:font:pick:" + i, dx + 2, rowY, dw - 4 - scrollBarW, rowH);
        }
        g.disableScissor();

        if (this.fontDropdownMaxScroll > 0 && this.dropListH > 12) {
            this.dropSbX = dx + dw - Ui.SCROLLBAR_THICKNESS - 2;
            this.dropSbY = this.dropListY;
            this.dropSbW = Ui.SCROLLBAR_THICKNESS;
            this.dropSbH = this.dropListH;
            Ui.verticalScrollBar(g, "fontdrop", this.dropSbX, this.dropSbY, this.dropSbW, this.dropSbH,
                    this.fontDropdownScroll, this.fontDropdownMaxScroll, totalH, mouseX, mouseY, this.dragTarget == 7);
        } else {
            this.dropSbW = 0;
        }
    }

    private int drawSlider(GuiGraphicsExtractor g, Font font, UiThemeConfig cfg,
            int x, int y, int w, String label, String valueText, double norm, int mouseX, int mouseY, int dragKind) {
        Ui.text(g, font, label, x, y + Math.max(1, (12 - Ui.lineHeight(font)) / 2), cfg.textDim());
        int trackX = x + 46;
        int trackW = w - 46 - 34;
        int trackY = y + 2;
        int trackH = 8;
        if (dragKind == 1) {
            this.opTrackX = trackX;
            this.opTrackY = trackY - 2;
            this.opTrackW = trackW;
        } else if (dragKind == 6) {
            this.modalOpTrackX = trackX;
            this.modalOpTrackY = trackY - 2;
            this.modalOpTrackW = trackW;
        } else if (dragKind == 2) {
            this.radTrackX = trackX;
            this.radTrackY = trackY - 2;
            this.radTrackW = trackW;
        } else {
            this.fontTrackX = trackX;
            this.fontTrackY = trackY - 2;
            this.fontTrackW = trackW;
        }
        double clamped = Math.max(0.0, Math.min(1.0, norm));
        boolean hov = Ui.hover(mouseX, mouseY, trackX - 2, trackY - 2, trackW + 4, trackH + 4);
        int tr = cfg.controlRadius(trackH);
        Ui.roundedFrame(g, trackX, trackY, trackW, trackH, tr, cfg.inputBg(false),
                (hov || this.dragTarget == dragKind) ? cfg.accent() : cfg.border());
        int fillW = Math.max(2, (int) Math.round((trackW - 2) * clamped));
        Ui.roundedFill(g, trackX + 1, trackY + 1, fillW, trackH - 2, cfg.innerRadius(tr), cfg.accent());
        int knobX = trackX + 1 + Math.max(0, Math.min(trackW - 5, (int) Math.round((trackW - 5) * clamped)));
        RoundedRectRenderer.drawFill(g, knobX, trackY - 1, 4, trackH + 2, Math.min(2, cfg.panelRadius()), 0xFFF2F6FF);

        Ui.text(g, font, valueText, trackX + trackW + 5, y + Math.max(1, (12 - Ui.lineHeight(font)) / 2), cfg.text());
        return y + 14;
    }

    private void renderRightColorPicker(GuiGraphicsExtractor g, Font font, UiThemeConfig cfg,
            int x, int y, int w, int boxH, int activeRgb, int mouseX, int mouseY, HotSink hots) {
        Ui.sectionHeader(g, font, x, y, w, 12, this.editingSecondary ? "取色器 · 副色调" : "取色器 · 主色调");
        int py = y + 15;
        int boxW = w - 2;
        this.svX = x + 1;
        this.svY = py;
        this.svW = boxW;
        this.svH = boxH;

        int boxR = cfg.microRadius(6);
        ensurePickerTextures();
        if (pickerTexRegistered) {
            if (Math.abs(renderedHue - this.pickerH) > 0.25f) {
                updateSvTexture(this.pickerH);
            }
            Ui.roundedFrame(g, this.svX - 1, this.svY - 1, this.svW + 2, this.svH + 2, boxR, cfg.inputBg(false), cfg.border());
            g.blit(RenderPipelines.GUI_TEXTURED, SV_TEX_ID, this.svX, this.svY,
                    0f, 0f, this.svW, this.svH, SV_TEX_SIZE, SV_TEX_SIZE, SV_TEX_SIZE, SV_TEX_SIZE, 0xFFFFFFFF);
        } else {
            Ui.roundedFrame(g, this.svX - 1, this.svY - 1, this.svW + 2, this.svH + 2, boxR, 0xFF000000 | activeRgb, cfg.border());
        }

        // Crisp SV cursor crosshair
        int cx = this.svX + (int) Math.round(this.pickerS * (this.svW - 1));
        int cy = this.svY + (int) Math.round((1.0f - this.pickerV) * (this.svH - 1));
        g.fill(cx - 4, cy - 1, cx + 5, cy + 2, 0xAA000000);
        g.fill(cx - 1, cy - 4, cx + 2, cy + 5, 0xAA000000);
        g.fill(cx - 3, cy, cx + 4, cy + 1, 0xFFFFFFFF);
        g.fill(cx, cy - 3, cx + 1, cy + 4, 0xFFFFFFFF);

        // Hue spectrum slider below the 2D SV square
        int hy = py + boxH + 7;
        this.hueX = this.svX;
        this.hueY = hy;
        this.hueW = this.svW;
        this.hueH = 12;
        Ui.roundedFrame(g, this.hueX - 1, this.hueY - 1, this.hueW + 2, this.hueH + 2, boxR, 0xFF10131A, cfg.border());
        if (pickerTexRegistered) {
            g.blit(RenderPipelines.GUI_TEXTURED, HUE_TEX_ID, this.hueX, this.hueY,
                    0f, 0f, this.hueW, this.hueH, HUE_TEX_W, 1, HUE_TEX_W, 1, 0xFFFFFFFF);
        }
        int hx = this.hueX + (int) Math.round((this.pickerH / 360.0f) * (this.hueW - 1));
        g.fill(hx - 1, this.hueY - 1, hx + 2, this.hueY + this.hueH + 1, 0xFFFFFFFF);
        g.fill(hx, this.hueY, hx + 1, this.hueY + this.hueH, 0xFF10131A);

        // Preview swatch + RGB + editable #HEX readout
        int iy = hy + this.hueH + 8;
        int swSize = 24;
        Ui.swatch(g, this.svX, iy, swSize, 22, activeRgb, true);
        int r = (activeRgb >> 16) & 0xFF;
        int gr = (activeRgb >> 8) & 0xFF;
        int b = activeRgb & 0xFF;
        Ui.text(g, font, "RGB " + r + "," + gr + "," + b, this.svX + swSize + 5, iy + 1, cfg.textDim());

        String hexKey = this.editingSecondary ? "sec" : "pri";
        boolean editing = hexKey.equals(this.editingHex);
        int hxBox = this.svX + swSize + 5;
        int hwBox = Math.max(54, this.svW - swSize - 5);
        String hexTxt = editing ? ("#" + this.hexBuffer) : ("#" + hex(activeRgb));
        Ui.roundedFrame(g, hxBox, iy + 11, hwBox, 11, cfg.controlRadius(11), cfg.inputBg(editing), editing ? cfg.accent() : cfg.border());
        Ui.text(g, font, Ui.fit(font, hexTxt, hwBox - 4), hxBox + 3, iy + 12, editing ? 0xFFFFFFFF : cfg.text());
        hots.add("theme:hex:" + hexKey, hxBox, iy + 11, hwBox, 11);
    }

    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.open || button != 0) {
            return false;
        }
        if (this.fontDropdownOpen) {
            if (this.dropSbW > 0 && mx >= this.dropSbX - 2 && mx <= this.dropSbX + this.dropSbW + 2
                    && my >= this.dropSbY && my < this.dropSbY + this.dropSbH) {
                this.dragTarget = 7;
                int totalH = UiThemeConfig.availableFonts().size() * 13;
                int[] tb = Ui.scrollThumbBounds(this.dropSbY, this.dropSbH, this.fontDropdownScroll, this.fontDropdownMaxScroll, totalH);
                this.dropSbGrab = (my >= tb[0] && my <= tb[0] + tb[1]) ? (int) Math.round(my - tb[0]) : tb[1] / 2;
                applyFontDropScrollDrag(my);
                return true;
            }
            if (mx >= this.dropListX && mx < this.dropListX + this.dropListW
                    && my >= this.dropListY && my < this.dropListY + this.dropListH) {
                int idx = (int) ((my - this.dropListY + this.fontDropdownScroll) / 13.0);
                List<String> fonts = UiThemeConfig.availableFonts();
                if (idx >= 0 && idx < fonts.size()) {
                    UiThemeConfig.get().setFontFamily(fonts.get(idx));
                }
                this.fontDropdownOpen = false;
                return true;
            }
            if (mx >= this.fontDropX && mx < this.fontDropX + this.fontDropW
                    && my >= this.fontDropY && my < this.fontDropY + this.fontDropH) {
                this.fontDropdownOpen = false;
                return true;
            }
            this.fontDropdownOpen = false;
            return true;
        }
        if (inSliderHit(mx, my, this.opTrackX, this.opTrackY, this.opTrackW, 14)) {
            this.dragTarget = 1;
            applySliderDrag(mx, 1);
            return true;
        }
        if (inSliderHit(mx, my, this.modalOpTrackX, this.modalOpTrackY, this.modalOpTrackW, 14)) {
            this.dragTarget = 6;
            applySliderDrag(mx, 6);
            return true;
        }
        if (inSliderHit(mx, my, this.radTrackX, this.radTrackY, this.radTrackW, 14)) {
            this.dragTarget = 2;
            applySliderDrag(mx, 2);
            return true;
        }
        if (inSliderHit(mx, my, this.fontTrackX, this.fontTrackY, this.fontTrackW, 14)) {
            this.dragTarget = 5;
            applySliderDrag(mx, 5);
            return true;
        }
        if (mx >= this.svX && mx < this.svX + this.svW && my >= this.svY && my < this.svY + this.svH) {
            this.dragTarget = 3;
            applySvPick(mx, my);
            return true;
        }
        if (mx >= this.hueX && mx < this.hueX + this.hueW && my >= this.hueY - 2 && my < this.hueY + this.hueH + 2) {
            this.dragTarget = 4;
            applyHuePick(mx);
            return true;
        }
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double scrollY) {
        if (!this.open || !this.fontDropdownOpen) {
            return false;
        }
        this.fontDropScrollState.wheel(scrollY, 26.0);
        return true;
    }

    public boolean mouseDragged(double mx, double my) {
        if (!this.open || this.dragTarget == 0) {
            return false;
        }
        switch (this.dragTarget) {
            case 1 -> applySliderDrag(mx, 1);
            case 2 -> applySliderDrag(mx, 2);
            case 3 -> applySvPick(mx, my);
            case 4 -> applyHuePick(mx);
            case 5 -> applySliderDrag(mx, 5);
            case 6 -> applySliderDrag(mx, 6);
            case 7 -> applyFontDropScrollDrag(my);
            default -> {
                return false;
            }
        }
        return true;
    }

    private void applyFontDropScrollDrag(double my) {
        if (this.fontDropdownMaxScroll <= 0 || this.dropSbH <= 0) {
            return;
        }
        int totalH = UiThemeConfig.availableFonts().size() * 13;
        int[] tb = Ui.scrollThumbBounds(this.dropSbY, this.dropSbH, this.fontDropdownScroll, this.fontDropdownMaxScroll, totalH);
        int travel = Math.max(1, this.dropSbH - tb[1]);
        double frac = Math.max(0.0, Math.min(1.0, (my - this.dropSbGrab - this.dropSbY) / travel));
        int next = Math.max(0, Math.min(this.fontDropdownMaxScroll, (int) Math.round(frac * this.fontDropdownMaxScroll)));
        this.fontDropScrollState.jumpTo(next);
        this.fontDropdownScroll = next;
    }

    public void mouseReleased() {
        if (this.dragTarget != 0) {
            int finished = this.dragTarget;
            this.dragTarget = 0;
            if (finished != 7) {
                UiThemeConfig.get().save();
            }
        }
    }

    private void applySliderDrag(double mx, int dragKind) {
        int tx = switch (dragKind) {
            case 1 -> this.opTrackX;
            case 2 -> this.radTrackX;
            case 6 -> this.modalOpTrackX;
            default -> this.fontTrackX;
        };
        int tw = Math.max(1, switch (dragKind) {
            case 1 -> this.opTrackW;
            case 2 -> this.radTrackW;
            case 6 -> this.modalOpTrackW;
            default -> this.fontTrackW;
        });
        double t = Math.max(0.0, Math.min(1.0, (mx - tx) / tw));
        UiThemeConfig cfg = UiThemeConfig.get();
        if (dragKind == 1) {
            cfg.current().opacity = (int) Math.round(35 + t * 65.0);
        } else if (dragKind == 6) {
            cfg.current().modalOpacity = (int) Math.round(50 + t * 50.0);
        } else if (dragKind == 2) {
            cfg.current().cornerRadius = (int) Math.round(t * 8.0);
        } else {
            cfg.setFontSizePct((int) Math.round(75.0 + t * 75.0));
        }
        cfg.current().clamp();
    }

    private void applySvPick(double mx, double my) {
        this.pickerS = (float) Math.max(0.0, Math.min(1.0, (mx - this.svX) / Math.max(1, this.svW - 1)));
        this.pickerV = (float) Math.max(0.0, Math.min(1.0, 1.0 - (my - this.svY) / Math.max(1, this.svH - 1)));
        writeHsvToActiveRgb();
    }

    private void applyHuePick(double mx) {
        double t = Math.max(0.0, Math.min(1.0, (mx - this.hueX) / Math.max(1, this.hueW - 1)));
        this.pickerH = (float) (t * 359.5);
        writeHsvToActiveRgb();
    }

    private void writeHsvToActiveRgb() {
        int rgb = ColorUtil.hsv(this.pickerH, this.pickerS, this.pickerV) & 0xFFFFFF;
        UiThemeConfig.StyleSettings s = UiThemeConfig.get().current();
        if (this.editingSecondary) {
            s.secondaryRgb = rgb;
        } else {
            s.primaryRgb = rgb;
        }
        this.syncedFromRgb = rgb;
        this.editingHex = null;
    }

    private void syncHsvFromActiveRgb() {
        UiThemeConfig.StyleSettings s = UiThemeConfig.get().current();
        int rgb = (this.editingSecondary ? s.secondaryRgb : s.primaryRgb) & 0xFFFFFF;
        float[] hsv = java.awt.Color.RGBtoHSB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, null);
        if (hsv[1] > 0.01f && hsv[2] > 0.01f) {
            this.pickerH = hsv[0] * 360.0f;
        }
        this.pickerS = hsv[1];
        this.pickerV = hsv[2];
        this.syncedFromRgb = rgb;
    }

    private static boolean inSliderHit(double mx, double my, int x, int y, int w, int h) {
        return w > 0 && mx >= x - 3 && mx <= x + w + 3 && my >= y && my <= y + h;
    }

    private static void ensurePickerTextures() {
        if (pickerTexRegistered) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getTextureManager() == null) {
            return;
        }
        svImg = new NativeImage(SV_TEX_SIZE, SV_TEX_SIZE, true);
        svTex = new LinearDynamicTexture("particlepanel_sv_picker", svImg);
        client.getTextureManager().register(SV_TEX_ID, svTex);

        hueImg = new NativeImage(HUE_TEX_W, 1, true);
        for (int px = 0; px < HUE_TEX_W; px++) {
            double h = (px / (double) Math.max(1, HUE_TEX_W - 1)) * 360.0;
            hueImg.setPixel(px, 0, 0xFF000000 | ColorUtil.hsv(h, 1.0, 1.0));
        }
        hueTex = new LinearDynamicTexture("particlepanel_hue_picker", hueImg);
        hueTex.upload();
        client.getTextureManager().register(HUE_TEX_ID, hueTex);
        pickerTexRegistered = true;
        renderedHue = -1f;
    }

    private static void updateSvTexture(float hue) {
        if (svImg == null || svTex == null) {
            return;
        }
        for (int py = 0; py < SV_TEX_SIZE; py++) {
            double v = 1.0 - py / (double) (SV_TEX_SIZE - 1);
            for (int px = 0; px < SV_TEX_SIZE; px++) {
                double s = px / (double) (SV_TEX_SIZE - 1);
                svImg.setPixel(px, py, 0xFF000000 | ColorUtil.hsv(hue, s, v));
            }
        }
        svTex.upload();
        renderedHue = hue;
    }

    private static int toggleOption(GuiGraphicsExtractor g, Font font, int x, int y, int w,
            String label, boolean checked, String id, int mouseX, int mouseY, HotSink hots) {
        Ui.toggle(g, font, x, y, w, 13, label, checked, Ui.hover(mouseX, mouseY, x, y, w, 13));
        hots.add(id, x, y, w, 13);
        return y + 15;
    }

    private static int cycleOption(GuiGraphicsExtractor g, Font font, int x, int y, int w,
            String label, String value, String id, int mouseX, int mouseY, HotSink hots) {
        UiThemeConfig cfg = UiThemeConfig.get();
        Ui.text(g, font, label, x + 2, y + 2, cfg.textDim());
        int bw = 74;
        int bx = x + w - bw;
        Ui.button(g, font, bx, y, bw, 13, value, Ui.hover(mouseX, mouseY, bx, y, bw, 13), true);
        hots.add(id, bx, y, bw, 13);
        return y + 15;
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
            syncHsvFromActiveRgb();
            return true;
        }
        if (id.startsWith("theme:preset:")) {
            commitHex();
            cfg.select(UiThemePreset.byName(id.substring("theme:preset:".length())));
            syncHsvFromActiveRgb();
            return true;
        }
        if (id.equals("theme:target:pri")) {
            commitHex();
            this.editingSecondary = false;
            syncHsvFromActiveRgb();
            return true;
        }
        if (id.equals("theme:target:sec")) {
            commitHex();
            this.editingSecondary = true;
            syncHsvFromActiveRgb();
            return true;
        }
        if (id.equals("theme:font:toggle")) {
            this.fontDropdownOpen = !this.fontDropdownOpen;
            if (this.fontDropdownOpen) {
                UiAnimator.reset("drawer:font");
                List<String> fonts = UiThemeConfig.availableFonts();
                int idx = Math.max(0, fonts.indexOf(cfg.fontFamily()));
                this.fontDropdownScroll = Math.max(0, (idx - 3) * 13);
            }
            return true;
        }
        if (id.startsWith("theme:font:pick:")) {
            int idx = parseIdx(id.substring("theme:font:pick:".length()));
            List<String> fonts = UiThemeConfig.availableFonts();
            if (idx >= 0 && idx < fonts.size()) {
                cfg.setFontFamily(fonts.get(idx));
            }
            this.fontDropdownOpen = false;
            return true;
        }
        if (id.equals("theme:font:prev") || id.equals("theme:font:next")) {
            List<String> fonts = UiThemeConfig.availableFonts();
            int idx = fonts.indexOf(cfg.fontFamily());
            if (idx < 0) {
                idx = 0;
            }
            int dir = id.endsWith("prev") ? -1 : 1;
            cfg.setFontFamily(fonts.get((idx + dir + fonts.size()) % fonts.size()));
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
                this.editingSecondary = false;
                this.editingHex = null;
                syncHsvFromActiveRgb();
                cfg.save();
            }
            return true;
        }
        if (id.startsWith("theme:sec:")) {
            int idx = parseIdx(id.substring("theme:sec:".length()));
            if (idx >= 0 && idx < SWATCHES.length) {
                s.secondaryRgb = SWATCHES[idx];
                this.editingSecondary = true;
                this.editingHex = null;
                syncHsvFromActiveRgb();
                cfg.save();
            }
            return true;
        }
        if (id.equals("theme:hex:pri")) {
            commitHex();
            this.editingSecondary = false;
            this.editingHex = "pri";
            this.hexBuffer = hex(s.primaryRgb);
            return true;
        }
        if (id.equals("theme:hex:sec")) {
            commitHex();
            this.editingSecondary = true;
            this.editingHex = "sec";
            this.hexBuffer = hex(s.secondaryRgb);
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
            if (this.fontDropdownOpen) {
                this.fontDropdownOpen = false;
                return true;
            }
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
            syncHsvFromActiveRgb();
            cfg.save();
        } catch (NumberFormatException ignored) {
            // Keep existing color on invalid input.
        }
    }

    private static String hex(int rgb) {
        return String.format(Locale.ROOT, "%06X", rgb & 0xFFFFFF);
    }

    private static int parseIdx(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
