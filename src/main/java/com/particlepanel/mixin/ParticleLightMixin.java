// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.mixin;

import com.particlepanel.panel.FireworkGlowTracker;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forces tracked firework stars, ignition flashes, and glowing trails to render at full
 * sky+block brightness ({@code 0x00F000F0}) at night, and cleans up identity tracking on removal.
 */
@Mixin(Particle.class)
public abstract class ParticleLightMixin {
    private static final int FULL_BRIGHT = 0x00F000F0;

    @Inject(method = "getLightCoords", at = @At("HEAD"), cancellable = true)
    private void particlepanel$fullbrightLightCoords(float partialTick, CallbackInfoReturnable<Integer> cir) {
        if (FireworkGlowTracker.isFullbright((Particle) (Object) this)) {
            cir.setReturnValue(FULL_BRIGHT);
        }
    }

    @Inject(method = "remove", at = @At("TAIL"))
    private void particlepanel$unmarkRemoved(CallbackInfo ci) {
        FireworkGlowTracker.unmark((Particle) (Object) this);
    }
}
