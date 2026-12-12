// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.mixin;

import com.particlepanel.render.ParticleExtractFast;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Single-entry cache for repeated identical {@link SingleQuadParticle.Layer} lookups during extract. */
@Mixin(QuadParticleRenderState.class)
public abstract class QuadParticleRenderStateMixin {
    @Shadow
    @Final
    private Map<SingleQuadParticle.Layer, ?> particles;

    @Unique
    private Object particlepanel$lastLayerKey;
    @Unique
    private Object particlepanel$lastLayerStorage;

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Redirect(method = "add", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"), require = 0)
    private Object particlepanel$cachedStorageLookup(Map map, Object key, Function factory) {
        if (ParticleExtractFast.ENABLED && key == this.particlepanel$lastLayerKey && this.particlepanel$lastLayerStorage != null) {
            return this.particlepanel$lastLayerStorage;
        }
        Object val = map.computeIfAbsent(key, factory);
        this.particlepanel$lastLayerKey = key;
        this.particlepanel$lastLayerStorage = val;
        return val;
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void particlepanel$resetLayerCache(CallbackInfo ci) {
        if (this.particles.isEmpty()) {
            this.particlepanel$lastLayerKey = null;
            this.particlepanel$lastLayerStorage = null;
        }
    }
}
