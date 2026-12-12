// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.particlepanel.panel.ColorUtil;
import com.particlepanel.panel.FireworkFamily;
import com.particlepanel.panel.FireworkPhysicsProfile;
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
 * Supersampled {@code 128x84} GPU texture atlas for firework shells and particle shape presets.
 * Firework thumbnails integrate real {@link FireworkPhysicsProfile} ballistics over a short
 * long-exposure shutter window with curved blackbody ember trails, Crossette splits, glowing cores,
 * and hue-preserving filmic HDR tone-mapping.
 */
public final class PresetPreviewAtlas {
    public static final int TILE_W = 128;
    public static final int TILE_H = 84;
    private static final int ATLAS_SIZE = 1024;
    private static final int COLS = ATLAS_SIZE / TILE_W; // 8
    private static final int ROWS = ATLAS_SIZE / TILE_H; // 12
    private static final int MAX_SLOTS = COLS * ROWS; // 96
    private static final Identifier ATLAS_ID = Identifier.fromNamespaceAndPath("particlepanel", "preset_preview_atlas");

    private static LinearDynamicTexture texture;
    private static NativeImage atlasImage;
    private static boolean registered;
    private static boolean dirty;
    private static int nextSlot;
    private static int frameBudget = 4;
    private static boolean pendingWorkThisFrame;

    private static final LinkedHashMap<String, Integer> LRU = new LinkedHashMap<>(64, 0.75f, true);
    private static final float[] BUF_R = new float[TILE_W * TILE_H];
    private static final float[] BUF_G = new float[TILE_W * TILE_H];
    private static final float[] BUF_B = new float[TILE_W * TILE_H];

    private PresetPreviewAtlas() {
    }

    public static void beginFrame() {
        frameBudget = 4;
        pendingWorkThisFrame = false;
    }

    static void flush() {
        if (dirty && texture != null) {
            texture.upload();
            dirty = false;
        }
    }

    public static boolean hadPendingWork() {
        return pendingWorkThisFrame || dirty;
    }

    public static void drawFirework(GuiGraphicsExtractor g, FireworkPreset preset, int x, int y, int w, int h) {
        if (preset == null) {
            g.fill(x, y, x + w, y + h, 0xFF040711);
            return;
        }
        String key = "fw:" + preset.id;
        Integer slot = LRU.get(key);
        if (slot == null) {
            pendingWorkThisFrame = true;
            if (!ensureTexture() || frameBudget <= 0) {
                g.fill(x, y, x + w, y + h, 0xFF070B16);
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
            g.fill(x, y, x + w, y + h, 0xFF040711);
            return;
        }
        String key = "pt:" + kind.id;
        Integer slot = LRU.get(key);
        if (slot == null) {
            pendingWorkThisFrame = true;
            if (!ensureTexture() || frameBudget <= 0) {
                g.fill(x, y, x + w, y + h, 0xFF070B16);
                return;
            }
            frameBudget--;
            slot = allocateSlot(key);
            renderParticleTile(kind, slot);
        }
        blitTile(g, slot, x, y, w, h);
    }

    private static void blitTile(GuiGraphicsExtractor g, int slot, int x, int y, int w, int h) {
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
            atlasImage.fillRect(0, 0, ATLAS_SIZE, ATLAS_SIZE, 0xFF040711);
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

    private static void initNightBackdrop(float cx, float cy, int tintRgb) {
        float tr = ((tintRgb >> 16) & 0xFF) / 255f;
        float tg = ((tintRgb >> 8) & 0xFF) / 255f;
        float tb = (tintRgb & 0xFF) / 255f;
        for (int py = 0; py < TILE_H; py++) {
            float vGrad = py / (float) (TILE_H - 1);
            for (int px = 0; px < TILE_W; px++) {
                float dx = (px - cx) / (TILE_W * 0.55f);
                float dy = (py - cy) / (TILE_H * 0.60f);
                float radial = (float) Math.exp(-(dx * dx + dy * dy) * 1.45);
                int idx = py * TILE_W + px;
                BUF_R[idx] = 0.014f + vGrad * 0.020f + radial * (0.040f + tr * 0.085f);
                BUF_G[idx] = 0.022f + vGrad * 0.032f + radial * (0.048f + tg * 0.085f);
                BUF_B[idx] = 0.052f + vGrad * 0.055f + radial * (0.075f + tb * 0.095f);
            }
        }
    }

    private static void splatGlow(double fx, double fy, float r, float g, float b, float radius, float strength) {
        int minX = Math.max(0, (int) Math.floor(fx - radius));
        int maxX = Math.min(TILE_W - 1, (int) Math.ceil(fx + radius));
        int minY = Math.max(0, (int) Math.floor(fy - radius));
        int maxY = Math.min(TILE_H - 1, (int) Math.ceil(fy + radius));
        float invR2 = 1.0f / Math.max(0.22f, radius * radius * 0.40f);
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

    private static void drawSegment(double x0, double y0, double x1, double y1,
            float r0, float g0, float b0, float r1, float g1, float b1, float strength) {
        double dist = Math.hypot(x1 - x0, y1 - y0);
        int steps = Math.max(2, Math.min(18, (int) Math.ceil(dist * 1.4)));
        for (int i = 0; i < steps; i++) {
            float t = i / (float) Math.max(1, steps - 1);
            double sx = x0 + (x1 - x0) * t;
            double sy = y0 + (y1 - y0) * t;
            if (sx < -2 || sx >= TILE_W + 2 || sy < -2 || sy >= TILE_H + 2) {
                continue;
            }
            float rr = r0 + (r1 - r0) * t;
            float gg = g0 + (g1 - g0) * t;
            float bb = b0 + (b1 - b0) * t;
            splatGlow(sx, sy, rr, gg, bb, 1.35f, strength * (0.28f + 0.72f * t));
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
                float r = BUF_R[idx];
                float g = BUF_G[idx];
                float b = BUF_B[idx];
                float maxC = Math.max(r, Math.max(g, b));
                if (maxC <= 1e-5f) {
                    atlasImage.setPixel(ox + px, oy + py, 0xFF040711);
                    continue;
                }
                // Hue-preserving filmic tone map with subtle white-hot specular shoulder
                float mapped = (float) (1.0 - Math.exp(-maxC * 1.32));
                float scale = mapped / maxC;
                float whiteLift = maxC > 1.35f ? Math.min(0.42f, (maxC - 1.35f) * 0.22f) : 0.0f;
                float or = r * scale;
                float og = g * scale;
                float ob = b * scale;
                or = or + (1.0f - or) * whiteLift;
                og = og + (1.0f - og) * whiteLift;
                ob = ob + (1.0f - ob) * whiteLift;
                int ir = clamp255(Math.round(255.0f * or));
                int ig = clamp255(Math.round(255.0f * og));
                int ib = clamp255(Math.round(255.0f * ob));
                atlasImage.setPixel(ox + px, oy + py, 0xFF000000 | (ir << 16) | (ig << 8) | ib);
            }
        }
        dirty = true;
    }

    private static void renderFireworkTile(FireworkPreset preset, int slot) {
        FireworkPhysicsProfile prof = FireworkPhysicsProfile.of(preset.family);
        float centerY = prof.behavior == FireworkPhysicsProfile.Behavior.GROUND_JET
                ? TILE_H * 0.84f
                : (prof.behavior == FireworkPhysicsProfile.Behavior.WATERFALL ? TILE_H * 0.22f
                : (prof.behavior == FireworkPhysicsProfile.Behavior.WILLOW ? TILE_H * 0.42f : TILE_H * 0.48f));
        float centerX = TILE_W * 0.5f;
        initNightBackdrop(centerX, centerY, ColorUtil.vivid(preset.color1, 0.40));

        try {
            if (prof.behavior == FireworkPhysicsProfile.Behavior.GROUND_JET) {
                renderGroundJetTile(preset, prof, centerX, centerY);
            } else if (preset.family == FireworkFamily.WATERFALL) {
                renderWaterfallTile(preset, prof, centerX, centerY);
            } else {
                renderAerialShellTile(preset, prof, centerX, centerY);
            }
        } catch (RuntimeException ignored) {
            // Backdrop remains clean on failure.
        }
        flushBufferToSlot(slot);
    }

    private static void renderGroundJetTile(FireworkPreset preset, FireworkPhysicsProfile prof, float cx, float cy) {
        Random rnd = new Random(preset.id.hashCode() * 31L + 7L);
        int c1 = ColorUtil.vivid(preset.color1, 0.45);
        int c2 = ColorUtil.vivid(preset.color2, 0.45);
        float c1r = ((c1 >> 16) & 0xFF) / 255f;
        float c1g = ((c1 >> 8) & 0xFF) / 255f;
        float c1b = (c1 & 0xFF) / 255f;
        float cone = preset.family == FireworkFamily.MINE ? 0.52f : 0.28f;
        splatGlow(cx, cy, 1.0f, 0.94f, 0.76f, 6.0f, 0.90f);
        for (int i = 0; i < 64; i++) {
            double ang = (i / 64.0) * Math.PI * 2.0;
            double spread = (rnd.nextDouble() * 2.0 - 1.0) * cone * Math.cos(ang);
            double up = 0.72 + rnd.nextDouble() * 0.42;
            double vx = spread * 4.4;
            double vy = -up * 6.8;
            double px = cx;
            double py = cy;
            float rr = i % 3 == 0 ? 1.0f : c1r;
            float gg = i % 3 == 0 ? 0.88f : c1g;
            float bb = i % 3 == 0 ? 0.55f : c1b;
            for (int t = 0; t < 12; t++) {
                double nx = px + vx;
                double ny = py + vy;
                vx *= 0.93;
                vy = vy * 0.93 + 0.52;
                drawSegment(px, py, nx, ny, 1.0f, 0.80f, 0.36f, rr, gg, bb, 0.13f);
                px = nx;
                py = ny;
            }
            splatGlow(px, py, rr + 0.25f, gg + 0.20f, bb + 0.15f, 1.8f, 0.55f);
        }
        int mid = ColorUtil.lerp(c1, c2, 0.5);
        splatGlow(cx, cy - 6, ((mid >> 16) & 0xFF) / 255f, ((mid >> 8) & 0xFF) / 255f, (mid & 0xFF) / 255f, 9.0f, 0.28f);
    }

    private static void renderWaterfallTile(FireworkPreset preset, FireworkPhysicsProfile prof, float cx, float cy) {
        int c1 = ColorUtil.vivid(preset.color1, 0.45);
        float r = ((c1 >> 16) & 0xFF) / 255f;
        float g = ((c1 >> 8) & 0xFF) / 255f;
        float b = (c1 & 0xFF) / 255f;
        Random rnd = new Random(preset.id.hashCode() * 17L + 3L);
        for (int i = 0; i < 38; i++) {
            double x = cx + ((i / 37.0) - 0.5) * (TILE_W * 0.72);
            double y0 = cy + (rnd.nextDouble() - 0.5) * 4.0;
            double len = 34.0 + rnd.nextDouble() * 18.0;
            drawSegment(x, y0, x + (rnd.nextDouble() - 0.5) * 3.0, y0 + len,
                    1.0f, 0.92f, 0.65f, r, g, b, 0.18f);
            splatGlow(x, y0 + len, r + 0.2f, g + 0.2f, b + 0.2f, 1.9f, 0.62f);
        }
    }

    private static void renderAerialShellTile(FireworkPreset preset, FireworkPhysicsProfile prof, float cx, float cy) {
        Scene scene = preset.buildScene(1.0, 0.0);
        double maxAbs = 0.001;
        int totalSeeds = 0;
        for (Layer l : scene.layers) {
            if (l.customSeeds == null) {
                continue;
            }
            totalSeeds += l.customSeeds.size();
            for (Seed s : l.customSeeds) {
                maxAbs = Math.max(maxAbs, Math.max(Math.abs(s.x()), Math.max(Math.abs(s.y()), Math.abs(s.z()))));
            }
        }
        int targetStars = preset.family == FireworkFamily.PALM ? 16 : 220;
        int stride = Math.max(1, totalSeeds / targetStars);
        double normRadius = TILE_H * (prof.behavior == FireworkPhysicsProfile.Behavior.WILLOW ? 0.36 : 0.41);

        // White-gold ignition flash core
        int c1 = ColorUtil.vivid(preset.color1, 0.45);
        float c1r = ((c1 >> 16) & 0xFF) / 255f;
        float c1g = ((c1 >> 8) & 0xFF) / 255f;
        float c1b = (c1 & 0xFF) / 255f;
        splatGlow(cx, cy, c1r, c1g, c1b, 14.0f, 0.16f);
        splatGlow(cx, cy, 1.0f, 0.96f, 0.85f, 4.2f, 0.85f);

        // Physics simulation factor mapped to tile coordinates
        boolean hasHeavyTrails = prof.trailRate >= 0.45 || prof.behavior == FireworkPhysicsProfile.Behavior.WILLOW;
        boolean willowDroop = prof.behavior == FireworkPhysicsProfile.Behavior.WILLOW;
        int steps = willowDroop ? 15 : 12;
        double gravPx = prof.gravity * (willowDroop ? 13.5 : 4.2);
        double drag = prof.linearDrag;
        double sumWeight = 0.0;
        double wPow = 1.0;
        for (int t = 0; t < steps; t++) {
            sumWeight += wPow;
            wPow *= drag;
        }
        double velScale = normRadius / Math.max(1.0, sumWeight);

        Random rnd = new Random(preset.id.hashCode() * 59L + 11L);
        int seen = 0;
        float trailStrength = hasHeavyTrails ? Math.min(0.24f, 22.0f / Math.max(36, totalSeeds / stride)) : 0.09f;
        float headStrength = Math.max(0.45f, Math.min(1.15f, 125.0f / Math.max(36, totalSeeds / stride)));

        for (Layer l : scene.layers) {
            List<Seed> seeds = l.customSeeds;
            if (seeds == null || seeds.isEmpty()) {
                continue;
            }
            for (Seed s : seeds) {
                if ((seen++ % stride) != 0) {
                    continue;
                }
                double dx = s.x() / maxAbs;
                double dy = s.y() / maxAbs;
                double dz = s.z() / maxAbs;
                double vx = -dx * velScale;
                double vy = -dy * velScale;
                double px = cx + (hasHeavyTrails ? vx * 0.25 : vx * sumWeight * 0.65);
                double py = cy + (hasHeavyTrails ? vy * 0.25 : vy * sumWeight * 0.65);

                float r = Math.max(0f, Math.min(1f, s.r()));
                float g = Math.max(0f, Math.min(1f, s.g()));
                float b = Math.max(0f, Math.min(1f, s.b()));
                float tr = prof.trailWarmGold ? 1.0f : r * 0.85f + 0.15f;
                float tg = prof.trailWarmGold ? 0.72f : g * 0.78f + 0.12f;
                float tb = prof.trailWarmGold ? 0.26f : b * 0.72f + 0.10f;

                if (hasHeavyTrails || prof.behavior == FireworkPhysicsProfile.Behavior.CROSSETTE) {
                    double curVx = vx;
                    double curVy = vy;
                    double x = cx;
                    double y = cy;
                    for (int t = 0; t < steps; t++) {
                        double nx = x + curVx;
                        double ny = y + curVy;
                        curVx *= drag;
                        curVy = curVy * drag + gravPx;
                        if (t >= 1) {
                            drawSegment(x, y, nx, ny, tr, tg, tb, r, g, b, trailStrength * (0.45f + 0.55f * t / steps));
                        }
                        x = nx;
                        y = ny;
                        if (prof.behavior == FireworkPhysicsProfile.Behavior.CROSSETTE && t == steps - 4) {
                            double sp = 3.8;
                            drawSegment(x, y, x + sp, y, r, g, b, 1f, 0.96f, 0.85f, trailStrength * 1.15f);
                            drawSegment(x, y, x - sp, y, r, g, b, 1f, 0.96f, 0.85f, trailStrength * 1.15f);
                            drawSegment(x, y, x, y + sp, r, g, b, 1f, 0.96f, 0.85f, trailStrength * 1.15f);
                            drawSegment(x, y, x, y - sp, r, g, b, 1f, 0.96f, 0.85f, trailStrength * 1.15f);
                        }
                    }
                    px = x;
                    py = y;
                } else {
                    px = cx + vx * sumWeight;
                    py = cy + vy * sumWeight + gravPx * steps * 2.6;
                    drawSegment(cx + vx * sumWeight * 0.65, cy + vy * sumWeight * 0.65, px, py,
                            tr * 0.5f, tg * 0.5f, tb * 0.5f, r, g, b, trailStrength);
                }

                if (px < -4 || px >= TILE_W + 4 || py < -4 || py >= TILE_H + 4) {
                    continue;
                }
                float depthBoost = (float) (0.75 + 0.35 * ((dz + 1.0) * 0.5));
                splatGlow(px, py, r, g, b, 2.05f, headStrength * 0.58f * depthBoost);
                splatGlow(px, py, Math.min(1f, r + 0.38f), Math.min(1f, g + 0.38f), Math.min(1f, b + 0.38f),
                        0.95f, headStrength * 0.85f * depthBoost);

                if (prof.behavior == FireworkPhysicsProfile.Behavior.STROBE && (seen & 3) == 0) {
                    splatGlow(px, py, 1f, 1f, 1f, 1.55f, headStrength * 0.95f);
                } else if (prof.behavior == FireworkPhysicsProfile.Behavior.CRACKLE && rnd.nextFloat() < 0.32f) {
                    splatGlow(px + (rnd.nextDouble() - 0.5) * 4.0, py + (rnd.nextDouble() - 0.5) * 4.0,
                            1.0f, 0.88f, 0.52f, 1.1f, headStrength * 0.72f);
                }
            }
        }
    }

    private static void renderParticleTile(PresetKind kind, int slot) {
        initNightBackdrop(TILE_W * 0.5f, TILE_H * 0.5f, 0x3878C8);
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
                double scale = (TILE_W * 0.38) / maxSpan;
                double cx = TILE_W * 0.5;
                double cy = TILE_H * 0.5;
                float boost = Math.max(0.35f, Math.min(0.92f, 125.0f / seeds.size()));

                for (int i = 0; i < seeds.size(); i++) {
                    double sx = cx + pxArr[i] * scale;
                    double sy = cy - pyArr[i] * scale;
                    double depth = 0.72 + 0.38 * ((pzArr[i] / maxSpan + 1.0) * 0.5);
                    double t = i / (double) Math.max(1, seeds.size() - 1);
                    int rgb = ColorUtil.hsv((kind.ordinal() * 47.0 + t * 240.0) % 360.0, 0.78, 1.0);
                    float r = (float) (((rgb >> 16) & 0xFF) / 255.0 * depth);
                    float g = (float) (((rgb >> 8) & 0xFF) / 255.0 * depth);
                    float b = (float) ((rgb & 0xFF) / 255.0 * depth);
                    splatGlow(sx, sy, r, g, b, 2.5f, boost);
                    splatGlow(sx, sy, Math.min(1f, r + 0.22f), Math.min(1f, g + 0.22f), Math.min(1f, b + 0.22f), 1.0f, boost * 0.78f);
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
