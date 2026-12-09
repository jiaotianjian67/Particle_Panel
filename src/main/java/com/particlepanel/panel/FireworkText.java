// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Turns a text string into a point cloud so a firework can spell words.
 *
 * <p>The text is rasterised with AWT (which also covers CJK through the platform font fallback)
 * and the lit pixels become shell stars. The points are normalised so the text is roughly two
 * units tall, centred on the origin.</p>
 */
public final class FireworkText {
    private static final Logger LOGGER = LoggerFactory.getLogger("ParticlePanel");
    private static final Map<String, List<double[]>> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<double[]>> eldest) {
            return this.size() > 24;
        }
    };
    private static final String[] FONT_NAMES = {
            "Microsoft YaHei", "SimHei", "PingFang SC", "Noto Sans CJK SC", "Source Han Sans SC",
            "WenQuanYi Micro Hei", "Dialog", "SansSerif"
    };
    private static Font cachedFont;

    private FireworkText() {
    }

    public static List<double[]> points(String text) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            value = "\u2605";
        }
        synchronized (CACHE) {
            List<double[]> cached = CACHE.get(value);
            if (cached != null) {
                return cached;
            }
        }
        List<double[]> points;
        try {
            points = rasterise(value);
        } catch (Throwable t) {
            LOGGER.warn("[ParticlePanel] text rasterise failed, falling back to a ring", t);
            points = fallbackRing();
        }
        synchronized (CACHE) {
            CACHE.put(value, points);
        }
        return points;
    }

    private static List<double[]> rasterise(String text) {
        Font font = fontFor(text);
        int fontSize = 64;
        Font sized = font.deriveFont(Font.BOLD, fontSize);
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = probe.createGraphics();
        pg.setFont(sized);
        FontMetrics metrics = pg.getFontMetrics();
        int width = Math.max(8, metrics.stringWidth(text));
        int height = metrics.getHeight();
        pg.dispose();

        BufferedImage image = new BufferedImage(width + 8, height + 6, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.setFont(sized);
        g.drawString(text, 4, metrics.getAscent() + 2);
        g.dispose();

        boolean[][] lit = new boolean[image.getHeight()][image.getWidth()];
        int litCount = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                if (((argb >>> 24) & 0xFF) > 110) {
                    lit[y][x] = true;
                    litCount++;
                }
            }
        }
        if (litCount == 0) {
            return fallbackRing();
        }
        int target = 1400;
        int step = 1;
        while (litCount / (step * step) > target && step < 8) {
            step++;
        }
        double cx = image.getWidth() / 2.0;
        double cy = image.getHeight() / 2.0;
        double scale = 1.0 / (image.getHeight() * 0.5);
        List<double[]> out = new ArrayList<>(Math.min(target, litCount));
        for (int y = 0; y < image.getHeight(); y += step) {
            for (int x = 0; x < image.getWidth(); x += step) {
                boolean on = false;
                for (int oy = 0; oy < step && !on; oy++) {
                    for (int ox = 0; ox < step && !on; ox++) {
                        int yy = y + oy;
                        int xx = x + ox;
                        if (yy < lit.length && xx < lit[0].length && lit[yy][xx]) {
                            on = true;
                        }
                    }
                }
                if (on) {
                    out.add(new double[]{(x - cx) * scale, (cy - y) * scale, 0});
                }
            }
        }
        return out;
    }

    private static Font fontFor(String text) {
        if (cachedFont != null && cachedFont.canDisplayUpTo(text) == -1) {
            return cachedFont;
        }
        Font best = null;
        for (String name : FONT_NAMES) {
            Font candidate;
            try {
                candidate = new Font(name, Font.BOLD, 64);
            } catch (Throwable t) {
                continue;
            }
            if (candidate.canDisplayUpTo(text) == -1) {
                best = candidate;
                break;
            }
            if (best == null) {
                best = candidate;
            }
        }
        if (best == null) {
            best = new Font(Font.SANS_SERIF, Font.BOLD, 64);
        }
        cachedFont = best;
        return best;
    }

    private static List<double[]> fallbackRing() {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i < 240; i++) {
            double a = i / 240.0 * Math.PI * 2.0;
            out.add(new double[]{Math.cos(a) * 0.8, Math.sin(a) * 0.8, 0});
        }
        return out;
    }
}
