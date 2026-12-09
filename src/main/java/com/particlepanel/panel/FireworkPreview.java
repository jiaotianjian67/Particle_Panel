// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pre-computed 2D preview point clouds for the firework library.
 *
 * <p>Each preset is built once, its main star layer is expanded to roughly the final shell size
 * and projected to a small square. The panel then just draws these cached points.</p>
 */
public final class FireworkPreview {
    private static final Map<String, List<int[]>> CACHE = new HashMap<>();

    private FireworkPreview() {
    }

    /** Returns a list of {x(0..1000), y(0..1000), rgb} points for a 1:1 preview box. */
    public static List<int[]> points(FireworkPreset preset) {
        if (preset == null) {
            return List.of();
        }
        List<int[]> cached = CACHE.get(preset.id);
        if (cached != null) {
            return cached;
        }
        List<int[]> out;
        try {
            Scene scene = preset.buildScene(1.0, 0.0);
            Layer main = null;
            for (Layer layer : scene.layers) {
                if (main == null || layer.count > main.count) {
                    main = layer;
                }
            }
            out = project(main);
        } catch (RuntimeException e) {
            out = List.of();
        }
        CACHE.put(preset.id, out);
        return out;
    }

    private static List<int[]> project(Layer layer) {
        if (layer == null || layer.customSeeds == null || layer.customSeeds.isEmpty()) {
            return List.of();
        }
        List<Seed> seeds = layer.customSeeds;
        double grow = 6.5;
        double max = 0.0001;
        for (Seed seed : seeds) {
            double d = Math.hypot(seed.x() * grow, seed.y() * grow);
            max = Math.max(max, d);
        }
        int step = Math.max(1, seeds.size() / 150);
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < seeds.size(); i += step) {
            Seed seed = seeds.get(i);
            double x = 500.0 - seed.x() * grow / max * 460.0;
            double y = 500.0 - seed.y() * grow / max * 460.0;
            int rgb = ((int) (Math.max(0f, Math.min(1f, seed.r())) * 255) << 16)
                    | ((int) (Math.max(0f, Math.min(1f, seed.g())) * 255) << 8)
                    | (int) (Math.max(0f, Math.min(1f, seed.b())) * 255);
            out.add(new int[]{(int) x, (int) y, rgb});
        }
        return out;
    }
}
