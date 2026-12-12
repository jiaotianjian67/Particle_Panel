// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.particlepanel.render.ParticleVertexBatch;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(QuadParticleRenderState.class)
abstract class ParticleBatchPrepareMixin {
    @Redirect(method = "prepare", at = @At(value = "NEW",
            target = "com/mojang/blaze3d/vertex/BufferBuilder"), require = 0)
    private BufferBuilder particlepanel$beginParticleLayer(ByteBufferBuilder bytes,
            VertexFormat.Mode mode, VertexFormat format) {
        BufferBuilder builder = new BufferBuilder(bytes, mode, format);
        if (ParticleVertexBatch.ENABLED) ParticleVertexBatch.begin(builder);
        return builder;
    }

    @Inject(method = "prepare", at = @At("RETURN"))
    private void particlepanel$endParticleLayer(CallbackInfoReturnable<?> ci) {
        ParticleVertexBatch.end();
    }
}
