// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.particlepanel.panel.ColorUtil;
import com.particlepanel.panel.FireworkPreset;
import com.particlepanel.panel.Layer;
import com.particlepanel.panel.PresetKind;
import com.particlepanel.panel.Scene;
import com.particlepanel.panel.Seed;
import com.particlepanel.panel.ShapeGen;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Supersampled {@code 96x64} GPU texture atlas for firework shells and particle shape presets.
 * Uses additive Gaussian glow halos, radial launch/burst streaks, isometric 3D projection,
 * and an LRU slot pool capped at 4 tile uploads per frame so scrolling never stutters.
 */
public final class PresetPreviewAtlas {
    public static final int TILE_W = 96;
    public static final int TILE_H = 64;
    private static final int ATLAS_SIZE = 1024;
    private static final int COLS = ATLAS_SIZE / TILE_W; // 10
    private static final int ROWS = ATLAS_SIZE / TILE_H; // 16
    private static final int MAX_SLOTS = COLS * ROWS; // 160
    private static final Identifier ATLAS_ID = Identifier.fromNamespaceAndPath("particlepanel", "preset_preview_atlas");

    private static LinearDynamicTexture texture;
    private static NativeImage atlasImage;
    private static boolean registered;
    private static boolean dirty;
    private static int nextSlot;
    private static int frameBudget = 4;

    private static final LinkedHashMap<String, Integer> LRU = new LinkedHashMap<>(64, 0.75f, true);
    private static final float[] BUF_R = new float[TILE_W * TILE_H];
    private static final float[] BUF_G = new float[TILE_W * TILE_H];
    private static final float[] BUF_B = new float[TILE_W * TILE_H];

    private PresetPreviewAtlas() {
    }

    public static void beginFrame() {
        frameBudget = 4;
        if (dirty && texture != null) {
            texture.upload();
            dirty = false;
        }
    }

    public static void drawFirework(GuiGraphicsExtractor g, FireworkPreset preset, int x, int y, int w, int h) {
        if (preset == null) {
            g.fill(x, y, x + w, y + h, 0xFF070A12);
            return;
        }
        String key = "fw:" + preset.id;
        Integer slot = LRU.get(key);
        if (slot == null) {
            if (!ensureTexture() || frameBudget <= 0) {
                g.fill(x, y, x + w, y + h, 0xFF090D18);
                return;
            }
            frameBudget--;
            slot = allocateSlot(key);
            renderFireworkTile(preset, slot);
        }
        blitTile(g, slot, x, y, w, h);
    }

    public static void drawParticle(GuiGraphicsExtractor g, PresetKind kind, int x, int y, int w, int h) {
        if (kind == null) {
            g.fill(x, y, x + w, y + h, 0xFF070A12);
            return;
        }
        String key = "pt:" + kind.id;
        Integer slot = LRU.get(key);
        if (slot == null) {
            if (!ensureTexture() || frameBudget <= 0) {
                g.fill(x, y, x + w, y + h, 0xFF090D18);
                return;
            }
            frameBudget--;
            slot = allocateSlot(key);
            renderParticleTile(kind, slot);
        }
        blitTile(g, slot, x, y, w, h);
    }

    private static void blitTile(GuiGraphicsExtractor g, int slot, int x, int y, int w, int h) {
        if (dirty && texture != null) {
            texture.upload();
            dirty = false;
        }
        int col = slot % COLS;
        int row = slot / COLS;
        g.blit(RenderPipelines.GUI_TEXTURED, ATLAS_ID, x, y,
                (float) (col * TILE_W), (float) (row * TILE_H),
                w, h, TILE_W, TILE_H, ATLAS_SIZE, ATLAS_SIZE, 0xFFFFFFFF);
    }

    private static boolean ensureTexture() {
        if (registered && texture != null && atlasImage != null) {
            return true;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getTextureManager() == null) {
            return false;
        }
        if (atlasImage == null) {
            atlasImage = new NativeImage(ATLAS_SIZE, ATLAS_SIZE, true);
            atlasImage.fillRect(0, 0, ATLAS_SIZE, ATLAS_SIZE, 0xFF070A12);
        }
        if (texture == null) {
            texture = new LinearDynamicTexture("particlepanel_preset_previews", atlasImage);
        }
        client.getTextureManager().register(ATLAS_ID, texture);
        registered = true;
        dirty = true;
        return true;
    }

    private static int allocateSlot(String key) {
        if (nextSlot < MAX_SLOTS) {
            int slot = nextSlot++;
            LRU.put(key, slot);
            return slot;
        }
        Map.Entry<String, Integer> eldest = LRU.entrySet().iterator().next();
        String oldKey = eldest.getKey();
        int reused = eldest.getValue();
        LRU.remove(oldKey);
        LRU.put(key, reused);
        return reused;
    }

    private static void initBackdrop() {
        double cx = TILE_W * 0.5;
        double cy = TILE_H * 0.5;
        for (int py = 0; py < TILE_H; py++) {
            for (int px = 0; px < TILE_W; px++) {
                double dx = (px - cx) / cx;
                double dy = (py - cy) / cy;
                double r2 = Math.min(1.0, dx * dx * 0.65 + dy * dy * 0.85);
                double k = 1.0 - r2;
                int idx = py * TILE_W + px;
                BUF_R[idx] = (float) (0.028 + k * 0.036);
                BUF_G[idx] = (float) (0.038 + k * 0.048);
                BUF_B[idx] = (float) (0.068 + k * 0.088);
            }
        }
    }

    private static void splatGlow(double fx, double fy, float r, float g, float b, float radius, float strength) {
        int minX = Math.max(0, (int) Math.floor(fx - radius));
        int maxX = Math.min(TILE_W - 1, (int) Math.ceil(fx + radius));
        int minY = Math.max(0, (int) Math.floor(fy - radius));
        int maxY = Math.min(TILE_H - 1, (int) Math.ceil(fy + radius));
        float invR2 = 1.0f / Math.max(0.25f, radius * radius * 0.42f);
        for (int py = minY; py <= maxY; py++) {
            double dy = py + 0.5 - fy;
            for (int px = minX; px <= maxX; px++) {
                double dx = px + 0.5 - fx;
                float d2 = (float) (dx * dx + dy * dy);
                if (d2 > radius * radius) {
                    continue;
                }
                float w = (float) Math.exp(-d2 * invR2) * strength;
                int idx = py * TILE_W + px;
                BUF_R[idx] += r * w;
                BUF_G[idx] += g * w;
                BUF_B[idx] += b * w;
            }
        }
    }

    private static void drawStreak(double x0, double y0, double x1, double y1, float r, float g, float b, float alpha) {
        double dist = Math.hypot(x1 - x0, y1 - y0);
        int steps = Math.max(2, Math.min(14, (int) (dist * 0.55)));
        for (int i = 1; i < steps; i++) {
            double t = i / (double) steps;
            float fade = (float) (t * t * alpha);
            double sx = x0 + (x1 - x0) * t;
            double sy = y0 + (y1 - y0) * t;
            int px = (int) Math.round(sx);
            int py = (int) Math.round(sy);
            if (px >= 0 && px < TILE_W && py >= 0 && py < TILE_H) {
                int idx = py * TILE_W + px;
                BUF_R[idx] += r * fade;
                BUF_G[idx] += g * fade;
                BUF_B[idx] += b * fade;
            }
        }
    }

    private static void flushBufferToSlot(int slot) {
        int col = slot % COLS;
        int row = slot / COLS;
        int ox = col * TILE_W;
        int oy = row * TILE_H;
        for (int py = 0; py < TILE_H; py++) {
            for (int px = 0; px < TILE_W; px++) {
                int idx = py * TILE_W + px;
                // Hue-preserving luminance tone-map so overlapping additive bursts retain rich color saturation
                float r = BUF_R[idx];
                float g = BUF_G[idx];
                float b = BUF_B[idx];
                float maxC = Math.max(r, Math.max(g, b));
                float scale = maxC > 1e-5f ? (float) ((1.0 - Math.exp(-maxC * 1.15)) / maxC) : 0.0f;
                int ir = clamp255((int) (255.0f * r * scale));
                int ig = clamp255((int) (255.0f * g * scale));
                int ib = clamp255((int) (255.0f * b * scale));
                atlasImage.setPixel(ox + px, oy + py, 0xFF000000 | (ir << 16) | (ig << 8) | ib);
            }
        }
        dirty = true;
    }

    private static void renderFireworkTile(FireworkPreset preset, int slot) {
        initBackdrop();
        try {
            Scene scene = preset.buildScene(1.0, 0.0);
            double maxAbsX = 0.001;
            double maxAbsY = 0.001;
            int totalSeeds = 0;
            for (Layer l : scene.layers) {
                if (l.customSeeds == null) {
                    continue;
                }
                totalSeeds += l.customSeeds.size();
                for (Seed s : l.customSeeds) {
                    maxAbsX = Math.max(maxAbsX, Math.abs(s.x()));
                    maxAbsY = Math.max(maxAbsY, Math.abs(s.y()));
                }
            }
            double norm = Math.max(maxAbsX, maxAbsY * (TILE_W / (double) TILE_H));
            double scaleX = (TILE_W * 0.42) / norm;
            double scaleY = (TILE_W * 0.42) / norm;
            double cx = TILE_W * 0.5;
            double cy = TILE_H * 0.5;

            int stride = Math.max(1, totalSeeds / 720);
            float streakBoost = Math.min(0.11f, 20.0f / Math.max(40, totalSeeds / stride));
            float coreBoost = Math.max(0.28f, Math.min(0.95f, 110.0f / Math.max(40, totalSeeds / stride)));

            // Center flash glow
            int c1 = preset.color1;
            splatGlow(cx, cy, ((c1 >> 16) & 0xFF) / 255f, ((c1 >> 8) & 0xFF) / 255f, (c1 & 0xFF) / 255f, 4.0f, 0.14f);

            int seen = 0;
            for (Layer l : scene.layers) {
                List<Seed> seeds = l.customSeeds;
                if (seeds == null || seeds.isEmpty()) {
                    continue;
                }
                for (Seed s : seeds) {
                    if ((seen++ % stride) != 0) {
                        continue;
                    }
                    double sx = cx - s.x() * scaleX;
                    double sy = cy - s.y() * scaleY;
                    if (sx < -4 || sx >= TILE_W + 4 || sy < -4 || sy >= TILE_H + 4) {
                        continue;
                    }
                    float r = Math.max(0f, Math.min(1f, s.r()));
                    float g = Math.max(0f, Math.min(1f, s.g()));
                    float b = Math.max(0f, Math.min(1f, s.b()));
                    if (seen % (stride * 2) == 0) {
                        drawStreak(cx, cy, sx, sy, r, g, b, streakBoost);
                    }
                    splatGlow(sx, sy, r, g, b, 1.65f, coreBoost * 0.48f);
                    splatGlow(sx, sy, r, g, b, 0.85f, coreBoost * 0.72f);
                }
            }
        } catch (RuntimeException ignored) {
            // Backdrop remains clean on failure.
        }
        flushBufferToSlot(slot);
    }

    private static void renderParticleTile(PresetKind kind, int slot) {
        initBackdrop();
        try {
            Layer layer = new Layer(kind);
            layer.scale = 1.0;
            layer.count = Math.min(480, Math.max(220, kind.count));
            List<Seed> seeds = ShapeGen.generate(layer, new Random(kind.ordinal() * 31337L + 7L));
            if (!seeds.isEmpty()) {
                double yaw = 0.52;
                double pitch = 0.42;
                double cosY = Math.cos(yaw);
                double sinY = Math.sin(yaw);
                double cosP = Math.cos(pitch);
                double sinP = Math.sin(pitch);

                double maxSpan = 0.001;
                double[] pxArr = new double[seeds.size()];
                double[] pyArr = new double[seeds.size()];
                double[] pzArr = new double[seeds.size()];
                for (int i = 0; i < seeds.size(); i++) {
                    Seed s = seeds.get(i);
                    double rx = s.x() * cosY - s.z() * sinY;
                    double rz = s.x() * sinY + s.z() * cosY;
                    double ry = s.y() * cosP - rz * sinP;
                    double tz = s.y() * sinP + rz * cosP;
                    pxArr[i] = rx;
                    pyArr[i] = ry;
                    pzArr[i] = tz;
                    maxSpan = Math.max(maxSpan, Math.max(Math.abs(rx), Math.abs(ry) * (TILE_W / (double) TILE_H)));
                }
                double scale = (TILE_W * 0.39) / maxSpan;
                double cx = TILE_W * 0.5;
                double cy = TILE_H * 0.5;
                float boost = Math.max(0.32f, Math.min(0.85f, 120.0f / seeds.size()));

                for (int i = 0; i < seeds.size(); i++) {
                    Seed s = seeds.get(i);
                    double sx = cx + pxArr[i] * scale;
                    double sy = cy - pyArr[i] * scale;
                    double depth = 0.72 + 0.38 * ((pzArr[i] / maxSpan + 1.0) * 0.5);
                    double t = i / (double) Math.max(1, seeds.size() - 1);
                    int rgb = ColorUtil.hsv((kind.ordinal() * 47.0 + t * 240.0) % 360.0, 0.76, 1.0);
                    float r = (float) (((rgb >> 16) & 0xFF) / 255.0 * depth);
                    float g = (float) (((rgb >> 8) & 0xFF) / 255.0 * depth);
                    float b = (float) ((rgb & 0xFF) / 255.0 * depth);
                    splatGlow(sx, sy, r, g, b, 2.2f, boost);
                    splatGlow(sx, sy, r + 0.18f, g + 0.18f, b + 0.18f, 0.9f, boost * 0.75f);
                }
            }
        } catch (RuntimeException ignored) {
            // Backdrop remains clean on failure.
        }
        flushBufferToSlot(slot);
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
