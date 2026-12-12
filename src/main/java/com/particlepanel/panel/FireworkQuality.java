// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.panel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;

/** Client preference captured once per burst, including its delayed waves. */
public enum FireworkQuality {
    FAST("优先性能", 1, 0.42, 0.0),
    LIGHT("流畅", 2, 0.36, 0.08),
    BALANCED("均衡", 3, 0.32, 0.16),
    RICH("细腻", 4, 0.29, 0.26),
    FULL("优先效果", 5, 0.26, 0.38);

    public static final FireworkQuality DEFAULT = RICH;
    public final String label;
    public final int trailLimit;
    final double spacing;
    private final double extraStars;
    private static FireworkQuality selected;
    private static boolean burstSmoke;

    FireworkQuality(String label, int trailLimit, double spacing, double extraStars) {
        this.label = label;
        this.trailLimit = trailLimit;
        this.spacing = spacing;
        this.extraStars = extraStars;
    }

    public int shellCount(int requested, double relativeRadius) {
        double size = Math.clamp((relativeRadius - 0.65) / 0.65, 0.0, 1.65);
        return requested + Math.min(120, (int) Math.round(requested * extraStars * size));
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("particlepanel/firework-quality.txt");
    }

    public static FireworkQuality current() {
        if (selected == null) {
            selected = DEFAULT;
            try {
                if (Files.isRegularFile(file())) {
                    var lines = Files.readAllLines(file());
                    if (!lines.isEmpty()) selected = valueOf(lines.getFirst().trim());
                    burstSmoke = lines.contains("burstSmoke=true");
                }
            } catch (IOException | IllegalArgumentException ignored) {
                // Missing or obsolete presets use the current default.
            }
            if ("stresseditor".equals(System.getProperty("particlepanel.autotest"))) {
                int level = Integer.getInteger("particlepanel.qualityTest", 0);
                if (level >= 1 && level <= values().length) selected = values()[level - 1];
            }
        }
        return selected;
    }

    public static boolean burstSmokeEnabled() {
        current();
        return burstSmoke;
    }

    public boolean save() {
        return save(burstSmokeEnabled());
    }

    public boolean save(boolean smoke) {
        Path target = file();
        try {
            Files.createDirectories(target.getParent());
            Path temp = Files.createTempFile(target.getParent(), "quality", ".tmp");
            try {
                Files.writeString(temp, name() + "\nburstSmoke=" + smoke + "\n");
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                selected = this;
                burstSmoke = smoke;
                return true;
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            return false;
        }
    }
}
