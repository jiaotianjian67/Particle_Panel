// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.mixin;

import com.particlepanel.viewport.EditorCamera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hides first-person held items (main/off-hand), block target outlines, and in-game HUD layers
 * (including third-party HUD overlays injected into {@code Gui}) while the Axiom-style editor is active.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void particlepanel$hideHeldItems(CameraRenderState cameraRenderState, float partialTick,
            Matrix4fc viewMatrix, CallbackInfo ci) {
        if (EditorCamera.isActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "shouldRenderBlockOutline", at = @At("HEAD"), cancellable = true)
    private void particlepanel$hideBlockOutline(CallbackInfoReturnable<Boolean> cir) {
        if (EditorCamera.isActive()) {
            cir.setReturnValue(false);
        }
    }

    @ModifyVariable(method = "extractGui", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean particlepanel$skipInGameHudRenderState(boolean renderLevel) {
        return EditorCamera.isActive() ? false : renderLevel;
    }
}
