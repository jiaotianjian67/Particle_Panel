// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.mixin;

import com.particlepanel.render.ParticleVertexBatch;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.renderer.state.level.QuadParticleRenderState$Storage")
abstract class ParticleBatchStorageMixin {
    @Shadow private float[] floatValues;
    @Shadow private int[] intValues;
    @Shadow private int currentParticleIndex;
    @Unique private final Quaternionf particlepanel$rotation = new Quaternionf();
    @Unique private final Vector3f particlepanel$diagonalA = new Vector3f();
    @Unique private final Vector3f particlepanel$diagonalB = new Vector3f();

    @Inject(method = "forEachParticle", at = @At("HEAD"), cancellable = true)
    private void particlepanel$writeLayer(CallbackInfo ci) {
        if (ParticleVertexBatch.active() instanceof ParticleVertexBatch.Buffer buffer
                && ParticleVertexBatch.writeLayer(buffer, this.floatValues, this.intValues,
                this.currentParticleIndex, this.particlepanel$rotation, this.particlepanel$diagonalA, this.particlepanel$diagonalB)) {
            ci.cancel();
        }
    }
}
