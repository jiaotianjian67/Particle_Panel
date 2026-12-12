// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.AlphaComposite;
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
import net.minecraft.resources.Identifier;

/**
 * Supersampled glyph-level system TrueType font renderer backed by a cached white-alpha
 * {@link LinearDynamicTexture} atlas.
 *
 * <p>Individual Unicode code points are rasterized once into the atlas rather than whole strings,
 * and atlas resets only happen inside {@link #beginFrame()} before any UI draw calls queue UVs,
 * completely eliminating text flickering while dragging dynamic values or colors.</p>
 */
public final class SystemFontRenderer {
    private static final int ATLAS_SIZE = 1024;
    private static final int SCRATCH_SIZE = 128;
    private static final int GLYPH_PAD = 2;
    private static final Identifier ATLAS_ID = Identifier.fromNamespaceAndPath("particlepanel", "system_font_atlas");

    private static final class Glyph {
        final int u;
        final int v;
        final int physW;
        final int physH;
        final int physOffsetX;
        final int physOffsetY;
        final float physAdvance;

        Glyph(int u, int v, int physW, int physH, int physOffsetX, int physOffsetY, float physAdvance) {
            this.u = u;
            this.v = v;
            this.physW = physW;
            this.physH = physH;
            this.physOffsetX = physOffsetX;
            this.physOffsetY = physOffsetY;
            this.physAdvance = physAdvance;
        }
    }

    private static LinearDynamicTexture texture;
    private static NativeImage atlasImage;
    private static boolean textureRegistered;
    private static boolean dirty;
    private static boolean pendingReset;
    private static boolean frameHasDrawn;
    private static boolean awtUnavailable;

    private static final Map<Integer, Glyph> GLYPHS = new HashMap<>();
    private static final Map<String, Integer> WIDTH_CACHE = new HashMap<>();

    private static String activeFamilyKey = "";
    private static int activeOversample = 2;
    private static int activeFontSizePct = -1;
    private static int atlasResetCount;

    private static float primaryOpticalMid;
    private static float fallbackOpticalMid;
    private static float primaryInkTop;
    private static float primaryInkBottom;
    private static float fallbackInkTop;
    private static float fallbackInkBottom;

    private static java.awt.Font awtFont;
    private static java.awt.Font cjkFallbackFont;
    private static FontMetrics scratchMetrics;
    private static FontMetrics fallbackMetrics;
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

    /**
     * Must be called once at the start of screen rendering before any text draw calls.
     * Applies pending font/size/scale changes and atlas clears before UVs are queued.
     */
    public static void beginFrame() {
        frameHasDrawn = false;
        if (!useSystemFont()) {
            return;
        }
        if (pendingReset) {
            pendingReset = false;
            resetAtlas();
        }
        ensureFontState(true);
    }

    static boolean hasPendingReset() {
        return pendingReset && useSystemFont();
    }

    static void flush() {
        if (dirty && texture != null) {
            texture.upload();
            dirty = false;
        }
    }

    public static int lineHeight(Font fallback) {
        UiThemeConfig cfg = UiThemeConfig.get();
        if (!useSystemFont()) {
            int base = fallback == null ? 9 : fallback.lineHeight;
            return Math.max(6, Math.round(base * (cfg.fontSizePct() / 100.0f) * 0.85f));
        }
        return Math.max(6, Math.round(cfg.fontSizeLogical() * 1.10f));
    }

    public static int width(Font fallback, String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        UiThemeConfig cfg = UiThemeConfig.get();
        if (!useSystemFont()) {
            int baseW = fallback == null ? text.length() * 6 : fallback.width(text);
            return Math.max(1, Math.round(baseW * (cfg.fontSizePct() / 100.0f) * 0.85f));
        }
        if (!ensureFontState(false)) {
            return fallback == null ? text.length() * 6 : fallback.width(text);
        }
        Integer cached = WIDTH_CACHE.get(text);
        if (cached != null) {
            return cached;
        }
        float totalPhys = 0f;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            Glyph g = GLYPHS.get(cp);
            if (g != null) {
                totalPhys += g.physAdvance;
            } else {
                totalPhys += measureAdvancePhys(cp);
            }
        }
        int w = Math.max(1, (int) Math.ceil(totalPhys / activeOversample));
        if (WIDTH_CACHE.size() > 4096) {
            WIDTH_CACHE.clear();
        }
        WIDTH_CACHE.put(text, w);
        return w;
    }

    public static void draw(GuiGraphicsExtractor g, Font fallback, String text, int x, int y, int argb, boolean shadow) {
        if (text == null || text.isEmpty() || (argb >>> 24) == 0) {
            return;
        }
        UiThemeConfig cfg = UiThemeConfig.get();
        if (!useSystemFont() || !ensureFontState(false) || !ensureAtlasTexture()) {
            if (fallback != null) {
                float mcScale = (cfg.fontSizePct() / 100.0f) * 0.85f;
                if (Math.abs(mcScale - 1.0f) < 0.02f) {
                    g.text(fallback, text, x, y, argb, shadow);
                } else {
                    g.pose().pushMatrix();
                    g.pose().translate((float) x, (float) y);
                    g.pose().scale(mcScale, mcScale);
                    g.text(fallback, text, 0, 0, argb, shadow);
                    g.pose().popMatrix();
                }
            }
            return;
        }

        // Rasterize any missing code points into free atlas pixels first
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (!GLYPHS.containsKey(cp)) {
                Glyph created = rasterizeGlyph(cp);
                if (created == null && pendingReset) {
                    break;
                }
            }
        }

        if (dirty && !(Minecraft.getInstance().screen instanceof com.particlepanel.viewport.ViewportScreen)) flush();

        float inv = 1.0f / activeOversample;
        if (shadow) {
            int alpha = (argb >>> 24) & 0xFF;
            int shadowCol = ((Math.max(40, alpha * 2 / 3)) << 24) | 0x05070B;
            g.pose().pushMatrix();
            g.pose().translate((float) (x + 1), (float) (y + 1));
            g.pose().scale(inv, inv);
            drawGlyphRun(g, text, shadowCol);
            g.pose().popMatrix();
        }

        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().scale(inv, inv);
        drawGlyphRun(g, text, argb);
        g.pose().popMatrix();
        frameHasDrawn = true;
    }

    private static final BatchedQuadRenderState.Builder GLYPH_RUN = new BatchedQuadRenderState.Builder(32);

    private static void drawGlyphRun(GuiGraphicsExtractor g, String text, int argb) {
        GLYPH_RUN.reset();
        float penX = 0f;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            Glyph gl = GLYPHS.get(cp);
            if (gl == null) {
                penX += measureAdvancePhys(cp);
                continue;
            }
            if (gl.physW > 0 && gl.physH > 0) {
                int gx = Math.round(penX) + gl.physOffsetX;
                int gy = gl.physOffsetY;
                float uv = 1f / ATLAS_SIZE;
                GLYPH_RUN.addQuad(gx, gy, gx + gl.physW, gy + gl.physH,
                        gl.u * uv, gl.v * uv, (gl.u + gl.physW) * uv, (gl.v + gl.physH) * uv, argb);
            }
            penX += gl.physAdvance;
        }
        GLYPH_RUN.submit(g, texture);
    }

    private static float measureAdvancePhys(int cp) {
        if (scratchMetrics == null) {
            return activeOversample * 5.0f;
        }
        java.awt.Font f = (awtFont != null && awtFont.canDisplay(cp)) ? awtFont : cjkFallbackFont;
        FontMetrics fm = (f == awtFont || fallbackMetrics == null) ? scratchMetrics : fallbackMetrics;
        return Math.max(1f, (float) fm.charWidth(cp));
    }

    private static boolean ensureFontState(boolean allowResetNow) {
        if (awtUnavailable) {
            return false;
        }
        UiThemeConfig cfg = UiThemeConfig.get();
        Minecraft client = Minecraft.getInstance();
        int os = 2;
        if (client != null && client.getWindow() != null) {
            os = Math.max(2, Math.min(4, (int) Math.ceil(client.getWindow().getGuiScale())));
        }
        String fam = cfg.fontFamily();
        int sizePct = cfg.fontSizePct();
        if (awtFont != null && fam.equals(activeFamilyKey) && os == activeOversample
                && sizePct == activeFontSizePct && scratchMetrics != null) {
            return true;
        }
        // Only apply font/size/scale rebuild before frame draws (or first init) to prevent mid-frame UV mismatch
        if (awtFont != null && frameHasDrawn && !allowResetNow) {
            pendingReset = true;
            return true;
        }
        try {
            activeFamilyKey = fam;
            activeOversample = os;
            activeFontSizePct = sizePct;
            int physSize = Math.max(10, Math.round(cfg.fontSizeLogical() * os));
            String resolved = resolveSystemFamily(fam);
            String cjkName = resolveCjkFallbackFamily();
            awtFont = new java.awt.Font(resolved, java.awt.Font.PLAIN, physSize);
            cjkFallbackFont = new java.awt.Font(cjkName, java.awt.Font.PLAIN, physSize);
            if (scratchImg == null) {
                scratchImg = new BufferedImage(SCRATCH_SIZE, SCRATCH_SIZE, BufferedImage.TYPE_INT_ARGB);
                scratchG2 = scratchImg.createGraphics();
            }
            configureHints(scratchG2);
            scratchG2.setFont(awtFont);
            scratchMetrics = scratchG2.getFontMetrics(awtFont);
            fallbackMetrics = scratchG2.getFontMetrics(cjkFallbackFont);
            String primarySample = (awtFont.canDisplay('中') && awtFont.canDisplay('国')) ? "H0Ag中口国" : "H0Ag";
            float[] pm = measureInkMetrics(awtFont, scratchMetrics, primarySample);
            float[] fm = measureInkMetrics(cjkFallbackFont, fallbackMetrics, "中口国");
            primaryOpticalMid = pm[0];
            primaryInkTop = pm[1];
            primaryInkBottom = pm[2];
            fallbackOpticalMid = fm[0];
            fallbackInkTop = fm[1];
            fallbackInkBottom = fm[2];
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
        return resolveCjkFallbackFamily();
    }

    private static String resolveCjkFallbackFamily() {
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
            atlasImage.fillRect(0, 0, ATLAS_SIZE, ATLAS_SIZE, 0);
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
        GLYPHS.clear();
        WIDTH_CACHE.clear();
        packX = 1;
        packY = 1;
        rowHeight = 0;
        atlasResetCount++;
        if (atlasImage != null) {
            atlasImage.fillRect(0, 0, ATLAS_SIZE, ATLAS_SIZE, 0);
            dirty = true;
        }
    }

    private static Glyph rasterizeGlyph(int cp) {
        if (scratchMetrics == null || atlasImage == null || scratchG2 == null || scratchImg == null) {
            return null;
        }
        java.awt.Font fontToUse = (awtFont != null && awtFont.canDisplay(cp)) ? awtFont : cjkFallbackFont;
        if (fontToUse == null) {
            return null;
        }
        boolean isPrimary = fontToUse == awtFont || fallbackMetrics == null;
        FontMetrics fm = isPrimary ? scratchMetrics : fallbackMetrics;
        float inkTop = isPrimary ? primaryInkTop : fallbackInkTop;
        float inkBottom = isPrimary ? primaryInkBottom : fallbackInkBottom;
        float opticalMid = isPrimary ? primaryOpticalMid : fallbackOpticalMid;

        String ch = new String(Character.toChars(cp));
        float advance = Math.max(1f, (float) fm.getStringBounds(ch, scratchG2).getWidth());
        if (Character.isWhitespace(cp)) {
            Glyph space = new Glyph(0, 0, 0, 0, 0, 0, advance);
            GLYPHS.put(cp, space);
            return space;
        }

        int drawMargin = GLYPH_PAD + 3;
        int cellW = Math.min(SCRATCH_SIZE, Math.max(6, (int) Math.ceil(advance) + drawMargin * 2));
        int ascentSafe = Math.max(fm.getAscent(), Math.round(inkTop));
        int descentSafe = Math.max(fm.getDescent(), Math.round(inkBottom));
        int cellH = Math.min(SCRATCH_SIZE, Math.max(activeOversample * 4,
                Math.max(fm.getHeight(), ascentSafe + descentSafe + 2) + GLYPH_PAD * 2 + 2));

        if (packX + cellW + 1 >= ATLAS_SIZE) {
            packX = 1;
            packY += rowHeight + 1;
            rowHeight = 0;
        }
        if (packY + cellH + 1 >= ATLAS_SIZE) {
            // Never reset mid-frame! Queue reset cleanly for the next beginFrame().
            pendingReset = true;
            return null;
        }

        scratchG2.setComposite(AlphaComposite.Clear);
        scratchG2.fillRect(0, 0, cellW, cellH);
        scratchG2.setComposite(AlphaComposite.SrcOver);
        configureHints(scratchG2);
        scratchG2.setFont(fontToUse);
        scratchG2.setColor(Color.WHITE);
        int baseDrawY = GLYPH_PAD + ascentSafe + 1;
        scratchG2.drawString(ch, drawMargin, baseDrawY);

        int u = packX;
        int v = packY;
        for (int py = 0; py < cellH; py++) {
            for (int px = 0; px < cellW; px++) {
                int argb = scratchImg.getRGB(px, py);
                int a = (argb >>> 24) & 0xFF;
                atlasImage.setPixel(u + px, v + py, a == 0 ? 0 : ((a << 24) | 0xFFFFFF));
            }
        }
        packX += cellW + 1;
        rowHeight = Math.max(rowHeight, cellH);
        dirty = true;

        int logicalH = lineHeight(null);
        float targetCenterPhys = (logicalH * activeOversample) * 0.5f + 0.25f * activeOversample;
        int unifiedBaselinePhys = Math.round(targetCenterPhys - opticalMid);
        int physOffsetY = unifiedBaselinePhys - baseDrawY;
        int physOffsetX = -drawMargin;

        Glyph glyph = new Glyph(u, v, cellW, cellH, physOffsetX, physOffsetY, advance);
        GLYPHS.put(cp, glyph);
        return glyph;
    }

    private static float[] measureInkMetrics(java.awt.Font font, FontMetrics fm, String sample) {
        int probeBaseY = SCRATCH_SIZE / 2;
        scratchG2.setComposite(AlphaComposite.Clear);
        scratchG2.fillRect(0, 0, SCRATCH_SIZE, SCRATCH_SIZE);
        scratchG2.setComposite(AlphaComposite.SrcOver);
        configureHints(scratchG2);
        scratchG2.setFont(font);
        scratchG2.setColor(Color.WHITE);
        scratchG2.drawString(sample, 8, probeBaseY);

        int minY = SCRATCH_SIZE;
        int maxY = -1;
        for (int py = 0; py < SCRATCH_SIZE; py++) {
            for (int px = 0; px < SCRATCH_SIZE; px++) {
                int a = (scratchImg.getRGB(px, py) >>> 24) & 0xFF;
                if (a >= 48) {
                    if (py < minY) {
                        minY = py;
                    }
                    if (py > maxY) {
                        maxY = py;
                    }
                }
            }
        }
        if (maxY < minY) {
            return new float[]{-fm.getAscent() * 0.36f, fm.getAscent() + 2f, fm.getDescent() + 2f};
        }
        float opticalMid = ((minY + maxY) * 0.5f) - probeBaseY;
        float inkTop = Math.max(fm.getAscent(), probeBaseY - minY);
        float inkBottom = Math.max(fm.getDescent(), maxY - probeBaseY);
        return new float[]{opticalMid, inkTop, inkBottom};
    }

    public static int devAtlasResetCount() {
        return atlasResetCount;
    }

    public static int devGlyphCount() {
        return GLYPHS.size();
    }
}
