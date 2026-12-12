// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.mixin;

import com.particlepanel.dev.DevAutoTest;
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
}
