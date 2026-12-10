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
    private static NativeImage atlasImage;
    private static boolean initialized;
    private static boolean registered;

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

        // Non-overlapping solid bands
        if (w > r * 2) {
            g.fill(x + r, y, x + w - r, y + h, argb);
        }
        if (h > r * 2) {
            g.fill(x, y + r, x + r, y + h - r, argb);
            g.fill(x + w - r, y + r, x + w, y + h - r, argb);
        }

        float half = tile.diamPx * 0.5f;
        int halfPx = tile.diamPx / 2;
        blitCorner(g, tile, x, y, r, 0f, 0f, halfPx, argb);
        blitCorner(g, tile, x + w - r, y, r, half, 0f, halfPx, argb);
        blitCorner(g, tile, x, y + h - r, r, 0f, half, halfPx, argb);
        blitCorner(g, tile, x + w - r, y + h - r, r, half, half, halfPx, argb);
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
        if (w > r * 2) {
            g.fill(x + r, y, x + w - r, y + r, argb);
        }
        if (h > r) {
            g.fill(x, y + r, x + w, y + h, argb);
        }
        float half = tile.diamPx * 0.5f;
        int halfPx = tile.diamPx / 2;
        blitCorner(g, tile, x, y, r, 0f, 0f, halfPx, argb);
        blitCorner(g, tile, x + w - r, y, r, half, 0f, halfPx, argb);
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

        // Straight 1px edges strictly between the corner quadrants
        if (w > r * 2) {
            g.fill(x + r, y, x + w - r, y + 1, argb);
            g.fill(x + r, y + h - 1, x + w - r, y + h, argb);
        }
        if (h > r * 2) {
            g.fill(x, y + r, x + 1, y + h - r, argb);
            g.fill(x + w - 1, y + r, x + w, y + h - r, argb);
        }

        float half = tile.diamPx * 0.5f;
        int halfPx = tile.diamPx / 2;
        blitCorner(g, tile, x, y, r, 0f, 0f, halfPx, argb);
        blitCorner(g, tile, x + w - r, y, r, half, 0f, halfPx, argb);
        blitCorner(g, tile, x, y + h - r, r, 0f, half, halfPx, argb);
        blitCorner(g, tile, x + w - r, y + h - r, r, half, half, halfPx, argb);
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

    private static void blitCorner(GuiGraphicsExtractor g, Tile tile, int x, int y, int r,
            float uOff, float vOff, int srcSize, int argb) {
        g.blit(RenderPipelines.GUI_TEXTURED, ATLAS_ID, x, y,
                tile.u + uOff, tile.v + vOff,
                r, r, srcSize, srcSize, ATLAS_W, ATLAS_H, argb);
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

    private static void bakeAtlas() {
        initialized = true;
        atlasImage = new NativeImage(ATLAS_W, ATLAS_H, true);
        atlasImage.fillRect(0, 0, ATLAS_W, ATLAS_H, 0);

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
