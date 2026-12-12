// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import net.minecraft.client.particle.Particle;

/**
 * Client-thread O(1) counter and accessor facade for fullbright firework particles
 * ({@code 0x00F000F0}). State lives directly in a primitive boolean field on {@link Particle}
 * via {@link com.particlepanel.mixin.ParticleLightMixin}, eliminating {@code IdentityHashMap} lookups.
 */
public final class FireworkGlowTracker {
    private static int fullbrightCount;

    private FireworkGlowTracker() {
    }

    public static void markFullbright(Particle particle) {
        if (particle instanceof FireworkParticleAccess access) {
            access.particlepanel$setFullbright(true);
        }
    }

    public static boolean isFullbright(Particle particle) {
        return particle instanceof FireworkParticleAccess access && access.particlepanel$isFullbright();
    }

    public static void unmark(Particle particle) {
        if (particle instanceof FireworkParticleAccess access) {
            access.particlepanel$setFullbright(false);
        }
    }

    public static void onStateChanged(boolean wasFullbright, boolean nowFullbright) {
        if (wasFullbright == nowFullbright) {
            return;
        }
        if (nowFullbright) {
            fullbrightCount++;
        } else if (fullbrightCount > 0) {
            fullbrightCount--;
        }
    }

    public static void clear() {
        fullbrightCount = 0;
    }

    public static int trackedCount() {
        return fullbrightCount;
    }
}
