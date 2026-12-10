// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Supersampled system TrueType font renderer backed by a cached white-alpha
 * {@link LinearDynamicTexture} atlas. Uses the OS default UI font by default and
 * switches live when the user picks another installed font or falls back to
 * Minecraft's built-in font.
 */
public final class SystemFontRenderer {
    private static final int ATLAS_SIZE = 1024;
    private static final float LOGICAL_FONT_SIZE = 8.75f;
    private static final Identifier ATLAS_ID = Identifier.fromNamespaceAndPath("particlepanel", "system_font_atlas");

    private static final class Entry {
        final int u;
        final int v;
        final int physW;
        final int physH;
        final int logicalW;
        final int logicalH;
        final int drawOffsetY;

        Entry(int u, int v, int physW, int physH, int logicalW, int logicalH, int drawOffsetY) {
            this.u = u;
            this.v = v;
            this.physW = physW;
            this.physH = physH;
            this.logicalW = logicalW;
            this.logicalH = logicalH;
            this.drawOffsetY = drawOffsetY;
        }
    }

    private static LinearDynamicTexture texture;
    private static NativeImage atlasImage;
    private static boolean textureRegistered;
    private static boolean dirty;
    private static boolean awtUnavailable;

    private static final Map<String, Entry> CACHE = new HashMap<>();
    private static final Map<String, Integer> WIDTH_CACHE = new HashMap<>();

    private static String activeFamilyKey = "";
    private static int activeOversample = 2;
    private static java.awt.Font awtFont;
    private static FontMetrics scratchMetrics;
    private static BufferedImage scratchImg;
    private static Graphics2D scratchG2;

    private static int packX = 1;
    private static int packY = 1;
    private static int rowHeight = 0;

    private SystemFontRenderer() {
    }

    public static boolean useSystemFont() {
        if (awtUnavailable) {
            return false;
        }
        String fam = UiThemeConfig.get().fontFamily();
        return !"MINECRAFT".equalsIgnoreCase(fam);
    }

    public static int width(Font fallback, String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        if (!useSystemFont()) {
            return fallback == null ? text.length() * 6 : fallback.width(text);
        }
        if (!ensureFontState()) {
            return fallback == null ? text.length() * 6 : fallback.width(text);
        }
        Integer cached = WIDTH_CACHE.get(text);
        if (cached != null) {
            return cached;
        }
        int w = Math.max(1, (int) Math.ceil(scratchMetrics.stringWidth(text) / (double) activeOversample));
        if (WIDTH_CACHE.size() > 4096) {
            WIDTH_CACHE.clear();
        }
        WIDTH_CACHE.put(text, w);
        return w;
    }

    public static int lineHeight(Font fallback) {
        if (!useSystemFont()) {
            return fallback == null ? 9 : fallback.lineHeight;
        }
        return 9;
    }

    public static void draw(GuiGraphicsExtractor g, Font fallback, String text, int x, int y, int argb, boolean shadow) {
        if (text == null || text.isEmpty() || (argb >>> 24) == 0) {
            return;
        }
        if (!useSystemFont() || !ensureFontState() || !ensureAtlasTexture()) {
            if (fallback != null) {
                g.text(fallback, text, x, y, argb, shadow);
            }
            return;
        }
        Entry e = CACHE.get(text);
        if (e == null) {
            e = rasterizeAndPack(text);
            if (e == null) {
                if (fallback != null) {
                    g.text(fallback, text, x, y, argb, shadow);
                }
                return;
            }
        }
        if (dirty) {
            texture.upload();
            dirty = false;
        }
        int dy = y + e.drawOffsetY;
        if (shadow) {
            int alpha = (argb >>> 24) & 0xFF;
            int shadowCol = ((Math.max(40, alpha * 2 / 3)) << 24) | 0x05070B;
            g.blit(RenderPipelines.GUI_TEXTURED, ATLAS_ID, x + 1, dy + 1,
                    (float) e.u, (float) e.v, e.logicalW, e.logicalH,
                    e.physW, e.physH, ATLAS_SIZE, ATLAS_SIZE, shadowCol);
        }
        g.blit(RenderPipelines.GUI_TEXTURED, ATLAS_ID, x, dy,
                (float) e.u, (float) e.v, e.logicalW, e.logicalH,
                e.physW, e.physH, ATLAS_SIZE, ATLAS_SIZE, argb);
    }

    private static boolean ensureFontState() {
        if (awtUnavailable) {
            return false;
        }
        Minecraft client = Minecraft.getInstance();
        int os = 2;
        if (client != null && client.getWindow() != null) {
            os = Math.max(2, Math.min(4, (int) Math.ceil(client.getWindow().getGuiScale())));
        }
        String fam = UiThemeConfig.get().fontFamily();
        if (awtFont != null && fam.equals(activeFamilyKey) && os == activeOversample && scratchMetrics != null) {
            return true;
        }
        try {
            activeFamilyKey = fam;
            activeOversample = os;
            String resolved = resolveSystemFamily(fam);
            awtFont = new java.awt.Font(resolved, java.awt.Font.PLAIN, Math.round(LOGICAL_FONT_SIZE * os));
            if (scratchImg == null) {
                scratchImg = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
                scratchG2 = scratchImg.createGraphics();
            }
            configureHints(scratchG2);
            scratchG2.setFont(awtFont);
            scratchMetrics = scratchG2.getFontMetrics();
            resetAtlas();
            return true;
        } catch (Throwable t) {
            awtUnavailable = true;
            return false;
        }
    }

    private static String resolveSystemFamily(String fam) {
        if (fam != null && !fam.isBlank() && !"SYSTEM".equalsIgnoreCase(fam)) {
            return fam;
        }
        try {
            String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            Set<String> installed = new HashSet<>(names.length);
            for (String n : names) {
                installed.add(n);
            }
            String[] candidates = {
                    "Microsoft YaHei UI", "Microsoft YaHei", "PingFang SC",
                    "Noto Sans CJK SC", "DengXian", "Segoe UI", "SansSerif"
            };
            for (String c : candidates) {
                if (installed.contains(c)) {
                    return c;
                }
            }
        } catch (Throwable ignored) {
            // Fall through to SansSerif.
        }
        return java.awt.Font.SANS_SERIF;
    }

    private static void configureHints(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    private static boolean ensureAtlasTexture() {
        if (textureRegistered && texture != null && atlasImage != null) {
            return true;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getTextureManager() == null) {
            return false;
        }
        if (atlasImage == null) {
            atlasImage = new NativeImage(ATLAS_SIZE, ATLAS_SIZE, true);
        }
        if (texture == null) {
            texture = new LinearDynamicTexture("particlepanel_system_font", atlasImage);
        }
        client.getTextureManager().register(ATLAS_ID, texture);
        textureRegistered = true;
        dirty = true;
        return true;
    }

    private static void resetAtlas() {
        CACHE.clear();
        WIDTH_CACHE.clear();
        packX = 1;
        packY = 1;
        rowHeight = 0;
        if (atlasImage != null) {
            atlasImage.fillRect(0, 0, ATLAS_SIZE, ATLAS_SIZE, 0);
            dirty = true;
        }
    }

    private static Entry rasterizeAndPack(String text) {
        if (text.length() > 160 || scratchMetrics == null || atlasImage == null) {
            return null;
        }
        int strW = Math.max(1, scratchMetrics.stringWidth(text));
        int physW = Math.min(ATLAS_SIZE - 4, strW + activeOversample * 2);
        int ascent = scratchMetrics.getAscent();
        int physH = Math.max(activeOversample * 4, scratchMetrics.getHeight() + 2);
        if (physW <= 0 || physH <= 0 || physH > 200) {
            return null;
        }

        if (packX + physW + 1 >= ATLAS_SIZE) {
            packX = 1;
            packY += rowHeight + 1;
            rowHeight = 0;
        }
        if (packY + physH + 1 >= ATLAS_SIZE) {
            resetAtlas();
            if (packX + physW + 1 >= ATLAS_SIZE || packY + physH + 1 >= ATLAS_SIZE) {
                return null;
            }
        }

        BufferedImage img = new BufferedImage(physW, physH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        configureHints(g2);
        g2.setFont(awtFont);
        g2.setColor(Color.WHITE);
        g2.drawString(text, 0, ascent + 1);
        g2.dispose();

        int u = packX;
        int v = packY;
        for (int py = 0; py < physH; py++) {
            for (int px = 0; px < physW; px++) {
                int argb = img.getRGB(px, py);
                int a = (argb >>> 24) & 0xFF;
                atlasImage.setPixel(u + px, v + py, a == 0 ? 0 : ((a << 24) | 0xFFFFFF));
            }
        }
        packX += physW + 1;
        rowHeight = Math.max(rowHeight, physH);
        dirty = true;

        int logicalW = Math.max(1, (int) Math.round(physW / (double) activeOversample));
        int logicalH = Math.max(1, (int) Math.round(physH / (double) activeOversample));
        int drawOffsetY = Math.round((9.0f - logicalH) * 0.5f);

        Entry e = new Entry(u, v, physW, physH, logicalW, logicalH, drawOffsetY);
        CACHE.put(text, e);
        if (!WIDTH_CACHE.containsKey(text)) {
            WIDTH_CACHE.put(text, Math.max(1, (int) Math.ceil(strW / (double) activeOversample)));
        }
        return e;
    }
}
