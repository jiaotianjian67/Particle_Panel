// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.viewport;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;

/** Implemented by editor screens that expose an open 3D world viewport in the center. */
public interface ViewportScreen {
    /** Screen-space bounds {@code {x, y, w, h}} of the open center 3D viewport. */
    int[] viewportRect();

    /** True if screen point {@code (mx, my)} is inside the unobstructed 3D viewport area. */
    default boolean isPointInViewport(double mx, double my) {
        int[] r = viewportRect();
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    /** Whether a modal dialog is currently blocking viewport interactions. */
    boolean hasModalDialog();

    /** Whether a text input box is currently focused. */
    boolean isTextEditing();

    /** Submits per-frame 3D world gizmos via {@link net.minecraft.gizmos.Gizmos}. */
    void renderWorldGizmos(Minecraft client, Camera camera);
}
