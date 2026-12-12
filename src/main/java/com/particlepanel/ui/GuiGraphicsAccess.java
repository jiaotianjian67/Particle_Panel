// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.mojang.blaze3d.platform.cursor.CursorType;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

/**
 * Direct access to {@link net.minecraft.client.gui.GuiGraphicsExtractor}'s underlying
 * {@code GuiRenderState}, active scissor bounds, and pending cursor without package-private reflections.
 */
public interface GuiGraphicsAccess {
    void particlepanel$submitElement(GuiElementRenderState state);

    ScreenRectangle particlepanel$currentScissor();

    CursorType particlepanel$pendingCursor();
}
