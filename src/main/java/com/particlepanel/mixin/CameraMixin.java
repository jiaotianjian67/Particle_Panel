// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.mixin;

import com.particlepanel.viewport.EditorCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Detaches the client camera into free Axiom-style viewport control while an editor screen is open. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void particlepanel$applyEditorCamera(float partialTick, CallbackInfo ci) {
        if (EditorCamera.isActive()) {
            EditorCamera.updateRenderFrame(Minecraft.getInstance());
            this.detached = true;
            this.setRotation(EditorCamera.yaw(), EditorCamera.pitch());
            this.setPosition(EditorCamera.x(), EditorCamera.y(), EditorCamera.z());
        }
    }
}
