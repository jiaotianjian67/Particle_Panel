// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.particlepanel.panel.ColorUtil;
import com.particlepanel.panel.FireworkFamily;
import com.particlepanel.panel.FireworkPreset;
import com.particlepanel.panel.Layer;
import com.particlepanel.panel.PresetKind;
import com.particlepanel.panel.Scene;
import com.particlepanel.panel.Seed;
import com.particlepanel.panel.ShapeGen;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Real-time high-resolution animated 3D preview renderer for both particle presets and
 * firework shells inside gallery modals. Supports smooth click-drag 3D orbit rotation per
 * card and double-click camera reset while reusing a single pre-baked glow sprite and
 * pooled 3D point clouds for zero per-frame allocation.
 */
public final class InteractivePresetPreview {
    private static final int GLOW_SIZE = 32;
    private static final Identifier GLOW_TEX_ID = Identifier.fromNamespaceAndPath("particlepanel", "preview_glow_sprite");
    private static final int MAX_FIREWORK_MODELS = 64;

    private static final class CardCamera {
        float yaw = 0.48f;
        float pitch = 0.34f;
        boolean manual;
        int cardIdx;
    }

    private static final class CardHit {
        final String key;
        final int x, y, w, h;

        CardHit(String key, int x, int y, int w, int h) {
            this.key = key;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }

    private static final class ParticleModel {
        final float[] x;
        final float[] y;
        final float[] z;
        final float[] phase;
        final int[] rgb;

        ParticleModel(float[] x, float[] y, float[] z, float[] phase, int[] rgb) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.phase = phase;
            this.rgb = rgb;
        }
    }

    private static final class FireworkModel {
        final float[] dirX;
        final float[] dirY;
        final float[] dirZ;
        final float[] layerDelay;
        final float[] grav;
        final float[] twinkle;
        final int[] rgb;
        final int mainColor;
        final boolean groundUpward;
        final boolean staggered;

        FireworkModel(float[] dirX, float[] dirY, float[] dirZ, float[] layerDelay,
                float[] grav, float[] twinkle, int[] rgb, int mainColor, boolean groundUpward, boolean staggered) {
            this.dirX = dirX;
            this.dirY = dirY;
            this.dirZ = dirZ;
            this.layerDelay = layerDelay;
            this.grav = grav;
            this.twinkle = twinkle;
            this.rgb = rgb;
            this.mainColor = mainColor;
            this.groundUpward = groundUpward;
            this.staggered = staggered;
        }
    }

    private static LinearDynamicTexture glowTexture;
    private static boolean glowRegistered;
    private static double frameNowSec;

    private static final Map<PresetKind, ParticleModel> PARTICLE_MODELS = new HashMap<>();
    private static final LinkedHashMap<String, FireworkModel> FIREWORK_MODELS =
            new LinkedHashMap<>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, FireworkModel> eldest) {
                    return size() > MAX_FIREWORK_MODELS;
                }
            };

    private static final Map<String, CardCamera> CAMERAS = new HashMap<>();
    private static final List<CardHit> HITS = new ArrayList<>();

    private static String activeDragKey;
    private static double lastDragX;
    private static double lastDragY;

    private InteractivePresetPreview() {
    }

    public static void beginGalleryRender() {
        HITS.clear();
        frameNowSec = System.nanoTime() * 1.0e-9;
    }

    public static boolean isDragging() {
        return activeDragKey != null;
    }

    public static void resetDrag() {
        activeDragKey = null;
    }

    public static boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        if (button != 0) {
            return false;
        }
        for (int i = HITS.size() - 1; i >= 0; i--) {
            CardHit hit = HITS.get(i);
            if (mx >= hit.x && mx < hit.x + hit.w && my >= hit.y && my < hit.y + hit.h) {
                CardCamera cam = CAMERAS.computeIfAbsent(hit.key, k -> new CardCamera());
                if (doubleClick) {
                    cam.manual = false;
                    cam.pitch = 0.34f;
                    activeDragKey = null;
                    return true;
                }
                if (!cam.manual) {
                    double now = frameNowSec > 0.0 ? frameNowSec : System.nanoTime() * 1.0e-9;
                    double speed = hit.key.startsWith("fw:") ? 0.58 : 0.85;
                    double mult = hit.key.startsWith("fw:") ? 0.55 : 0.72;
                    cam.yaw = (float) (now * speed + cam.cardIdx * mult);
                    cam.manual = true;
                }
                activeDragKey = hit.key;
                lastDragX = mx;
                lastDragY = my;
                return true;
            }
        }
        return false;
    }

    public static boolean mouseDragged(double mx, double my) {
        if (activeDragKey == null) {
            return false;
        }
        CardCamera cam = CAMERAS.computeIfAbsent(activeDragKey, k -> new CardCamera());
        double dx = mx - lastDragX;
        double dy = my - lastDragY;
        lastDragX = mx;
        lastDragY = my;
        cam.yaw += (float) (dx * 0.016);
        cam.pitch = Math.max(-1.35f, Math.min(1.35f, cam.pitch + (float) (dy * 0.014)));
        cam.manual = true;
        return true;
    }

    public static void mouseReleased() {
        activeDragKey = null;
    }

    public static void drawParticle(GuiGraphicsExtractor g, Font font, PresetKind kind, int cardIndex,
            int x, int y, int w, int h, boolean cardHovered) {
        if (kind == null || w <= 4 || h <= 4) {
            return;
        }
        String key = "pt:" + kind.id;
        HITS.add(new CardHit(key, x, y, w, h));
        CardCamera cam = CAMERAS.computeIfAbsent(key, k -> new CardCamera());
        cam.cardIdx = cardIndex;

        boolean dragging = key.equals(activeDragKey);
        UiThemeConfig cfg = Ui.theme();
        g.fillGradient(x, y, x + w, y + h, 0xFF060A14, 0xFF0E1629);
        RoundedRectRenderer.drawBorder(g, x, y, w, h, Math.min(4, cfg.innerRadius(cfg.panelRadius())),
                dragging ? cfg.accent() : (cardHovered ? cfg.borderHover() : 0x552E3A52));

        if (!ensureGlowTexture()) {
            return;
        }

        double now = frameNowSec > 0.0 ? frameNowSec : System.nanoTime() * 1.0e-9;
        float yaw = cam.manual ? cam.yaw : (float) (now * 0.85 + cardIndex * 0.72);
        float pitch = cam.pitch;

        ParticleModel model = PARTICLE_MODELS.computeIfAbsent(kind, InteractivePresetPreview::buildParticleModel);

        g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
        double scalePx = Math.min(w * 0.42, h * 0.45);
        double cx = x + w * 0.5;
        double cy = y + h * 0.52;

        drawFloorRing(g, (int) Math.round(cx), (int) Math.round(cy), yaw, pitch, scalePx, 0.85f, -0.82f, 3.1f);

        g.pose().pushMatrix();
        g.pose().translate((float) cx, (float) cy);
        g.pose().scale(0.25f, 0.25f);

        float cosY = (float) Math.cos(yaw);
        float sinY = (float) Math.sin(yaw);
        float cosP = (float) Math.cos(pitch);
        float sinP = (float) Math.sin(pitch);

        int n = model.x.length;
        for (int i = 0; i < n; i++) {
            float pulse = 1.0f + 0.045f * (float) Math.sin(now * 3.0 + model.phase[i]);
            float px = model.x[i] * pulse;
            float py = model.y[i] * pulse;
            float pz = model.z[i] * pulse;

            float rx = px * cosY - pz * sinY;
            float rz = px * sinY + pz * cosY;
            float ry = py * cosP - rz * sinP;
            float tz = py * sinP + rz * cosP;

            float depth = 2.9f / Math.max(1.1f, 2.9f - tz * 0.75f);
            float sx4 = (float) (rx * scalePx * depth * 4.0);
            float sy4 = (float) (-ry * scalePx * depth * 4.0);

            float alphaF = Math.max(0.38f, Math.min(1.0f, 0.65f + tz * 0.35f));
            int alpha = (int) (alphaF * 245f);
            int size4 = Math.max(7, Math.min(14, Math.round(9.5f * depth)));
            int half = size4 / 2;
            int rgb = tz > 0.15f ? ColorUtil.lerp(model.rgb[i], 0xFFFFFF, 0.18) : model.rgb[i];
            int col = (alpha << 24) | (rgb & 0xFFFFFF);

            g.blit(RenderPipelines.GUI_TEXTURED, GLOW_TEX_ID,
                    Math.round(sx4) - half, Math.round(sy4) - half,
                    0f, 0f, size4, size4, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, col);
        }
        g.pose().popMatrix();

        drawMiniAxisGizmo(g, x + 10, y + h - 10, yaw, pitch);
        drawInteractiveHint(g, font, x, y, w, h, cam.manual, cardHovered || dragging);
        g.disableScissor();
    }

    public static void drawFirework(GuiGraphicsExtractor g, Font font, FireworkPreset preset, int cardIndex,
            int x, int y, int w, int h, boolean cardHovered) {
        if (preset == null || w <= 4 || h <= 4) {
            return;
        }
        String key = "fw:" + preset.id;
        HITS.add(new CardHit(key, x, y, w, h));
        CardCamera cam = CAMERAS.computeIfAbsent(key, k -> new CardCamera());
        cam.cardIdx = cardIndex;

        boolean dragging = key.equals(activeDragKey);
        UiThemeConfig cfg = Ui.theme();
        g.fillGradient(x, y, x + w, y + h, 0xFF050812, 0xFF0D1426);
        RoundedRectRenderer.drawBorder(g, x, y, w, h, Math.min(4, cfg.innerRadius(cfg.panelRadius())),
                dragging ? cfg.accent() : (cardHovered ? cfg.borderHover() : 0x552E3A52));

        if (!ensureGlowTexture()) {
            return;
        }

        double now = frameNowSec > 0.0 ? frameNowSec : System.nanoTime() * 1.0e-9;
        float yaw = cam.manual ? cam.yaw : (float) (now * 0.58 + cardIndex * 0.55);
        float pitch = cam.pitch;
        FireworkModel model = FIREWORK_MODELS.computeIfAbsent(preset.id, id -> buildFireworkModel(preset));

        double cycleSec = 2.65;
        double phase = ((now + cardIndex * 0.43) % cycleSec) / cycleSec;

        g.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
        double scalePx = Math.min(w * 0.44, h * 0.47);
        double cx = x + w * 0.5;
        double cy = y + h * 0.51;

        drawFloorRing(g, (int) Math.round(cx), (int) Math.round(cy), yaw, pitch, scalePx, 0.90f, -0.92f, 3.1f);

        g.pose().pushMatrix();
        g.pose().translate((float) cx, (float) cy);
        g.pose().scale(0.25f, 0.25f);

        float cosY = (float) Math.cos(yaw);
        float sinY = (float) Math.sin(yaw);
        float cosP = (float) Math.cos(pitch);
        float sinP = (float) Math.sin(pitch);

        // If user is actively dragging a shell card, hold phase in peak burst so 3D inspection is clear
        if (dragging && (phase < 0.20 || phase > 0.88)) {
            phase = 0.50;
        }

        if (phase < 0.13 && !model.groundUpward) {
            // Launch phase: glowing trail rising from ground ring toward burst center
            double t = phase / 0.13;
            double ease = 1.0 - Math.pow(1.0 - t, 1.8);
            double headY = -0.92 + ease * 0.94;
            for (int k = 0; k < 6; k++) {
                double ty = headY - k * 0.095;
                if (ty < -1.0) {
                    continue;
                }
                float ry = (float) (ty * cosP);
                float tz = (float) (ty * sinP);
                float depth = 3.1f / Math.max(1.1f, 3.1f - tz * 0.7f);
                int sy4 = Math.round((float) (-ry * scalePx * depth * 4.0));
                float fade = 1.0f - k * 0.16f;
                int size4 = k == 0 ? 18 : Math.max(7, 14 - k * 2);
                int alpha = Math.max(40, Math.min(255, Math.round(fade * 240)));
                int colRgb = k == 0 ? 0xFFF3D4 : (k < 3 ? 0xFFB84D : model.mainColor);
                g.blit(RenderPipelines.GUI_TEXTURED, GLOW_TEX_ID,
                        -size4 / 2, sy4 - size4 / 2,
                        0f, 0f, size4, size4, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE,
                        (alpha << 24) | (colRgb & 0xFFFFFF));
            }
        } else {
            double rawBurst = model.groundUpward ? (phase / 0.97) : ((phase - 0.13) / 0.87);
            double u = Math.max(0.0, Math.min(1.0, rawBurst));

            // Sharp center flash bloom at ignition
            if (u < 0.14) {
                float flashA = (float) Math.sin((u / 0.14) * Math.PI) * 0.82f;
                int size4 = Math.round(36f * (0.5f + (float) u * 2.0f));
                int alpha = Math.max(0, Math.min(255, Math.round(flashA * 255f)));
                int flashCol = (alpha << 24) | ColorUtil.lerp(0xFFFFFF, model.mainColor, 0.35);
                float by = model.groundUpward ? -0.90f : 0.0f;
                float ry = by * cosP;
                float depth = 3.1f / Math.max(1.2f, 3.1f - (by * sinP) * 0.7f);
                int sy4 = Math.round((float) (-ry * scalePx * depth * 4.0));
                g.blit(RenderPipelines.GUI_TEXTURED, GLOW_TEX_ID,
                        -size4 / 2, sy4 - size4 / 2,
                        0f, 0f, size4, size4, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, flashCol);
            }

            int n = model.dirX.length;
            float baseOriginY = model.groundUpward ? -0.90f : 0.02f;
            float commonSpread = !model.staggered ? (float) (1.0 - Math.exp(-u * 4.1)) : 0f;
            float commonSpPrev = (!model.staggered && u > 0.08) ? (float) (1.0 - Math.exp(-Math.max(0.0, u - 0.065) * 4.1)) : 0f;
            float commonU2 = (float) (u * u);
            float commonUPrev2 = (float) (Math.max(0.0, u - 0.065) * Math.max(0.0, u - 0.065));

            for (int i = 0; i < n; i++) {
                double lu;
                float spread;
                float spPrev;
                float lu2;
                float luPrev2;
                if (!model.staggered) {
                    lu = u;
                    spread = commonSpread;
                    spPrev = commonSpPrev;
                    lu2 = commonU2;
                    luPrev2 = commonUPrev2;
                } else {
                    lu = (u - model.layerDelay[i]) / Math.max(0.25, 1.0 - model.layerDelay[i]);
                    if (lu <= 0.0 || lu >= 1.0) {
                        continue;
                    }
                    spread = (float) (1.0 - Math.exp(-lu * 4.1));
                    double luPrev = Math.max(0.0, lu - 0.065);
                    spPrev = lu > 0.08 && lu < 0.58 ? (float) (1.0 - Math.exp(-luPrev * 4.1)) : 0f;
                    lu2 = (float) (lu * lu);
                    luPrev2 = (float) (luPrev * luPrev);
                }

                double fade = lu < 0.70 ? 1.0 : Math.max(0.18, 1.0 - (lu - 0.70) / 0.30);
                if (model.twinkle[i] > 0.25f) {
                    double tw = 0.55 + 0.45 * Math.sin(now * 26.0 + i * 2.3);
                    fade *= (1.0 - model.twinkle[i] * 0.55) + tw * model.twinkle[i] * 0.55;
                }

                float px = model.dirX[i] * spread;
                float py = baseOriginY + model.dirY[i] * spread - model.grav[i] * lu2;
                float pz = model.dirZ[i] * spread;

                float rx = px * cosY - pz * sinY;
                float rz = px * sinY + pz * cosY;
                float ry = py * cosP - rz * sinP;
                float tz = py * sinP + rz * cosP;

                float depth = 3.0f / Math.max(1.1f, 3.0f - tz * 0.72f);
                float sx4 = (float) (rx * scalePx * depth * 4.0);
                float sy4 = (float) (-ry * scalePx * depth * 4.0);

                double depthAlpha = fade * Math.max(0.40, Math.min(1.0, 0.72 + tz * 0.28));
                int alpha = Math.max(0, Math.min(255, (int) Math.round(depthAlpha * 250.0)));
                if (alpha <= 8) {
                    continue;
                }

                int starRgb = tz > 0.15f ? ColorUtil.lerp(model.rgb[i], 0xFFFFFF, 0.18) : model.rgb[i];

                // Subtle motion trail ghost only on every 2nd star during mid-expansion
                if ((i & 1) == 0 && lu > 0.08 && lu < 0.58) {
                    float px0 = model.dirX[i] * spPrev;
                    float py0 = baseOriginY + model.dirY[i] * spPrev - model.grav[i] * luPrev2;
                    float pz0 = model.dirZ[i] * spPrev;
                    float rx0 = px0 * cosY - pz0 * sinY;
                    float rz0 = px0 * sinY + pz0 * cosY;
                    float ry0 = py0 * cosP - rz0 * sinP;
                    float tz0 = py0 * sinP + rz0 * cosP;
                    float depth0 = 3.0f / Math.max(1.1f, 3.0f - tz0 * 0.72f);
                    float sx0 = (float) (rx0 * scalePx * depth0 * 4.0);
                    float sy0 = (float) (-ry0 * scalePx * depth0 * 4.0);
                    int tAlpha = Math.max(0, Math.round(alpha * 0.38f));
                    int tSize = Math.max(6, Math.round(8.5f * depth0));
                    g.blit(RenderPipelines.GUI_TEXTURED, GLOW_TEX_ID,
                            Math.round((sx4 + sx0) * 0.5f) - tSize / 2,
                            Math.round((sy4 + sy0) * 0.5f) - tSize / 2,
                            0f, 0f, tSize, tSize, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE,
                            (tAlpha << 24) | (starRgb & 0xFFFFFF));
                }

                int size4 = Math.max(7, Math.min(14, Math.round((10.5f - (float) lu * 2.5f) * depth)));
                g.blit(RenderPipelines.GUI_TEXTURED, GLOW_TEX_ID,
                        Math.round(sx4) - size4 / 2, Math.round(sy4) - size4 / 2,
                        0f, 0f, size4, size4, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE, GLOW_SIZE,
                        (alpha << 24) | (starRgb & 0xFFFFFF));
            }
        }
        g.pose().popMatrix();

        drawMiniAxisGizmo(g, x + 10, y + h - 10, yaw, pitch);
        drawInteractiveHint(g, font, x, y, w, h, cam.manual, cardHovered || dragging);
        g.disableScissor();
    }

    private static void drawFloorRing(GuiGraphicsExtractor g, int cx, int cy, float yaw, float pitch, double scalePx,
            float ringR, float ringY, float camDist) {
        float cosY = (float) Math.cos(yaw);
        float sinY = (float) Math.sin(yaw);
        float cosP = (float) Math.cos(pitch);
        float sinP = (float) Math.sin(pitch);
        for (int i = 0; i < 8; i++) {
            double ang = (i / 8.0) * Math.PI * 2.0;
            float px = (float) (Math.cos(ang) * ringR);
            float pz = (float) (Math.sin(ang) * ringR);
            float rx = px * cosY - pz * sinY;
            float rz = px * sinY + pz * cosY;
            float ry = ringY * cosP - rz * sinP;
            float tz = ringY * sinP + rz * cosP;
            float depth = camDist / Math.max(1.1f, camDist - tz * 0.65f);
            int sx = cx + Math.round((float) (rx * scalePx * depth));
            int sy = cy + Math.round((float) (-ry * scalePx * depth));
            g.fill(sx, sy, sx + 1, sy + 1, 0x44647B9E);
        }
    }

    private static void drawMiniAxisGizmo(GuiGraphicsExtractor g, int ox, int oy, float yaw, float pitch) {
        float cosY = (float) Math.cos(yaw);
        float sinY = (float) Math.sin(yaw);
        float cosP = (float) Math.cos(pitch);
        float sinP = (float) Math.sin(pitch);
        float len = 6.0f;

        drawAxisTick(g, ox, oy, cosY * len, -sinY * sinP * len, 0xAAC85C5C);
        drawAxisTick(g, ox, oy, 0f, -cosP * len, 0xAA63AD6E);
        drawAxisTick(g, ox, oy, -sinY * len, -cosY * sinP * len, 0xAA5A86C2);
    }

    private static void drawAxisTick(GuiGraphicsExtractor g, int ox, int oy, float dx, float dy, int col) {
        int steps = 5;
        for (int i = 1; i <= steps; i++) {
            float t = i / (float) steps;
            int px = Math.round(ox + dx * t);
            int py = Math.round(oy + dy * t);
            g.fill(px, py, px + 1, py + 1, col);
        }
    }

    private static void drawInteractiveHint(GuiGraphicsExtractor g, Font font,
            int x, int y, int w, int h, boolean manual, boolean show) {
        if (!show) {
            return;
        }
        String hint = manual ? "双击复位" : "拖拽3D旋转";
        int hw = Ui.textWidth(font, hint) + 6;
        int hh = Math.max(9, Ui.lineHeight(font) + 2);
        int hx = x + w - hw - 3;
        int hy = y + h - hh - 3;
        g.fill(hx, hy, hx + hw, hy + hh, 0xAA080B14);
        Ui.text(g, font, hint, hx + 3, hy + 1, manual ? 0xFF9AC4F8 : 0xFFB8C7DC);
    }

    private static ParticleModel buildParticleModel(PresetKind kind) {
        Layer layer = new Layer(kind);
        layer.scale = 1.0;
        layer.count = Math.min(360, Math.max(180, kind.count));
        List<Seed> seeds = ShapeGen.generate(layer, new Random(kind.ordinal() * 31337L + 7L));
        int count = Math.min(128, seeds.size());
        if (count == 0) {
            return new ParticleModel(new float[0], new float[0], new float[0], new float[0], new int[0]);
        }

        double maxR = 0.001;
        for (Seed s : seeds) {
            double r = Math.sqrt(s.x() * s.x() + s.y() * s.y() + s.z() * s.z());
            if (r > maxR) {
                maxR = r;
            }
        }

        float[] xs = new float[count];
        float[] ys = new float[count];
        float[] zs = new float[count];
        float[] phases = new float[count];
        int[] rgbs = new int[count];
        for (int idx = 0; idx < count; idx++) {
            int si = Math.min(seeds.size() - 1, (int) ((idx * (long) seeds.size()) / count));
            Seed s = seeds.get(si);
            xs[idx] = (float) (s.x() / maxR);
            ys[idx] = (float) (s.y() / maxR);
            zs[idx] = (float) (s.z() / maxR);
            phases[idx] = (float) ((si / (double) Math.max(1, seeds.size())) * Math.PI * 2.0);
            double t = si / (double) Math.max(1, seeds.size() - 1);
            rgbs[idx] = ColorUtil.hsv((kind.ordinal() * 47.0 + t * 240.0) % 360.0, 0.78, 1.0);
        }
        return new ParticleModel(xs, ys, zs, phases, rgbs);
    }

    private static FireworkModel buildFireworkModel(FireworkPreset preset) {
        Scene scene = preset.buildScene(1.0, 0.0);
        List<Seed> allSeeds = new ArrayList<>();
        List<Integer> seedLayers = new ArrayList<>();
        for (int li = 0; li < scene.layers.size(); li++) {
            Layer l = scene.layers.get(li);
            if (l.customSeeds == null || l.customSeeds.isEmpty()) {
                continue;
            }
            for (Seed s : l.customSeeds) {
                allSeeds.add(s);
                seedLayers.add(li);
            }
        }
        if (allSeeds.isEmpty()) {
            return new FireworkModel(new float[0], new float[0], new float[0], new float[0],
                    new float[0], new float[0], new int[0], preset.color1, false, false);
        }

        double maxAbs = 0.001;
        for (Seed s : allSeeds) {
            maxAbs = Math.max(maxAbs, Math.max(Math.abs(s.x()), Math.max(Math.abs(s.y()), Math.abs(s.z()))));
        }

        int count = Math.min(112, allSeeds.size());
        FireworkFamily fam = preset.family;
        float baseGrav = switch (fam) {
            case WILLOW, HORSETAIL, PALM, WATERFALL -> 0.42f;
            case VOLCANO, FOUNTAIN, MINE -> 0.34f;
            default -> 0.16f;
        };
        float baseTwinkle = switch (fam) {
            case STROBE, GLITTER, CRACKLE, SWARM, DANDELION -> 0.95f;
            default -> 0.20f;
        };
        boolean staggered = fam == FireworkFamily.MULTI_BREAK || fam == FireworkFamily.DOUBLE_BURST
                || fam == FireworkFamily.TRIPLE_BURST || fam == FireworkFamily.DOUBLE_RING
                || fam == FireworkFamily.TRIPLE_RING || fam == FireworkFamily.PISTIL;
        boolean groundUp = fam == FireworkFamily.VOLCANO || fam == FireworkFamily.FOUNTAIN
                || fam == FireworkFamily.MINE;

        float[] dx = new float[count];
        float[] dy = new float[count];
        float[] dz = new float[count];
        float[] delay = new float[count];
        float[] grav = new float[count];
        float[] twinkle = new float[count];
        int[] rgb = new int[count];

        for (int idx = 0; idx < count; idx++) {
            int si = Math.min(allSeeds.size() - 1, (int) ((idx * (long) allSeeds.size()) / count));
            Seed s = allSeeds.get(si);
            int layerIdx = seedLayers.get(si);
            dx[idx] = (float) (s.x() / maxAbs);
            dy[idx] = groundUp ? (float) (Math.abs(s.y()) / maxAbs * 1.35 + 0.12) : (float) (s.y() / maxAbs);
            dz[idx] = (float) (s.z() / maxAbs);
            delay[idx] = staggered ? Math.min(0.26f, layerIdx * 0.065f) : 0.0f;
            grav[idx] = baseGrav;
            twinkle[idx] = baseTwinkle;
            int r = clamp255(Math.round(s.r() * 255f));
            int gr = clamp255(Math.round(s.g() * 255f));
            int b = clamp255(Math.round(s.b() * 255f));
            rgb[idx] = (r << 16) | (gr << 8) | b;
        }
        return new FireworkModel(dx, dy, dz, delay, grav, twinkle, rgb, preset.color1, groundUp, staggered);
    }

    private static boolean ensureGlowTexture() {
        if (glowRegistered && glowTexture != null) {
            return true;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getTextureManager() == null) {
            return false;
        }
        NativeImage img = new NativeImage(GLOW_SIZE, GLOW_SIZE, true);
        double half = GLOW_SIZE * 0.5;
        for (int py = 0; py < GLOW_SIZE; py++) {
            double dy = (py + 0.5) / half - 1.0;
            for (int px = 0; px < GLOW_SIZE; px++) {
                double dx = (px + 0.5) / half - 1.0;
                double r2 = dx * dx + dy * dy;
                if (r2 >= 1.0) {
                    img.setPixel(px, py, 0);
                    continue;
                }
                double edgeFade = Math.sqrt(Math.max(0.0, 1.0 - r2));
                double a = (0.95 * Math.exp(-r2 * 15.0) + 0.16 * Math.exp(-r2 * 5.0)) * edgeFade;
                if (r2 < 0.09) {
                    a = Math.max(a, 0.96);
                }
                int ia = clamp255((int) Math.round(Math.min(1.0, Math.max(0.0, a)) * 255.0));
                img.setPixel(px, py, ia == 0 ? 0 : ((ia << 24) | 0xFFFFFF));
            }
        }
        glowTexture = new LinearDynamicTexture("particlepanel_preview_glow", img);
        glowTexture.upload();
        client.getTextureManager().register(GLOW_TEX_ID, glowTexture);
        glowRegistered = true;
        return true;
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
