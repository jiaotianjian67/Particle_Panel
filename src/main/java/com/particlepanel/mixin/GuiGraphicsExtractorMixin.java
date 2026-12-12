// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.mixin;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.particlepanel.ui.GuiGraphicsAccess;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Exposes direct batched element submission and mirrors the scissor stack on
 * {@link GuiGraphicsExtractor} using only public Minecraft classes.
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin implements GuiGraphicsAccess {
    @Shadow
    @Final
    private Matrix3x2fStack pose;

    @Shadow
    @Final
    private net.minecraft.client.renderer.state.gui.GuiRenderState guiRenderState;

    @Shadow
    private CursorType pendingCursor;

    @Unique
    private final Deque<ScreenRectangle> particlepanel$scissors = new ArrayDeque<>();

    @Inject(method = "enableScissor", at = @At("HEAD"))
    private void particlepanel$pushScissor(int x0, int y0, int x1, int y1, CallbackInfo ci) {
        int left = Math.min(x0, x1);
        int top = Math.min(y0, y1);
        int width = Math.max(0, Math.abs(x1 - x0));
        int height = Math.max(0, Math.abs(y1 - y0));
        ScreenRectangle rect = new ScreenRectangle(left, top, width, height).transformAxisAligned(this.pose);
        ScreenRectangle prev = this.particlepanel$scissors.peek();
        ScreenRectangle clipped = prev != null ? prev.intersection(rect) : rect;
        this.particlepanel$scissors.push(clipped != null ? clipped : ScreenRectangle.empty());
    }

    @Inject(method = "disableScissor", at = @At("HEAD"))
    private void particlepanel$popScissor(CallbackInfo ci) {
        if (!this.particlepanel$scissors.isEmpty()) {
            this.particlepanel$scissors.pop();
        }
    }

    @Override
    public void particlepanel$submitElement(GuiElementRenderState state) {
        if (state != null && state.bounds() != null) {
            this.guiRenderState.addGuiElement(state);
        }
    }

    @Override
    public ScreenRectangle particlepanel$currentScissor() {
        return this.particlepanel$scissors.peek();
    }

    @Override
    public CursorType particlepanel$pendingCursor() {
        return this.pendingCursor;
    }
}
