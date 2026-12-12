// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.particlepanel.panel.Runner;
import com.particlepanel.panel.ShowRunner;
import com.particlepanel.viewport.ViewportController;
import com.particlepanel.viewport.ViewportScreen;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Matrix3x2f;

/** One retained editor layer. World, other mods, toasts and debug overlays stay in the main pass. */
public final class UiFrameCache {
    private static final GuiRenderState layer = new GuiRenderState();
    private static GuiRenderer renderer;
    private static TextureTarget target;
    private static TextureSetup texture;
    private static ViewportScreen owner;
    private static CursorType cursor;
    private static boolean dirty = true;
    private static boolean pending;
    private static int width, height, mx, my, showTick, count;
    private static double scale;
    private static boolean status, looping;
    private static long hits, misses, live;

    private UiFrameCache() {}

    public static void markDirty() {
        dirty = true;
    }

    public static void releaseResources() {
        if (owner != null && System.getProperty("particlepanel.autotest") != null) {
            com.particlepanel.ParticlePanelClient.LOGGER.info("[AUTOTEST] cache {} hits={} captures={} live={}",
                    owner.getClass().getSimpleName(), hits, misses, live);
        }
        hits = misses = live = 0;
        owner = null;
        cursor = null;
        pending = false;
        dirty = true;
        layer.reset();
        if (renderer != null) renderer.close();
        renderer = null;
        if (target != null) target.destroyBuffers();
        target = null;
        texture = null;
    }

    // null skips extraction, main bypasses caching during live interaction.
    static GuiGraphicsExtractor begin(GuiGraphicsExtractor main, ViewportScreen screen,
            ViewportController viewport, int x, int y, boolean hasStatus, boolean moving, boolean separatePlayback) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || screen.hasModalDialog() || screen.isTextEditing()
                || moving || viewport.isInteracting() || WorkspaceState.dockLayout().isInteracting()
                || UiAnimator.hadActiveAnimations() || PresetPreviewAtlas.hadPendingWork()
                || SystemFontRenderer.hasPendingReset()) {
            dirty = true;
            live++;
            return main;
        }
        RenderTarget fb = mc.getMainRenderTarget();
        double guiScale = mc.getWindow().getGuiScale();
        int age = -1;
        if (screen instanceof FireworkScreen && ShowRunner.isPlaying()) {
            age = separatePlayback ? -2 : ShowRunner.age();
        }
        int tracked = screen instanceof PanelScreen ? Runner.trackedCount() : 0;
        boolean sameMouse = x == mx && y == my;
        if (!sameMouse && screen.isPointInViewport(x, y) && screen.isPointInViewport(mx, my)) {
            int[] bar = viewport.statusBarRect();
            sameMouse = !inRect(bar, x, y) && !inRect(bar, mx, my);
        }
        if (!dirty && !pending && owner == screen && sameMouse && status == hasStatus
                && age == showTick && tracked == count && looping == Runner.isLooping()
                && width == main.guiWidth() && height == main.guiHeight() && scale == guiScale
                && target.width == fb.width && target.height == fb.height) {
            hits++;
            submit(main);
            return null;
        }
        if (target == null || target.width != fb.width || target.height != fb.height) {
            if (target != null) target.destroyBuffers();
            target = new TextureTarget("ParticlePanel editor", fb.width, fb.height, true);
            texture = TextureSetup.singleTexture(target.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        }
        misses++;
        dirty = false;
        owner = screen;
        width = main.guiWidth();
        height = main.guiHeight();
        scale = guiScale;
        mx = x;
        my = y;
        status = hasStatus;
        showTick = age;
        count = tracked;
        looping = Runner.isLooping();
        layer.reset();
        return new GuiGraphicsExtractor(mc, layer, x, y);
    }

    static void finish(GuiGraphicsExtractor main, GuiGraphicsExtractor graphics) {
        SystemFontRenderer.flush();
        PresetPreviewAtlas.flush();
        if (graphics == main) return;
        cursor = ((GuiGraphicsAccess) graphics).particlepanel$pendingCursor();
        pending = true;
        submit(main);
    }

    private static void submit(GuiGraphicsExtractor main) {
        // GUI layout uses ceil(framebuffer / scale). GuiRenderer's projection uses the
        // fractional quotient. Match that projection so cached texels land on the exact
        // same pixels as the direct draw when the window has an odd pixel dimension.
        float scaleX = (float) (target.width / (scale * width));
        float scaleY = (float) (target.height / (scale * height));
        Matrix3x2f pose = new Matrix3x2f(main.pose()).scale(scaleX, scaleY);
        ((GuiGraphicsAccess) main).particlepanel$submitElement(new BlitRenderState(
                RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA, texture, pose,
                0, 0, width, height, 0, 1, 1, 0, 0xFFFFFFFF, null));
        if (cursor != null) main.requestCursor(cursor);
    }

    public static RenderTarget targetFor(GuiRenderer instance, RenderTarget original) {
        return instance == renderer ? target : original;
    }

    // Run before the main GUI consumes the blit. Only this private renderer gets redirected.
    public static void renderPending(GpuBufferSlice fog, MultiBufferSource.BufferSource buffers,
            SubmitNodeCollector collector, FeatureRenderDispatcher dispatcher) {
        if (!pending) return;
        pending = false;
        if (renderer == null) renderer = new GuiRenderer(layer, buffers, collector, dispatcher, List.of());
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(
                target.getColorTexture(), 0, target.getDepthTexture(), 1.0);
        renderer.render(fog);
        renderer.endFrame();
    }

    private static boolean inRect(int[] r, int x, int y) {
        return x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3];
    }
}
