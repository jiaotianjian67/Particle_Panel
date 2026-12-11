// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Draggable and 8-direction resizable floating modal window frame (used for the enlarged
 * preset galleries). Uses monotonic exponential lag without spring-back bounce.
 */
public final class ModalWindowFrame {
    private static final int MIN_W = 280;
    private static final int MIN_H = 180;
    private static final int HEADER_H = 14;

    private final String animKey;
    private boolean initialized;
    private int screenW = 854;
    private int screenH = 480;

    private float tx, ty, tw, th;
    private float ax, ay, aw, ah;

    private int hoverMask;
    private boolean draggingMove;
    private int dragOffX;
    private int dragOffY;

    private int resizeMask;
    private float startX, startY, startW, startH;
    private int startMx, startMy;

    public ModalWindowFrame(String animKey) {
        this.animKey = animKey;
    }

    public void resetDefault() {
        this.initialized = false;
        this.draggingMove = false;
        this.resizeMask = 0;
        this.hoverMask = 0;
        UiAnimator.reset("mw:" + this.animKey + ":x");
        UiAnimator.reset("mw:" + this.animKey + ":y");
        UiAnimator.reset("mw:" + this.animKey + ":w");
        UiAnimator.reset("mw:" + this.animKey + ":h");
    }

    /** Resolves and smoothly interpolates current window bounds {@code {x, y, w, h}}. */
    public int[] resolve(int screenW, int screenH) {
        this.screenW = Math.max(320, screenW);
        this.screenH = Math.max(200, screenH);
        int maxW = Math.max(MIN_W, this.screenW - 14);
        int maxH = Math.max(MIN_H, this.screenH - 14);

        if (!this.initialized) {
            int ideal4W = 4 * 128 + 3 * 5 + 14 + Ui.SCROLLBAR_THICKNESS;
            this.tw = Math.min(maxW, Math.max(Math.min(440, maxW), ideal4W));
            this.th = Math.min(maxH, Math.max(Math.min(256, maxH), Math.round(this.screenH * 0.84f)));
            this.tx = Math.round((this.screenW - this.tw) * 0.5f);
            this.ty = Math.round((this.screenH - this.th) * 0.5f);
            this.ax = this.tx;
            this.ay = this.ty;
            this.aw = this.tw;
            this.ah = this.th;
            this.initialized = true;
            UiAnimator.reset("mw:" + this.animKey + ":x");
            UiAnimator.reset("mw:" + this.animKey + ":y");
            UiAnimator.reset("mw:" + this.animKey + ":w");
            UiAnimator.reset("mw:" + this.animKey + ":h");
        } else {
            this.tw = Math.max(MIN_W, Math.min(maxW, this.tw));
            this.th = Math.max(MIN_H, Math.min(maxH, this.th));
            this.tx = Math.max(6, Math.min(this.screenW - this.tw - 6, this.tx));
            this.ty = Math.max(6, Math.min(this.screenH - this.th - 6, this.ty));
        }

        float speed = this.draggingMove ? 26.0f : (this.resizeMask != 0 ? 16.0f : 18.0f);
        this.ax = UiAnimator.smooth("mw:" + this.animKey + ":x", this.tx, speed, this.tx);
        this.ay = UiAnimator.smooth("mw:" + this.animKey + ":y", this.ty, speed, this.ty);
        this.aw = UiAnimator.smooth("mw:" + this.animKey + ":w", this.tw, speed, this.tw);
        this.ah = UiAnimator.smooth("mw:" + this.animKey + ":h", this.th, speed, this.th);
        return bounds();
    }

    public int[] bounds() {
        return new int[]{
                Math.round(this.ax),
                Math.round(this.ay),
                Math.round(this.aw),
                Math.round(this.ah)
        };
    }

    public boolean isInteracting() {
        return this.draggingMove || this.resizeMask != 0;
    }

    public boolean contains(double mx, double my) {
        int[] b = bounds();
        return mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3];
    }

    public void updateHover(double mx, double my) {
        if (this.draggingMove || this.resizeMask != 0) {
            return;
        }
        this.hoverMask = hitResizeMask(mx, my);
    }

    public boolean mouseClicked(double mx, double my, int button, boolean closeBtnHit) {
        if (button != 0) {
            return false;
        }
        int mask = hitResizeMask(mx, my);
        if (mask != 0 && !closeBtnHit) {
            this.resizeMask = mask;
            this.startX = this.tx;
            this.startY = this.ty;
            this.startW = this.tw;
            this.startH = this.th;
            this.startMx = (int) Math.round(mx);
            this.startMy = (int) Math.round(my);
            return true;
        }
        int[] b = bounds();
        if (!closeBtnHit && mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + HEADER_H + 2) {
            this.draggingMove = true;
            this.dragOffX = (int) Math.round(mx) - Math.round(this.tx);
            this.dragOffY = (int) Math.round(my) - Math.round(this.ty);
            return true;
        }
        return false;
    }

    public boolean mouseDragged(double mx, double my) {
        int imx = (int) Math.round(mx);
        int imy = (int) Math.round(my);
        if (this.draggingMove) {
            this.tx = Math.max(6, Math.min(this.screenW - this.tw - 6, imx - this.dragOffX));
            this.ty = Math.max(6, Math.min(this.screenH - this.th - 6, imy - this.dragOffY));
            return true;
        }
        if (this.resizeMask != 0) {
            int dx = imx - this.startMx;
            int dy = imy - this.startMy;
            float nx = this.startX;
            float ny = this.startY;
            float nr = this.startX + this.startW;
            float nb = this.startY + this.startH;
            int minW = Math.min(MIN_W, this.screenW - 20);
            int minH = Math.min(MIN_H, this.screenH - 20);
            if ((this.resizeMask & Ui.EDGE_W) != 0) {
                nx = Math.max(6, Math.min(nr - minW, this.startX + dx));
            }
            if ((this.resizeMask & Ui.EDGE_E) != 0) {
                nr = Math.max(nx + minW, Math.min(this.screenW - 6, this.startX + this.startW + dx));
            }
            if ((this.resizeMask & Ui.EDGE_N) != 0) {
                ny = Math.max(6, Math.min(nb - minH, this.startY + dy));
            }
            if ((this.resizeMask & Ui.EDGE_S) != 0) {
                nb = Math.max(ny + minH, Math.min(this.screenH - 6, this.startY + this.startH + dy));
            }
            this.tx = nx;
            this.ty = ny;
            this.tw = Math.max(minW, nr - nx);
            this.th = Math.max(minH, nb - ny);
            return true;
        }
        return false;
    }

    public void mouseReleased() {
        this.draggingMove = false;
        this.resizeMask = 0;
    }

    public void renderEdgeHighlight(GuiGraphicsExtractor g) {
        int mask = this.resizeMask != 0 ? this.resizeMask : this.hoverMask;
        if (mask == 0 || this.draggingMove) {
            return;
        }
        int[] b = bounds();
        UiThemeConfig cfg = Ui.theme();
        int col = this.resizeMask != 0 ? cfg.accent2() : UiAnimator.withAlpha(cfg.accent2(), 0.78f);
        if ((mask & Ui.EDGE_W) != 0) g.fill(b[0] - 1, b[1] + 2, b[0] + 1, b[1] + b[3] - 2, col);
        if ((mask & Ui.EDGE_E) != 0) g.fill(b[0] + b[2] - 1, b[1] + 2, b[0] + b[2] + 1, b[1] + b[3] - 2, col);
        if ((mask & Ui.EDGE_N) != 0) g.fill(b[0] + 2, b[1] - 1, b[0] + b[2] - 2, b[1] + 1, col);
        if ((mask & Ui.EDGE_S) != 0) g.fill(b[0] + 2, b[1] + b[3] - 1, b[0] + b[2] - 2, b[1] + b[3] + 1, col);
    }

    public void applyCursor(GuiGraphicsExtractor g) {
        if (this.draggingMove) {
            Ui.requestResizeCursor(g, 0, true);
        } else {
            int mask = this.resizeMask != 0 ? this.resizeMask : this.hoverMask;
            if (mask != 0) {
                Ui.requestResizeCursor(g, mask, false);
            }
        }
    }

    /**
     * Computes responsive gallery grid metrics {@code {cols, cardW, imgW, imgH, cardH, gap}}:
     * defaults to 4 columns at initial width, fixes preview/card height to the reference 4-column
     * proportion, stretches card widths horizontally within each column count, and reflows to
     * more columns automatically as the window widens.
     */
    public static int[] galleryGrid(int winW, int screenW, int sbW) {
        int gap = 5;
        int maxWinW = Math.max(280, screenW - 14);
        int defaultWinW = Math.min(maxWinW, Math.max(Math.min(440, maxWinW), 4 * 128 + 3 * gap + 14 + sbW));
        int refCardW = Math.max(72, (defaultWinW - 14 - sbW - gap * 3) / 4);
        int refImgW = Math.max(32, refCardW - 8);
        int refImgH = Math.max(28, Math.round(refImgW * 0.56f));
        int availW = Math.max(60, winW - 14 - sbW);
        int cols = Math.max(1, (availW + gap) / (refCardW + gap));
        int cardW = Math.max(64, (availW - gap * (cols - 1)) / cols);
        int imgW = Math.max(32, cardW - 8);
        int imgH = refImgH;
        int cardH = imgH + 38;
        return new int[]{cols, cardW, imgW, imgH, cardH, gap};
    }

    private int hitResizeMask(double mx, double my) {
        int[] b = bounds();
        if (mx < b[0] - 4 || mx > b[0] + b[2] + 4 || my < b[1] - 4 || my > b[1] + b[3] + 4) {
            return 0;
        }
        int mask = 0;
        if (Math.abs(mx - b[0]) <= 4) mask |= Ui.EDGE_W;
        if (Math.abs(mx - (b[0] + b[2])) <= 4) mask |= Ui.EDGE_E;
        if (Math.abs(my - b[1]) <= 4) mask |= Ui.EDGE_N;
        if (Math.abs(my - (b[1] + b[3])) <= 4) mask |= Ui.EDGE_S;
        return mask;
    }
}
