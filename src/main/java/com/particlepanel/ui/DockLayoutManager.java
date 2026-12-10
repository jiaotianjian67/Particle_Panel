// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Shared VS Code-style dock layout & interaction manager for {@code LIBRARY}, {@code INSPECTOR},
 * and {@code TIMELINE}. Supports title-bar drag-to-dock or float, 9-anchor relative positioning,
 * magnetic edge/center/sibling snapping with live ghost previews, 8-direction resizing, and
 * smooth frame-delta transitions across workspace switches and preset loads.
 */
public final class DockLayoutManager {
    public static final int HEADER_H = 12;
    private static final int MIN_W = 104;
    private static final int MIN_H = 54;
    private static final int MIN_STRIP_H = 34;
    private static final int SNAP_DIST = 8;
    private static final int DRAG_THRESHOLD = 3;

    private static final int EDGE_W = 1;
    private static final int EDGE_E = 2;
    private static final int EDGE_N = 4;
    private static final int EDGE_S = 8;

    private int screenW = 854;
    private int screenH = 480;
    private int topBarH = 15;
    private int footerH = 29;
    private int tileGap = 2;
    private int workX = 2;
    private int workY = 17;
    private int workW = 850;
    private int workH = 432;
    private boolean hidden;
    private double scaleFactor = 1.0;

    private final Map<UiLayoutConfig.DockId, int[]> targetRects = new EnumMap<>(UiLayoutConfig.DockId.class);
    private final Map<UiLayoutConfig.DockId, int[]> animRects = new EnumMap<>(UiLayoutConfig.DockId.class);

    // Drag / Resize state
    private UiLayoutConfig.DockId pendingDragDock;
    private int pressX;
    private int pressY;
    private UiLayoutConfig.DockId activeDragDock;
    private int dragOffX;
    private int dragOffY;
    private int dragX;
    private int dragY;
    private int dragW;
    private int dragH;

    // Live snap / drop preview during active drag
    private UiLayoutConfig.DockZone dropZone = UiLayoutConfig.DockZone.FLOATING;
    private UiLayoutConfig.AnchorPoint dropAnchor = UiLayoutConfig.AnchorPoint.TOP_LEFT;
    private int dropOrder;
    private int[] ghostRect;
    private int snapGuideX = Integer.MIN_VALUE;
    private int snapGuideY = Integer.MIN_VALUE;
    private String snapHint = "";

    private UiLayoutConfig.DockId hoverResizeDock;
    private int hoverResizeMask;
    private UiLayoutConfig.DockId activeResizeDock;
    private int activeResizeMask;
    private int[] resizeStartRect;
    private int resizeStartMx;
    private int resizeStartMy;

    public DockLayoutManager() {
        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            this.targetRects.put(id, new int[]{0, 0, 0, 0});
            this.animRects.put(id, new int[]{0, 0, 0, 0});
        }
    }

    public boolean isInteracting() {
        return this.activeDragDock != null || this.activeResizeDock != null;
    }

    public boolean isHidden() {
        return this.hidden;
    }

    public boolean isCollapsed(UiLayoutConfig.DockId id) {
        return UiLayoutConfig.get().activePlacement(id).collapsed;
    }

    public void toggleCollapsed(UiLayoutConfig.DockId id) {
        UiLayoutConfig cfg = UiLayoutConfig.get();
        UiLayoutConfig.PanelPlacement p = cfg.activePlacement(id);
        p.collapsed = !p.collapsed;
        cfg.markModified();
        cfg.save();
    }

    /** Updates resolved target and smoothly interpolated panel rectangles for the current frame. */
    public void resolve(int screenW, int screenH, int topBarH, int footerH, int tileGap, boolean hidden) {
        this.screenW = Math.max(240, screenW);
        this.screenH = Math.max(160, screenH);
        this.topBarH = topBarH;
        this.footerH = footerH;
        this.tileGap = Math.max(0, tileGap);
        this.hidden = hidden;
        int gap = Math.max(2, this.tileGap);
        this.workX = this.tileGap;
        this.workY = this.topBarH + this.tileGap;
        this.workW = Math.max(120, this.screenW - this.tileGap * 2);
        this.workH = Math.max(80, this.screenH - this.topBarH - this.footerH - this.tileGap * 2);
        this.scaleFactor = UiThemeConfig.get().scaleFactor();

        Map<UiLayoutConfig.DockId, int[]> resolved = computeRects(
                UiLayoutConfig.get().active(),
                this.screenW, this.screenH, this.topBarH, this.footerH, gap, this.hidden, this.scaleFactor);

        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            int[] target = resolved.get(id);
            if (target == null) {
                target = new int[]{0, 0, 0, 0};
            }
            this.targetRects.put(id, target);
            int[] cur = this.animRects.get(id);
            if (id == this.activeDragDock) {
                cur[0] = this.dragX;
                cur[1] = this.dragY;
                cur[2] = this.dragW;
                cur[3] = this.dragH;
                continue;
            }
            if (id == this.activeResizeDock) {
                cur[0] = target[0];
                cur[1] = target[1];
                cur[2] = target[2];
                cur[3] = target[3];
                continue;
            }
            if (target[2] <= 0 || target[3] <= 0) {
                cur[0] = target[0];
                cur[1] = target[1];
                cur[2] = 0;
                cur[3] = 0;
                UiAnimator.reset("dock:" + id.name() + ":x");
                UiAnimator.reset("dock:" + id.name() + ":y");
                UiAnimator.reset("dock:" + id.name() + ":w");
                UiAnimator.reset("dock:" + id.name() + ":h");
            } else {
                String k = "dock:" + id.name();
                cur[0] = Math.round(UiAnimator.smooth(k + ":x", target[0], 20.0f, target[0]));
                cur[1] = Math.round(UiAnimator.smooth(k + ":y", target[1], 20.0f, target[1]));
                cur[2] = Math.round(UiAnimator.smooth(k + ":w", target[2], 20.0f, target[2]));
                cur[3] = Math.round(UiAnimator.smooth(k + ":h", target[3], 20.0f, target[3]));
            }
        }
    }

    /** Returns live screen rectangle {@code {x, y, w, h}} for a dock panel (zero width if hidden/collapsed). */
    public int[] rect(UiLayoutConfig.DockId id) {
        int[] r = this.animRects.get(id);
        return r != null ? r : new int[]{0, 0, 0, 0};
    }

    /** Computes exact static rectangles for any {@link UiLayoutConfig.LayoutSnapshot} (shared with mini-previews). */
    public static Map<UiLayoutConfig.DockId, int[]> computeRects(UiLayoutConfig.LayoutSnapshot snap,
            int screenW, int screenH, int topBarH, int footerH, int gap, boolean hidden, double scaleFactor) {
        Map<UiLayoutConfig.DockId, int[]> out = new EnumMap<>(UiLayoutConfig.DockId.class);
        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            out.put(id, new int[]{0, 0, 0, 0});
        }
        if (hidden || snap == null) {
            return out;
        }
        int pad = Math.max(0, gap == 2 ? 0 : gap);
        int workX = Math.max(2, pad);
        int workY = topBarH + Math.max(2, pad);
        int workW = Math.max(120, screenW - workX * 2);
        int workH = Math.max(80, screenH - workY - footerH - Math.max(2, pad));
        int sep = Math.max(2, gap);

        List<UiLayoutConfig.DockId> topList = new ArrayList<>();
        List<UiLayoutConfig.DockId> botList = new ArrayList<>();
        List<UiLayoutConfig.DockId> leftList = new ArrayList<>();
        List<UiLayoutConfig.DockId> rightList = new ArrayList<>();
        List<UiLayoutConfig.DockId> floatList = new ArrayList<>();

        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            UiLayoutConfig.PanelPlacement p = snap.get(id);
            if (p.collapsed) {
                continue;
            }
            switch (p.zone) {
                case TOP -> topList.add(id);
                case BOTTOM -> botList.add(id);
                case LEFT -> leftList.add(id);
                case RIGHT -> rightList.add(id);
                case FLOATING -> floatList.add(id);
            }
        }
        Comparator<UiLayoutConfig.DockId> byOrder = Comparator.comparingInt(id -> snap.get(id).order);
        topList.sort(byOrder);
        botList.sort(byOrder);
        leftList.sort(byOrder);
        rightList.sort(byOrder);

        int maxDockH = Math.max(MIN_STRIP_H, workH - 64);
        int topH = 0;
        if (!topList.isEmpty()) {
            double frac = 0;
            for (UiLayoutConfig.DockId id : topList) {
                frac = Math.max(frac, snap.get(id).heightFrac);
            }
            topH = clamp((int) Math.round(frac * workH), MIN_STRIP_H, maxDockH);
            layoutHorizontalStrip(topList, workX, workY, workW, topH, sep, out);
        }

        int botH = 0;
        if (!botList.isEmpty()) {
            double frac = 0;
            for (UiLayoutConfig.DockId id : botList) {
                frac = Math.max(frac, snap.get(id).heightFrac);
            }
            int availBotMax = Math.max(MIN_STRIP_H, workH - (topH > 0 ? topH + sep : 0) - 48);
            botH = clamp((int) Math.round(frac * workH), MIN_STRIP_H, availBotMax);
            int botY = workY + workH - botH;
            layoutHorizontalStrip(botList, workX, botY, workW, botH, sep, out);
        }

        int sideY = workY + (topH > 0 ? topH + sep : 0);
        int sideH = Math.max(MIN_H, workH - (topH > 0 ? topH + sep : 0) - (botH > 0 ? botH + sep : 0));

        int leftW = 0;
        if (!leftList.isEmpty()) {
            double frac = 0;
            for (UiLayoutConfig.DockId id : leftList) {
                frac = Math.max(frac, snap.get(id).widthFrac);
            }
            leftW = clamp((int) Math.round(frac * workW), MIN_W, Math.max(MIN_W, workW - 90));
            layoutVerticalStrip(leftList, snap, workX, sideY, leftW, sideH, sep, out);
        }

        if (!rightList.isEmpty()) {
            double frac = 0;
            for (UiLayoutConfig.DockId id : rightList) {
                frac = Math.max(frac, snap.get(id).widthFrac);
            }
            int maxRight = Math.max(MIN_W, workW - (leftW > 0 ? leftW + sep : 0) - 60);
            int rightW = clamp((int) Math.round(frac * workW), MIN_W, maxRight);
            int rightX = workX + workW - rightW;
            layoutVerticalStrip(rightList, snap, rightX, sideY, rightW, sideH, sep, out);
        }

        for (UiLayoutConfig.DockId id : floatList) {
            UiLayoutConfig.PanelPlacement p = snap.get(id);
            int fw = clamp((int) Math.round(p.widthFrac * workW), MIN_W, Math.max(MIN_W, workW - 8));
            int fh = clamp((int) Math.round(p.heightFrac * workH), MIN_H, Math.max(MIN_H, workH - 8));
            double axPx = workX + p.anchor.ax * workW;
            double ayPx = workY + p.anchor.ay * workH;
            int fx = (int) Math.round(axPx + p.relOffsetX * workW - p.anchor.ax * fw);
            int fy = (int) Math.round(ayPx + p.relOffsetY * workH - p.anchor.ay * fh);
            fx = clamp(fx, workX, workX + workW - fw);
            fy = clamp(fy, workY, workY + workH - fh);
            out.put(id, new int[]{fx, fy, fw, fh});
        }
        return out;
    }

    private static void layoutHorizontalStrip(List<UiLayoutConfig.DockId> list, int x, int y, int w, int h,
            int sep, Map<UiLayoutConfig.DockId, int[]> out) {
        int n = list.size();
        int avail = Math.max(MIN_W, w - sep * (n - 1));
        int cx = x;
        for (int i = 0; i < n; i++) {
            int cw = (i == n - 1) ? (x + w - cx) : (avail / n);
            out.put(list.get(i), new int[]{cx, y, Math.max(MIN_W, cw), h});
            cx += cw + sep;
        }
    }

    private static void layoutVerticalStrip(List<UiLayoutConfig.DockId> list, UiLayoutConfig.LayoutSnapshot snap,
            int x, int y, int w, int h, int sep, Map<UiLayoutConfig.DockId, int[]> out) {
        int n = list.size();
        if (n == 1) {
            out.put(list.get(0), new int[]{x, y, w, h});
            return;
        }
        int avail = Math.max(MIN_H * n, h - sep * (n - 1));
        double sum = 0;
        for (UiLayoutConfig.DockId id : list) {
            sum += Math.max(0.15, snap.get(id).heightFrac);
        }
        int cy = y;
        for (int i = 0; i < n; i++) {
            UiLayoutConfig.DockId id = list.get(i);
            int ch = (i == n - 1) ? (y + h - cy)
                    : Math.max(MIN_H, (int) Math.round(avail * (Math.max(0.15, snap.get(id).heightFrac) / sum)));
            out.put(id, new int[]{x, cy, w, Math.max(MIN_H, ch)});
            cy += ch + sep;
        }
    }

    /** Returns center unobstructed 3D viewport rectangle {@code {x, y, w, h}}. */
    public int[] viewportRect() {
        int vx0 = this.workX;
        int vy0 = this.workY;
        int vx1 = this.workX + this.workW;
        int vy1 = this.workY + this.workH;
        if (this.hidden) {
            return new int[]{0, this.topBarH, this.screenW, Math.max(40, this.screenH - this.topBarH)};
        }
        UiLayoutConfig.LayoutSnapshot snap = UiLayoutConfig.get().active();
        int gap = Math.max(2, this.tileGap);
        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            int[] r = rect(id);
            if (r[2] <= 0 || r[3] <= 0) {
                continue;
            }
            UiLayoutConfig.DockZone z = snap.get(id).zone;
            switch (z) {
                case LEFT -> vx0 = Math.max(vx0, r[0] + r[2] + gap);
                case RIGHT -> vx1 = Math.min(vx1, r[0] - gap);
                case TOP -> vy0 = Math.max(vy0, r[1] + r[3] + gap);
                case BOTTOM -> vy1 = Math.min(vy1, r[1] - gap);
                case FLOATING -> {
                }
            }
        }
        int vw = Math.max(40, vx1 - vx0);
        int vh = Math.max(40, vy1 - vy0);
        return new int[]{vx0, vy0, vw, vh};
    }

    /** True if {@code (mx, my)} lies inside top bar, action footer, or any visible dock panel. */
    public boolean isPointInViewport(double mx, double my) {
        if (my < this.topBarH) {
            return false;
        }
        if (!this.hidden && my >= this.screenH - this.footerH) {
            return false;
        }
        if (!this.hidden) {
            for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
                int[] r = rect(id);
                if (r[2] > 0 && r[3] > 0 && mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean contains(UiLayoutConfig.DockId id, double mx, double my) {
        int[] r = rect(id);
        return r[2] > 0 && r[3] > 0 && mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    public void updateHover(double mx, double my) {
        if (this.hidden || this.activeDragDock != null || this.activeResizeDock != null) {
            return;
        }
        this.hoverResizeDock = null;
        this.hoverResizeMask = 0;
        UiLayoutConfig.DockId[] order = orderedForHitTest();
        for (int i = order.length - 1; i >= 0; i--) {
            UiLayoutConfig.DockId id = order[i];
            int mask = hitResizeMask(id, mx, my);
            if (mask != 0) {
                this.hoverResizeDock = id;
                this.hoverResizeMask = mask;
                return;
            }
            if (contains(id, mx, my)) {
                return;
            }
        }
    }

    private UiLayoutConfig.DockId[] orderedForHitTest() {
        // Floating panels sit visually above docked panels.
        List<UiLayoutConfig.DockId> list = new ArrayList<>();
        UiLayoutConfig.LayoutSnapshot snap = UiLayoutConfig.get().active();
        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            if (snap.get(id).zone != UiLayoutConfig.DockZone.FLOATING) {
                list.add(id);
            }
        }
        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            if (snap.get(id).zone == UiLayoutConfig.DockZone.FLOATING) {
                list.add(id);
            }
        }
        return list.toArray(new UiLayoutConfig.DockId[0]);
    }

    private int hitResizeMask(UiLayoutConfig.DockId id, double mx, double my) {
        int[] r = rect(id);
        if (r[2] <= 0 || r[3] <= 0) {
            return 0;
        }
        int x = r[0];
        int y = r[1];
        int w = r[2];
        int h = r[3];
        if (mx < x - 3 || mx > x + w + 3 || my < y - 3 || my > y + h + 3) {
            return 0;
        }
        UiLayoutConfig.DockZone zone = UiLayoutConfig.get().activePlacement(id).zone;
        boolean onW = Math.abs(mx - x) <= 4;
        boolean onE = Math.abs(mx - (x + w)) <= 4;
        boolean onN = Math.abs(my - y) <= 4;
        boolean onS = Math.abs(my - (y + h)) <= 4;
        int mask = 0;
        if (onW) mask |= EDGE_W;
        if (onE) mask |= EDGE_E;
        if (onN) mask |= EDGE_N;
        if (onS) mask |= EDGE_S;
        if (mask == 0) {
            return 0;
        }
        // Restrict docked panels to exposed interior edges (all 8 edges allowed when floating).
        int allowed = switch (zone) {
            case LEFT -> EDGE_E | EDGE_S;
            case RIGHT -> EDGE_W | EDGE_S;
            case BOTTOM -> EDGE_N | EDGE_E | EDGE_W;
            case TOP -> EDGE_S | EDGE_E | EDGE_W;
            case FLOATING -> EDGE_W | EDGE_E | EDGE_N | EDGE_S;
        };
        // Only allow perpendicular split resize when edge is inside workspace.
        if (zone == UiLayoutConfig.DockZone.LEFT || zone == UiLayoutConfig.DockZone.RIGHT) {
            if (y + h >= this.workY + this.workH - 4) {
                allowed &= ~EDGE_S;
            }
        }
        if (zone == UiLayoutConfig.DockZone.BOTTOM || zone == UiLayoutConfig.DockZone.TOP) {
            if (x <= this.workX + 4) allowed &= ~EDGE_W;
            if (x + w >= this.workX + this.workW - 4) allowed &= ~EDGE_E;
        }
        return mask & allowed;
    }

    /** Handles mouse down on panel resize borders or panel headers. Returns true if consumed. */
    public boolean mouseClicked(double mx, double my, int button, boolean headerControlHit) {
        if (this.hidden || button != 0) {
            return false;
        }
        UiLayoutConfig.DockId[] order = orderedForHitTest();
        for (int i = order.length - 1; i >= 0; i--) {
            UiLayoutConfig.DockId id = order[i];
            int[] r = rect(id);
            if (r[2] <= 0 || r[3] <= 0) {
                continue;
            }
            int mask = hitResizeMask(id, mx, my);
            if (mask != 0 && !headerControlHit) {
                this.activeResizeDock = id;
                this.activeResizeMask = mask;
                this.resizeStartRect = new int[]{r[0], r[1], r[2], r[3]};
                this.resizeStartMx = (int) Math.round(mx);
                this.resizeStartMy = (int) Math.round(my);
                return true;
            }
            if (!headerControlHit
                    && mx >= r[0] && mx < r[0] + r[2]
                    && my >= r[1] && my < r[1] + HEADER_H + 1) {
                this.pendingDragDock = id;
                this.pressX = (int) Math.round(mx);
                this.pressY = (int) Math.round(my);
                this.dragOffX = this.pressX - r[0];
                this.dragOffY = this.pressY - r[1];
                return true;
            }
            if (contains(id, mx, my)) {
                return false;
            }
        }
        return false;
    }

    public boolean mouseDragged(double mx, double my, boolean ctrlDown) {
        int imx = (int) Math.round(mx);
        int imy = (int) Math.round(my);
        if (this.activeResizeDock != null) {
            applyResizeDrag(imx, imy, ctrlDown);
            return true;
        }
        if (this.pendingDragDock != null) {
            if (Math.hypot(imx - this.pressX, imy - this.pressY) >= DRAG_THRESHOLD) {
                this.activeDragDock = this.pendingDragDock;
                this.pendingDragDock = null;
                int[] r = rect(this.activeDragDock);
                this.dragW = Math.max(MIN_W, r[2]);
                this.dragH = Math.max(MIN_H, r[3]);
                // Normalize oversized strip dimensions when tearing a docked bar into floating drag
                if (this.dragW > Math.round(this.workW * 0.62)) {
                    this.dragW = Math.max(MIN_W, (int) Math.round(this.workW * 0.44));
                    this.dragOffX = Math.min(this.dragOffX, this.dragW / 2);
                }
                if (this.dragH > Math.round(this.workH * 0.65)) {
                    this.dragH = Math.max(MIN_H, (int) Math.round(this.workH * 0.45));
                }
                UiAnimator.reset("ghost:x");
                UiAnimator.reset("ghost:y");
                UiAnimator.reset("ghost:w");
                UiAnimator.reset("ghost:h");
            } else {
                return true;
            }
        }
        if (this.activeDragDock != null) {
            applyPanelDrag(imx, imy, ctrlDown);
            return true;
        }
        return false;
    }

    public boolean mouseReleased(boolean ctrlDown) {
        this.pendingDragDock = null;
        if (this.activeResizeDock != null) {
            this.activeResizeDock = null;
            this.activeResizeMask = 0;
            this.snapGuideX = Integer.MIN_VALUE;
            this.snapGuideY = Integer.MIN_VALUE;
            UiLayoutConfig.get().markModified();
            UiLayoutConfig.get().save();
            return true;
        }
        if (this.activeDragDock != null) {
            commitDragPlacement();
            this.activeDragDock = null;
            this.ghostRect = null;
            this.snapGuideX = Integer.MIN_VALUE;
            this.snapGuideY = Integer.MIN_VALUE;
            this.snapHint = "";
            return true;
        }
        return false;
    }

    private void applyResizeDrag(int mx, int my, boolean ctrlDown) {
        UiLayoutConfig cfg = UiLayoutConfig.get();
        UiLayoutConfig.PanelPlacement p = cfg.activePlacement(this.activeResizeDock);
        int dx = mx - this.resizeStartMx;
        int dy = my - this.resizeStartMy;
        int nx = this.resizeStartRect[0];
        int ny = this.resizeStartRect[1];
        int nr = nx + this.resizeStartRect[2];
        int nb = ny + this.resizeStartRect[3];

        boolean snap = cfg.isSnapEnabled() && !ctrlDown;
        this.snapGuideX = Integer.MIN_VALUE;
        this.snapGuideY = Integer.MIN_VALUE;

        if ((this.activeResizeMask & EDGE_W) != 0) {
            nx = clamp(this.resizeStartRect[0] + dx, this.workX, nr - MIN_W);
            if (snap) {
                int[] sx = snapScalar(nx, otherVerticalEdges(this.activeResizeDock));
                if (sx[1] != Integer.MIN_VALUE && nr - sx[0] >= MIN_W) {
                    nx = sx[0];
                    this.snapGuideX = sx[1];
                }
            }
        }
        if ((this.activeResizeMask & EDGE_E) != 0) {
            nr = clamp(this.resizeStartRect[0] + this.resizeStartRect[2] + dx, nx + MIN_W, this.workX + this.workW);
            if (snap) {
                int[] sx = snapScalar(nr, otherVerticalEdges(this.activeResizeDock));
                if (sx[1] != Integer.MIN_VALUE && sx[0] - nx >= MIN_W) {
                    nr = sx[0];
                    this.snapGuideX = sx[1];
                }
            }
        }
        int effMinH = (p.zone == UiLayoutConfig.DockZone.TOP || p.zone == UiLayoutConfig.DockZone.BOTTOM)
                ? MIN_STRIP_H : MIN_H;
        if ((this.activeResizeMask & EDGE_N) != 0) {
            ny = clamp(this.resizeStartRect[1] + dy, this.workY, nb - effMinH);
            if (snap) {
                int[] sy = snapScalar(ny, otherHorizontalEdges(this.activeResizeDock));
                if (sy[1] != Integer.MIN_VALUE && nb - sy[0] >= effMinH) {
                    ny = sy[0];
                    this.snapGuideY = sy[1];
                }
            }
        }
        if ((this.activeResizeMask & EDGE_S) != 0) {
            nb = clamp(this.resizeStartRect[1] + this.resizeStartRect[3] + dy, ny + effMinH, this.workY + this.workH);
            if (snap) {
                int[] sy = snapScalar(nb, otherHorizontalEdges(this.activeResizeDock));
                if (sy[1] != Integer.MIN_VALUE && sy[0] - ny >= effMinH) {
                    nb = sy[0];
                    this.snapGuideY = sy[1];
                }
            }
        }

        int nw = Math.max(MIN_W, nr - nx);
        int nh = Math.max(effMinH, nb - ny);
        p.widthFrac = (double) nw / Math.max(1, this.workW);
        p.heightFrac = (double) nh / Math.max(1, this.workH);
        if (p.zone == UiLayoutConfig.DockZone.FLOATING) {
            updateFloatingOffsetsForAnchor(p, nx, ny, nw, nh);
        }
        p.clamp();
    }

    private void applyPanelDrag(int mx, int my, boolean ctrlDown) {
        UiLayoutConfig cfg = UiLayoutConfig.get();
        boolean snap = cfg.isSnapEnabled() && !ctrlDown;
        int rawX = clamp(mx - this.dragOffX, this.workX, this.workX + this.workW - this.dragW);
        int rawY = clamp(my - this.dragOffY, this.workY, this.workY + this.workH - this.dragH);
        this.dragX = rawX;
        this.dragY = rawY;
        this.snapGuideX = Integer.MIN_VALUE;
        this.snapGuideY = Integer.MIN_VALUE;

        if (snap) {
            int edgeX = Math.max(24, (int) Math.round(this.workW * 0.085));
            int edgeY = Math.max(20, (int) Math.round(this.workH * 0.095));
            if (mx <= this.workX + edgeX) {
                this.dropZone = UiLayoutConfig.DockZone.LEFT;
                this.dropOrder = 0;
                this.dropAnchor = UiLayoutConfig.AnchorPoint.MID_LEFT;
                int gw = clamp((int) Math.round(cfg.activePlacement(this.activeDragDock).widthFrac * this.workW), MIN_W, this.workW / 2);
                this.ghostRect = new int[]{this.workX, this.workY, gw, this.workH};
                this.snapHint = "推荐停靠: 左侧停靠";
                return;
            }
            if (mx >= this.workX + this.workW - edgeX) {
                this.dropZone = UiLayoutConfig.DockZone.RIGHT;
                this.dropOrder = 1;
                this.dropAnchor = UiLayoutConfig.AnchorPoint.MID_RIGHT;
                int gw = clamp((int) Math.round(cfg.activePlacement(this.activeDragDock).widthFrac * this.workW), MIN_W, this.workW / 2);
                this.ghostRect = new int[]{this.workX + this.workW - gw, this.workY, gw, this.workH};
                this.snapHint = "推荐停靠: 右侧停靠";
                return;
            }
            if (my <= this.workY + edgeY) {
                this.dropZone = UiLayoutConfig.DockZone.TOP;
                this.dropOrder = 0;
                this.dropAnchor = UiLayoutConfig.AnchorPoint.TOP_CENTER;
                int gh = clamp((int) Math.round(cfg.activePlacement(this.activeDragDock).heightFrac * this.workH), MIN_H, this.workH / 2);
                this.ghostRect = new int[]{this.workX, this.workY, this.workW, gh};
                this.snapHint = "推荐停靠: 顶部停靠";
                return;
            }
            if (my >= this.workY + this.workH - edgeY) {
                this.dropZone = UiLayoutConfig.DockZone.BOTTOM;
                this.dropOrder = 2;
                this.dropAnchor = UiLayoutConfig.AnchorPoint.BOTTOM_CENTER;
                int gh = clamp((int) Math.round(cfg.activePlacement(this.activeDragDock).heightFrac * this.workH), MIN_H, this.workH / 2);
                this.ghostRect = new int[]{this.workX, this.workY + this.workH - gh, this.workW, gh};
                this.snapHint = "推荐停靠: 底部停靠";
                return;
            }

            // VS Code style split-stack onto an existing docked panel
            UiLayoutConfig.LayoutSnapshot activeSnap = cfg.active();
            for (UiLayoutConfig.DockId other : UiLayoutConfig.DockId.values()) {
                if (other == this.activeDragDock) {
                    continue;
                }
                UiLayoutConfig.PanelPlacement op = activeSnap.get(other);
                if (op.collapsed || op.zone == UiLayoutConfig.DockZone.FLOATING) {
                    continue;
                }
                int[] or = rect(other);
                if (or[2] > 0 && or[3] > 0 && mx >= or[0] && mx < or[0] + or[2] && my >= or[1] && my < or[1] + or[3]) {
                    boolean firstHalf = (op.zone == UiLayoutConfig.DockZone.LEFT || op.zone == UiLayoutConfig.DockZone.RIGHT)
                            ? (my < or[1] + or[3] / 2)
                            : (mx < or[0] + or[2] / 2);
                    this.dropZone = op.zone;
                    this.dropOrder = firstHalf ? Math.max(-5, op.order - 1) : (op.order + 1);
                    this.dropAnchor = op.anchor;
                    if (op.zone == UiLayoutConfig.DockZone.LEFT || op.zone == UiLayoutConfig.DockZone.RIGHT) {
                        int sh = Math.max(MIN_H, or[3] / 2);
                        int sy = firstHalf ? or[1] : (or[1] + or[3] - sh);
                        this.ghostRect = new int[]{or[0], sy, or[2], sh};
                    } else {
                        int sw = Math.max(MIN_W, or[2] / 2);
                        int sx = firstHalf ? or[0] : (or[0] + or[2] - sw);
                        this.ghostRect = new int[]{sx, or[1], sw, or[3]};
                    }
                    this.snapHint = "推荐分栏停靠: " + op.zone.zh;
                    return;
                }
            }
        }

        // Floating with 9-anchor & sibling magnetic snap
        this.dropZone = UiLayoutConfig.DockZone.FLOATING;
        int fx = rawX;
        int fy = rawY;
        if (snap) {
            int[] sx = findBestSnapX(rawX, this.dragW, this.activeDragDock);
            int[] sy = findBestSnapY(rawY, this.dragH, this.activeDragDock);
            fx = clamp(sx[0], this.workX, this.workX + this.workW - this.dragW);
            fy = clamp(sy[0], this.workY, this.workY + this.workH - this.dragH);
            this.snapGuideX = sx[1];
            this.snapGuideY = sy[1];
        }
        this.dragX = fx;
        this.dragY = fy;
        this.dropAnchor = nearestAnchor(fx, fy, this.dragW, this.dragH);
        this.ghostRect = new int[]{fx, fy, this.dragW, this.dragH};
        String snapNote = (this.snapGuideX != Integer.MIN_VALUE || this.snapGuideY != Integer.MIN_VALUE) ? " · 已吸附" : "";
        this.snapHint = "浮动 · 锚点: " + this.dropAnchor.zh + snapNote;
    }

    private void commitDragPlacement() {
        UiLayoutConfig cfg = UiLayoutConfig.get();
        UiLayoutConfig.PanelPlacement p = cfg.activePlacement(this.activeDragDock);
        p.zone = this.dropZone;
        p.order = this.dropOrder;
        p.widthFrac = Math.max(0.10, Math.min(0.85, (double) this.dragW / Math.max(1, this.workW)));
        p.heightFrac = Math.max(0.10, Math.min(0.85, (double) this.dragH / Math.max(1, this.workH)));
        if (this.dropZone == UiLayoutConfig.DockZone.FLOATING) {
            UiLayoutConfig.AnchorPoint anchor = nearestAnchor(this.dragX, this.dragY, this.dragW, this.dragH);
            p.anchor = anchor;
            updateFloatingOffsetsForAnchor(p, this.dragX, this.dragY, this.dragW, this.dragH);
        } else {
            p.anchor = this.dropAnchor;
            p.relOffsetX = 0.0;
            p.relOffsetY = 0.0;
        }
        p.clamp();
        cfg.markModified();
        cfg.save();
    }

    private void updateFloatingOffsetsForAnchor(UiLayoutConfig.PanelPlacement p, int px, int py, int pw, int ph) {
        double screenAx = this.workX + p.anchor.ax * this.workW;
        double screenAy = this.workY + p.anchor.ay * this.workH;
        double panelAx = px + p.anchor.ax * pw;
        double panelAy = py + p.anchor.ay * ph;
        p.relOffsetX = (panelAx - screenAx) / Math.max(1, this.workW);
        p.relOffsetY = (panelAy - screenAy) / Math.max(1, this.workH);
    }

    private UiLayoutConfig.AnchorPoint nearestAnchor(int px, int py, int pw, int ph) {
        UiLayoutConfig.AnchorPoint best = UiLayoutConfig.AnchorPoint.TOP_LEFT;
        double bestDist = Double.MAX_VALUE;
        for (UiLayoutConfig.AnchorPoint a : UiLayoutConfig.AnchorPoint.values()) {
            double sx = this.workX + a.ax * this.workW;
            double sy = this.workY + a.ay * this.workH;
            double ax = px + a.ax * pw;
            double ay = py + a.ay * ph;
            double d = Math.hypot(ax - sx, ay - sy);
            if (d < bestDist) {
                bestDist = d;
                best = a;
            }
        }
        return best;
    }

    private List<Integer> otherVerticalEdges(UiLayoutConfig.DockId skip) {
        List<Integer> list = new ArrayList<>();
        list.add(this.workX);
        list.add(this.workX + this.workW);
        list.add(this.workX + this.workW / 2);
        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            if (id == skip) continue;
            int[] r = rect(id);
            if (r[2] > 0) {
                list.add(r[0]);
                list.add(r[0] + r[2]);
            }
        }
        return list;
    }

    private List<Integer> otherHorizontalEdges(UiLayoutConfig.DockId skip) {
        List<Integer> list = new ArrayList<>();
        list.add(this.workY);
        list.add(this.workY + this.workH);
        list.add(this.workY + this.workH / 2);
        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            if (id == skip) continue;
            int[] r = rect(id);
            if (r[3] > 0) {
                list.add(r[1]);
                list.add(r[1] + r[3]);
            }
        }
        return list;
    }

    private int[] snapScalar(int val, List<Integer> targets) {
        int bestVal = val;
        int bestGuide = Integer.MIN_VALUE;
        int bestDist = SNAP_DIST + 1;
        for (int t : targets) {
            int d = Math.abs(val - t);
            if (d < bestDist) {
                bestDist = d;
                bestVal = t;
                bestGuide = t;
            }
        }
        return new int[]{bestVal, bestGuide};
    }

    private int[] findBestSnapX(int rawX, int w, UiLayoutConfig.DockId skip) {
        int gap = Math.max(2, this.tileGap);
        int bestX = rawX;
        int guide = Integer.MIN_VALUE;
        int bestDist = SNAP_DIST + 1;

        List<int[]> candidates = new ArrayList<>(); // {targetX, guideLineX}
        candidates.add(new int[]{this.workX, this.workX});
        candidates.add(new int[]{this.workX + this.workW - w, this.workX + this.workW});
        candidates.add(new int[]{this.workX + (this.workW - w) / 2, this.workX + this.workW / 2});
        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            if (id == skip) continue;
            int[] r = rect(id);
            if (r[2] <= 0) continue;
            candidates.add(new int[]{r[0], r[0]});
            candidates.add(new int[]{r[0] + r[2] - w, r[0] + r[2]});
            candidates.add(new int[]{r[0] + r[2] + gap, r[0] + r[2]});
            candidates.add(new int[]{r[0] - w - gap, r[0]});
        }
        for (int[] c : candidates) {
            int d = Math.abs(rawX - c[0]);
            if (d < bestDist) {
                bestDist = d;
                bestX = c[0];
                guide = c[1];
            }
        }
        return new int[]{bestX, guide};
    }

    private int[] findBestSnapY(int rawY, int h, UiLayoutConfig.DockId skip) {
        int gap = Math.max(2, this.tileGap);
        int bestY = rawY;
        int guide = Integer.MIN_VALUE;
        int bestDist = SNAP_DIST + 1;

        List<int[]> candidates = new ArrayList<>();
        candidates.add(new int[]{this.workY, this.workY});
        candidates.add(new int[]{this.workY + this.workH - h, this.workY + this.workH});
        candidates.add(new int[]{this.workY + (this.workH - h) / 2, this.workY + this.workH / 2});
        for (UiLayoutConfig.DockId id : UiLayoutConfig.DockId.values()) {
            if (id == skip) continue;
            int[] r = rect(id);
            if (r[3] <= 0) continue;
            candidates.add(new int[]{r[1], r[1]});
            candidates.add(new int[]{r[1] + r[3] - h, r[1] + r[3]});
            candidates.add(new int[]{r[1] + r[3] + gap, r[1] + r[3]});
            candidates.add(new int[]{r[1] - h - gap, r[1]});
        }
        for (int[] c : candidates) {
            int d = Math.abs(rawY - c[0]);
            if (d < bestDist) {
                bestDist = d;
                bestY = c[0];
                guide = c[1];
            }
        }
        return new int[]{bestY, guide};
    }

    /** Renders active drag ghost drop zones, snap guide lines, 9-anchor pin, and resize edge affordances. */
    public void renderOverlay(GuiGraphicsExtractor g, Font font) {
        if (this.hidden) {
            return;
        }
        UiThemeConfig cfg = Ui.theme();

        // Subtle edge/corner resize indicator on hovered or actively resized panel
        UiLayoutConfig.DockId rDock = this.activeResizeDock != null ? this.activeResizeDock : this.hoverResizeDock;
        int rMask = this.activeResizeDock != null ? this.activeResizeMask : this.hoverResizeMask;
        if (rDock != null && rMask != 0 && this.activeDragDock == null) {
            int[] r = rect(rDock);
            if (r[2] > 0 && r[3] > 0) {
                int col = this.activeResizeDock != null ? cfg.accent2() : UiAnimator.withAlpha(cfg.accent2(), 0.78f);
                if ((rMask & EDGE_W) != 0) g.fill(r[0] - 1, r[1] + 2, r[0] + 1, r[1] + r[3] - 2, col);
                if ((rMask & EDGE_E) != 0) g.fill(r[0] + r[2] - 1, r[1] + 2, r[0] + r[2] + 1, r[1] + r[3] - 2, col);
                if ((rMask & EDGE_N) != 0) g.fill(r[0] + 2, r[1] - 1, r[0] + r[2] - 2, r[1] + 1, col);
                if ((rMask & EDGE_S) != 0) g.fill(r[0] + 2, r[1] + r[3] - 1, r[0] + r[2] - 2, r[1] + r[3] + 1, col);
            }
        }

        // VS Code-style edge drop hints, animated ghost preview, snap guide lines & anchor badge during drag
        if (this.activeDragDock != null && this.ghostRect != null) {
            int railCol = 0x26000000 | (cfg.current().primaryRgb & 0xFFFFFF);
            int railBorder = 0x55000000 | (cfg.current().secondaryRgb & 0xFFFFFF);
            int ew = Math.max(20, this.workW / 14);
            int eh = Math.max(16, this.workH / 12);
            Ui.roundedFrame(g, this.workX, this.workY + eh, ew, Math.max(12, this.workH - eh * 2), 3, railCol, railBorder);
            Ui.roundedFrame(g, this.workX + this.workW - ew, this.workY + eh, ew, Math.max(12, this.workH - eh * 2), 3, railCol, railBorder);
            Ui.roundedFrame(g, this.workX + ew + 4, this.workY, Math.max(16, this.workW - ew * 2 - 8), eh, 3, railCol, railBorder);
            Ui.roundedFrame(g, this.workX + ew + 4, this.workY + this.workH - eh, Math.max(16, this.workW - ew * 2 - 8), eh, 3, railCol, railBorder);

            int gx = Math.round(UiAnimator.smooth("ghost:x", this.ghostRect[0], 26.0f, this.ghostRect[0]));
            int gy = Math.round(UiAnimator.smooth("ghost:y", this.ghostRect[1], 26.0f, this.ghostRect[1]));
            int gw = Math.round(UiAnimator.smooth("ghost:w", this.ghostRect[2], 26.0f, this.ghostRect[2]));
            int gh = Math.round(UiAnimator.smooth("ghost:h", this.ghostRect[3], 26.0f, this.ghostRect[3]));
            int ghostFill = 0x44000000 | (cfg.current().primaryRgb & 0xFFFFFF);
            Ui.roundedFrame(g, gx, gy, gw, gh, cfg.panelRadius(), ghostFill, cfg.accent2());

            if (this.snapGuideX != Integer.MIN_VALUE) {
                g.fill(this.snapGuideX, this.workY, this.snapGuideX + 1, this.workY + this.workH, cfg.accent2());
            }
            if (this.snapGuideY != Integer.MIN_VALUE) {
                g.fill(this.workX, this.snapGuideY, this.workX + this.workW, this.snapGuideY + 1, cfg.accent2());
            }

            // 9-point anchor dot
            int apx = (int) Math.round(this.workX + this.dropAnchor.ax * (this.workW - 1));
            int apy = (int) Math.round(this.workY + this.dropAnchor.ay * (this.workH - 1));
            Ui.roundedFrame(g, apx - 3, apy - 3, 7, 7, 2, cfg.warn(), 0xFFFFFFFF);

            if (!this.snapHint.isEmpty()) {
                int bw = Ui.textWidth(font, this.snapHint) + 10;
                int bx = clamp(this.dragX + 6, this.workX, this.workX + this.workW - bw);
                int by = clamp(this.dragY - 15, this.workY, this.workY + this.workH - 13);
                Ui.roundedFrame(g, bx, by, bw, 13, cfg.controlRadius(13), cfg.panelBgElevated(), cfg.accent2());
                Ui.text(g, font, this.snapHint, bx + 5, by + Math.max(1, (13 - Ui.lineHeight(font)) / 2), 0xFFFFFFFF);
            }
        } else if (this.activeResizeDock != null && (this.snapGuideX != Integer.MIN_VALUE || this.snapGuideY != Integer.MIN_VALUE)) {
            if (this.snapGuideX != Integer.MIN_VALUE) {
                g.fill(this.snapGuideX, this.workY, this.snapGuideX + 1, this.workY + this.workH, cfg.accent2());
            }
            if (this.snapGuideY != Integer.MIN_VALUE) {
                g.fill(this.workX, this.snapGuideY, this.workX + this.workW, this.snapGuideY + 1, cfg.accent2());
            }
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
