// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.mixin;

import com.particlepanel.viewport.EditorCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Prevents camera clipping through the local player's head when the editor camera passes close by. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void particlepanel$cullNearPlayer(
            E entity, Frustum frustum, double camX, double camY, double camZ, CallbackInfoReturnable<Boolean> cir) {
        if (!EditorCamera.isActive()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client != null && entity == client.player) {
            Vec3 eye = entity.getEyePosition();
            Vec3 body = entity.position().add(0.0, 1.0, 0.0);
            if (eye.distanceToSqr(camX, camY, camZ) < 6.76 || body.distanceToSqr(camX, camY, camZ) < 6.76) {
                cir.setReturnValue(false);
            }
        }
    }
}
