// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Analytical SDF anti-aliased rounded rectangle renderer backed by a pre-baked
 * {@link LinearDynamicTexture} atlas (4x oversampled fill circles and 1px stroke rings
 * for radii 1..12).
 */
public final class RoundedRectRenderer {
    private static final int MAX_RADIUS = 12;
    private static final int OVERSAMPLE = 4;
    private static final int PAD = 2;
    private static final int ATLAS_W = 512;
    private static final int ATLAS_H = 256;
    private static final Identifier ATLAS_ID = Identifier.fromNamespaceAndPath("particlepanel", "rounded_rect_atlas");

    private static final int ARROW_STEPS = 16;
    private static final int ARROW_FRAMES = ARROW_STEPS + 2; // 0..16: right->down, 17: up
    private static final int ARROW_CELL = 32;
    private static final int ARROW_ATLAS_W = 640;
    private static final int ARROW_ATLAS_H = 64;
    private static final Identifier ARROW_ATLAS_ID = Identifier.fromNamespaceAndPath("particlepanel", "ui_arrow_atlas");

    private static final class Tile {
        final int u;
        final int v;
        final int diamPx;

        Tile(int u, int v, int diamPx) {
            this.u = u;
            this.v = v;
            this.diamPx = diamPx;
        }
    }

    private static final Tile[] FILL_TILES = new Tile[MAX_RADIUS + 1];
    private static final Tile[] RING_TILES = new Tile[MAX_RADIUS + 1];

    private static LinearDynamicTexture texture;
    private static final BatchedQuadRenderState.Builder SHAPE = new BatchedQuadRenderState.Builder(8);

    // A white texel in the atlas padding lets straight edges share the circle texture.
    private static void solid(int x0, int y0, int x1, int y1, int color) {
        float u = 0.5f / ATLAS_W;
        float v = 0.5f / ATLAS_H;
        SHAPE.addQuad(x0, y0, x1, y1, u, v, u, v, color);
    }
    private static NativeImage atlasImage;
    private static boolean initialized;
    private static boolean registered;

    private static LinearDynamicTexture arrowTexture;
    private static NativeImage arrowAtlasImage;
    private static boolean arrowInitialized;
    private static boolean arrowRegistered;

    private RoundedRectRenderer() {
    }

    public static void drawFill(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int argb) {
        if (w <= 0 || h <= 0 || (argb >>> 24) == 0) {
            return;
        }
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        if (r <= 0 || !ensureAtlas()) {
            g.fill(x, y, x + w, y + h, argb);
            return;
        }
        int tileR = Math.min(MAX_RADIUS, r);
        Tile tile = FILL_TILES[tileR];
        if (tile == null) {
            g.fill(x, y, x + w, y + h, argb);
            return;
        }
        SHAPE.reset();

        // Non-overlapping solid bands
        if (w > r * 2) {
            solid(x + r, y, x + w - r, y + h, argb);
        }
        if (h > r * 2) {
            solid(x, y + r, x + r, y + h - r, argb);
            solid(x + w - r, y + r, x + w, y + h - r, argb);
        }

        float half = tile.diamPx * 0.5f;
        int halfPx = tile.diamPx / 2;
        blitCorner(tile, x, y, r, 0f, 0f, halfPx, argb);
        blitCorner(tile, x + w - r, y, r, half, 0f, halfPx, argb);
        blitCorner(tile, x, y + h - r, r, 0f, half, halfPx, argb);
        blitCorner(tile, x + w - r, y + h - r, r, half, half, halfPx, argb);
        SHAPE.submit(g, texture);
    }

    /** Rounds only the top-left and top-right corners while keeping the bottom edge flat. */
    public static void drawTopRoundedFill(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int argb) {
        if (w <= 0 || h <= 0 || (argb >>> 24) == 0) {
            return;
        }
        int r = Math.max(0, Math.min(radius, Math.min(w / 2, h)));
        if (r <= 0 || !ensureAtlas()) {
            g.fill(x, y, x + w, y + h, argb);
            return;
        }
        Tile tile = FILL_TILES[Math.min(MAX_RADIUS, r)];
        if (tile == null) {
            g.fill(x, y, x + w, y + h, argb);
            return;
        }
        SHAPE.reset();
        if (w > r * 2) {
            solid(x + r, y, x + w - r, y + r, argb);
        }
        if (h > r) {
            solid(x, y + r, x + w, y + h, argb);
        }
        float half = tile.diamPx * 0.5f;
        int halfPx = tile.diamPx / 2;
        blitCorner(tile, x, y, r, 0f, 0f, halfPx, argb);
        blitCorner(tile, x + w - r, y, r, half, 0f, halfPx, argb);
        SHAPE.submit(g, texture);
    }

    public static void drawBorder(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int argb) {
        if (w < 2 || h < 2 || (argb >>> 24) == 0) {
            return;
        }
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        if (r <= 0 || !ensureAtlas()) {
            g.fill(x, y, x + w, y + 1, argb);
            g.fill(x, y + h - 1, x + w, y + h, argb);
            if (h > 2) {
                g.fill(x, y + 1, x + 1, y + h - 1, argb);
                g.fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
            }
            return;
        }
        int tileR = Math.min(MAX_RADIUS, r);
        Tile tile = RING_TILES[tileR];
        if (tile == null) {
            g.fill(x, y, x + w, y + 1, argb);
            g.fill(x, y + h - 1, x + w, y + h, argb);
            g.fill(x, y + 1, x + 1, y + h - 1, argb);
            g.fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
            return;
        }
        SHAPE.reset();

        // Straight 1px edges strictly between the corner quadrants
        if (w > r * 2) {
            solid(x + r, y, x + w - r, y + 1, argb);
            solid(x + r, y + h - 1, x + w - r, y + h, argb);
        }
        if (h > r * 2) {
            solid(x, y + r, x + 1, y + h - r, argb);
            solid(x + w - 1, y + r, x + w, y + h - r, argb);
        }

        float half = tile.diamPx * 0.5f;
        int halfPx = tile.diamPx / 2;
        blitCorner(tile, x, y, r, 0f, 0f, halfPx, argb);
        blitCorner(tile, x + w - r, y, r, half, 0f, halfPx, argb);
        blitCorner(tile, x, y + h - r, r, 0f, half, halfPx, argb);
        blitCorner(tile, x + w - r, y + h - r, r, half, half, halfPx, argb);
        SHAPE.submit(g, texture);
    }

    public static void drawFrame(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int fill, int border) {
        if (w <= 0 || h <= 0) {
            return;
        }
        if ((fill >>> 24) > 0) {
            drawFill(g, x, y, w, h, radius, fill);
        }
        if ((border >>> 24) > 0) {
            drawBorder(g, x, y, w, h, radius, border);
        }
    }

    private static void blitCorner(Tile tile, int x, int y, int r,
            float uOff, float vOff, int srcSize, int argb) {
        float u = tile.u + uOff;
        float v = tile.v + vOff;
        SHAPE.addQuad(x, y, x + r, y + r, u / ATLAS_W, v / ATLAS_H,
                (u + srcSize) / ATLAS_W, (v + srcSize) / ATLAS_H, argb);
    }

    /**
     * Draws an analytical SDF anti-aliased disclosure triangle smoothly rotated between
     * collapsed right-pointing ({@code expandT = 0}) and expanded down-pointing ({@code expandT = 1}).
     */
    public static void drawDisclosureArrow(GuiGraphicsExtractor g, int x, int y, int size, float expandT, int argb) {
        if (size <= 0 || (argb >>> 24) == 0) {
            return;
        }
        float clamped = expandT < 0.0f ? 0.0f : (expandT > 1.0f ? 1.0f : expandT);
        if (!ensureArrowAtlas()) {
            if (clamped >= 0.5f) {
                g.fill(x, y + 1, x + Math.max(3, size - 2), y + 2, argb);
                g.fill(x + 1, y + 2, x + Math.max(2, size - 3), y + 3, argb);
                g.fill(x + 2, y + 3, x + 3, y + 4, argb);
            } else {
                g.fill(x + 1, y, x + 2, y + Math.max(3, size - 2), argb);
                g.fill(x + 2, y + 1, x + 3, y + Math.max(2, size - 3), argb);
                g.fill(x + 3, y + 2, x + 4, y + 3, argb);
            }
            return;
        }
        int frame = Math.round(clamped * ARROW_STEPS);
        int u = PAD + frame * (ARROW_CELL + PAD);
        g.blit(RenderPipelines.GUI_TEXTURED, ARROW_ATLAS_ID, x, y,
                (float) u, (float) PAD,
                size, size, ARROW_CELL, ARROW_CELL, ARROW_ATLAS_W, ARROW_ATLAS_H, argb);
    }

    /** Draws an analytical SDF anti-aliased upward-pointing triangle (for open dropdown chevrons). */
    public static void drawUpArrow(GuiGraphicsExtractor g, int x, int y, int size, int argb) {
        if (size <= 0 || (argb >>> 24) == 0) {
            return;
        }
        if (!ensureArrowAtlas()) {
            g.fill(x + 2, y + 1, x + 3, y + 2, argb);
            g.fill(x + 1, y + 2, x + 4, y + 3, argb);
            g.fill(x, y + 3, x + 5, y + 4, argb);
            return;
        }
        int u = PAD + (ARROW_STEPS + 1) * (ARROW_CELL + PAD);
        g.blit(RenderPipelines.GUI_TEXTURED, ARROW_ATLAS_ID, x, y,
                (float) u, (float) PAD,
                size, size, ARROW_CELL, ARROW_CELL, ARROW_ATLAS_W, ARROW_ATLAS_H, argb);
    }

    private static boolean ensureAtlas() {
        if (registered && texture != null) {
            return true;
        }
        if (!initialized) {
            bakeAtlas();
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getTextureManager() == null || atlasImage == null) {
            return false;
        }
        if (texture == null) {
            texture = new LinearDynamicTexture("particlepanel_rounded_rect_atlas", atlasImage);
            texture.upload();
        }
        client.getTextureManager().register(ATLAS_ID, texture);
        registered = true;
        return true;
    }

    private static boolean ensureArrowAtlas() {
        if (arrowRegistered && arrowTexture != null) {
            return true;
        }
        if (!arrowInitialized) {
            bakeArrowAtlas();
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getTextureManager() == null || arrowAtlasImage == null) {
            return false;
        }
        if (arrowTexture == null) {
            arrowTexture = new LinearDynamicTexture("particlepanel_ui_arrow_atlas", arrowAtlasImage);
            arrowTexture.upload();
        }
        client.getTextureManager().register(ARROW_ATLAS_ID, arrowTexture);
        arrowRegistered = true;
        return true;
    }

    private static void bakeArrowAtlas() {
        arrowInitialized = true;
        arrowAtlasImage = new NativeImage(ARROW_ATLAS_W, ARROW_ATLAS_H, true);
        arrowAtlasImage.fillRect(0, 0, ARROW_ATLAS_W, ARROW_ATLAS_H, 0);

        for (int frame = 0; frame < ARROW_FRAMES; frame++) {
            double theta = (frame <= ARROW_STEPS)
                    ? ((frame / (double) ARROW_STEPS) * (Math.PI * 0.5))
                    : (-Math.PI * 0.5);
            double cosT = Math.cos(theta);
            double sinT = Math.sin(theta);
            double v0x = 0.52 * cosT;
            double v0y = 0.52 * sinT;
            double v1x = -0.42 * cosT - (-0.58) * sinT;
            double v1y = -0.42 * sinT + (-0.58) * cosT;
            double v2x = -0.42 * cosT - 0.58 * sinT;
            double v2y = -0.42 * sinT + 0.58 * cosT;

            int ox = PAD + frame * (ARROW_CELL + PAD);
            int oy = PAD;
            for (int py = 0; py < ARROW_CELL; py++) {
                double npy = ((py + 0.5) / ARROW_CELL) * 2.0 - 1.0;
                for (int px = 0; px < ARROW_CELL; px++) {
                    double npx = ((px + 0.5) / ARROW_CELL) * 2.0 - 1.0;
                    double sd = sdTriangle(npx, npy, v0x, v0y, v1x, v1y, v2x, v2y) - 0.07;
                    double alpha = clamp01(0.5 - sd / 0.14);
                    int a = (int) Math.round(alpha * 255.0);
                    arrowAtlasImage.setPixel(ox + px, oy + py, a <= 0 ? 0 : ((a << 24) | 0xFFFFFF));
                }
            }
        }
    }

    private static double sdTriangle(double px, double py,
            double p0x, double p0y,
            double p1x, double p1y,
            double p2x, double p2y) {
        double e0x = p1x - p0x, e0y = p1y - p0y;
        double e1x = p2x - p1x, e1y = p2y - p1y;
        double e2x = p0x - p2x, e2y = p0y - p2y;

        double v0x = px - p0x, v0y = py - p0y;
        double v1x = px - p1x, v1y = py - p1y;
        double v2x = px - p2x, v2y = py - p2y;

        double k0 = clamp01((v0x * e0x + v0y * e0y) / (e0x * e0x + e0y * e0y));
        double k1 = clamp01((v1x * e1x + v1y * e1y) / (e1x * e1x + e1y * e1y));
        double k2 = clamp01((v2x * e2x + v2y * e2y) / (e2x * e2x + e2y * e2y));

        double pq0x = v0x - e0x * k0, pq0y = v0y - e0y * k0;
        double pq1x = v1x - e1x * k1, pq1y = v1y - e1y * k1;
        double pq2x = v2x - e2x * k2, pq2y = v2y - e2y * k2;

        double s = Math.signum(e0x * e2y - e0y * e2x);
        double d0a = pq0x * pq0x + pq0y * pq0y;
        double d0b = s * (v0x * e0y - v0y * e0x);
        double d1a = pq1x * pq1x + pq1y * pq1y;
        double d1b = s * (v1x * e1y - v1y * e1x);
        double d2a = pq2x * pq2x + pq2y * pq2y;
        double d2b = s * (v2x * e2y - v2y * e2x);

        double da = Math.min(d0a, Math.min(d1a, d2a));
        double db = Math.min(d0b, Math.min(d1b, d2b));
        return -Math.sqrt(da) * Math.signum(db);
    }

    private static void bakeAtlas() {
        initialized = true;
        atlasImage = new NativeImage(ATLAS_W, ATLAS_H, true);
        atlasImage.fillRect(0, 0, ATLAS_W, ATLAS_H, 0);
        atlasImage.setPixel(0, 0, 0xFFFFFFFF);

        int px = PAD;
        int py = PAD;
        int rowH = 0;

        for (int r = MAX_RADIUS; r >= 1; r--) {
            int diamPx = 2 * r * OVERSAMPLE;
            if (px + diamPx + PAD > ATLAS_W) {
                px = PAD;
                py += rowH + PAD;
                rowH = 0;
            }
            if (py + diamPx + PAD <= ATLAS_H) {
                FILL_TILES[r] = new Tile(px, py, diamPx);
                rasterizeCircle(px, py, r, diamPx, false);
                px += diamPx + PAD;
                rowH = Math.max(rowH, diamPx);
            }

            if (px + diamPx + PAD > ATLAS_W) {
                px = PAD;
                py += rowH + PAD;
                rowH = 0;
            }
            if (py + diamPx + PAD <= ATLAS_H) {
                RING_TILES[r] = new Tile(px, py, diamPx);
                rasterizeCircle(px, py, r, diamPx, true);
                px += diamPx + PAD;
                rowH = Math.max(rowH, diamPx);
            }
        }
    }

    private static void rasterizeCircle(int ox, int oy, int radius, int diamPx, boolean ringOnly) {
        double r = radius;
        double innerR = Math.max(0.0, r - 1.0);
        for (int y = 0; y < diamPx; y++) {
            double dy = (y + 0.5) / OVERSAMPLE - r;
            for (int x = 0; x < diamPx; x++) {
                double dx = (x + 0.5) / OVERSAMPLE - r;
                double dist = Math.hypot(dx, dy);
                double outerA = clamp01(0.5 - (dist - r) * OVERSAMPLE);
                double alpha;
                if (ringOnly) {
                    double innerA = radius > 1 ? clamp01(0.5 - (dist - innerR) * OVERSAMPLE) : 0.0;
                    alpha = clamp01(outerA - innerA);
                } else {
                    alpha = outerA;
                }
                int a = (int) Math.round(alpha * 255.0);
                atlasImage.setPixel(ox + x, oy + y, a <= 0 ? 0 : ((a << 24) | 0xFFFFFF));
            }
        }
    }

    private static double clamp01(double v) {
        return v < 0.0 ? 0.0 : (v > 1.0 ? 1.0 : v);
    }
}
