// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.particlepanel.ui.UiFrameCache;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @Shadow @Final private MultiBufferSource.BufferSource bufferSource;
    @Shadow @Final private SubmitNodeCollector submitNodeCollector;
    @Shadow @Final private FeatureRenderDispatcher featureRenderDispatcher;

    @Inject(method = "render", at = @At("HEAD"))
    private void particlepanel$renderEditor(GpuBufferSlice fog, CallbackInfo ci) {
        UiFrameCache.renderPending(fog, bufferSource, submitNodeCollector, featureRenderDispatcher);
    }

    @ModifyVariable(method = "executeDrawRange", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private RenderTarget particlepanel$editorTarget(RenderTarget original) {
        return UiFrameCache.targetFor((GuiRenderer) (Object) this, original);
    }
}
