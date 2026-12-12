// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.client.particle.Particle;

/**
 * Tracks client-side firework particles that must render fullbright ({@code 0x00F000F0})
 * regardless of night-sky or block light levels. Access is strictly confined to the client render/tick thread.
 */
public final class FireworkGlowTracker {
    private static final Set<Particle> FULLBRIGHT = Collections.newSetFromMap(new IdentityHashMap<>());

    private FireworkGlowTracker() {
    }

    public static void markFullbright(Particle particle) {
        if (particle != null) {
            FULLBRIGHT.add(particle);
        }
    }

    public static boolean isFullbright(Particle particle) {
        return particle != null && FULLBRIGHT.contains(particle);
    }

    public static void unmark(Particle particle) {
        if (particle != null) {
            FULLBRIGHT.remove(particle);
        }
    }

    public static void clear() {
        FULLBRIGHT.clear();
    }

    public static int trackedCount() {
        return FULLBRIGHT.size();
    }
}
