// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.renderer.texture.DynamicTexture;

/**
 * {@link DynamicTexture} configured with bilinear filtering ({@link FilterMode#LINEAR}) so
 * supersampled system typography, glowing particle previews, and smooth HSV pickers render crisply.
 */
public final class LinearDynamicTexture extends DynamicTexture {
    public LinearDynamicTexture(String label, NativeImage pixels) {
        super(() -> label, pixels);
        this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
    }

    public LinearDynamicTexture(String label, int width, int height, boolean useCalloc) {
        super(label, width, height, useCalloc);
        this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
    }
}
