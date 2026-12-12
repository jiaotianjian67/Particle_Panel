// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.mixin;

import com.particlepanel.dev.DevAutoTest;
import com.particlepanel.dev.DenseFrameProfiler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class DevFrameTimingMixin {
    @Inject(method = "renderFrame", at = @At("HEAD"))
    private void particlepanel$sampleStressFrame(boolean tick, CallbackInfo ci) {
        DevAutoTest.sampleStressFrame();
    }

    @Inject(method = "renderFrame", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V"))
    private void particlepanel$beginStressGpu(boolean tick, CallbackInfo ci) {
        if (DevAutoTest.STRESS_EDITOR) DenseFrameProfiler.beginGpu();
    }

    @Inject(method = "renderFrame", at = @At(value = "INVOKE", target =
            "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen()V", shift = At.Shift.AFTER))
    private void particlepanel$endStressGpu(boolean tick, CallbackInfo ci) {
        if (DevAutoTest.STRESS_EDITOR) DenseFrameProfiler.endGpu();
    }
}
