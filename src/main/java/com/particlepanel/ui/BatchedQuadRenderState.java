// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;

/**
 * Single-{@link GuiElementRenderState} quad batch sharing one {@link RenderPipeline},
 * {@link TextureSetup}, pose matrix, and scissor clip. Collapses dozens of rounded-rect parts,
 * glyph quads, or 3D preview sprites into one element and zero GPU batch breaks.
 */
public final class BatchedQuadRenderState implements GuiElementRenderState {
    private final RenderPipeline pipeline;
    private final TextureSetup textureSetup;
    private final Matrix3x2f pose;
    private final ScreenRectangle scissorArea;
    private final ScreenRectangle bounds;
    private final float[] coords; // 8 floats per quad: x0, y0, x1, y1, u0, v0, u1, v1
    private final int[] colors;
    private final int count;

    private BatchedQuadRenderState(RenderPipeline pipeline, TextureSetup textureSetup, Matrix3x2f pose,
            ScreenRectangle scissorArea, ScreenRectangle bounds, float[] coords, int[] colors, int count) {
        this.pipeline = pipeline;
        this.textureSetup = textureSetup;
        this.pose = pose;
        this.scissorArea = scissorArea;
        this.bounds = bounds;
        this.coords = coords;
        this.colors = colors;
        this.count = count;
    }

    @Override
    public void buildVertices(VertexConsumer vc) {
        for (int i = 0; i < this.count; i++) {
            int off = i << 3;
            float x0 = this.coords[off];
            float y0 = this.coords[off + 1];
            float x1 = this.coords[off + 2];
            float y1 = this.coords[off + 3];
            float u0 = this.coords[off + 4];
            float v0 = this.coords[off + 5];
            float u1 = this.coords[off + 6];
            float v1 = this.coords[off + 7];
            int col = this.colors[i];
            vc.addVertexWith2DPose(this.pose, x0, y0).setUv(u0, v0).setColor(col);
            vc.addVertexWith2DPose(this.pose, x0, y1).setUv(u0, v1).setColor(col);
            vc.addVertexWith2DPose(this.pose, x1, y1).setUv(u1, v1).setColor(col);
            vc.addVertexWith2DPose(this.pose, x1, y0).setUv(u1, v0).setColor(col);
        }
    }

    @Override
    public RenderPipeline pipeline() {
        return this.pipeline;
    }

    @Override
    public TextureSetup textureSetup() {
        return this.textureSetup;
    }

    @Override
    public ScreenRectangle scissorArea() {
        return this.scissorArea;
    }

    @Override
    public ScreenRectangle bounds() {
        return this.bounds;
    }

    /** Mutable reusable accumulator producing immutable {@link BatchedQuadRenderState} snapshots. */
    public static final class Builder {
        private float[] coords;
        private int[] colors;
        private int count;
        private float minX;
        private float minY;
        private float maxX;
        private float maxY;

        public Builder(int initialCapacity) {
            int cap = Math.max(8, initialCapacity);
            this.coords = new float[cap << 3];
            this.colors = new int[cap];
            reset();
        }

        public void reset() {
            this.count = 0;
            this.minX = Float.POSITIVE_INFINITY;
            this.minY = Float.POSITIVE_INFINITY;
            this.maxX = Float.NEGATIVE_INFINITY;
            this.maxY = Float.NEGATIVE_INFINITY;
        }

        public boolean isEmpty() {
            return this.count == 0;
        }

        public void addQuad(float x0, float y0, float x1, float y1,
                float u0, float v0, float u1, float v1, int argb) {
            if ((argb >>> 24) == 0 || x1 <= x0 || y1 <= y0) {
                return;
            }
            if (this.count >= this.colors.length) {
                int newCap = this.colors.length << 1;
                float[] nc = new float[newCap << 3];
                int[] nl = new int[newCap];
                System.arraycopy(this.coords, 0, nc, 0, this.count << 3);
                System.arraycopy(this.colors, 0, nl, 0, this.count);
                this.coords = nc;
                this.colors = nl;
            }
            int off = this.count << 3;
            this.coords[off] = x0;
            this.coords[off + 1] = y0;
            this.coords[off + 2] = x1;
            this.coords[off + 3] = y1;
            this.coords[off + 4] = u0;
            this.coords[off + 5] = v0;
            this.coords[off + 6] = u1;
            this.coords[off + 7] = v1;
            this.colors[this.count] = argb;
            this.count++;

            if (x0 < this.minX) this.minX = x0;
            if (y0 < this.minY) this.minY = y0;
            if (x1 > this.maxX) this.maxX = x1;
            if (y1 > this.maxY) this.maxY = y1;
        }

        public void sprite(int x, int y, int size, int color) {
            addQuad(x, y, x + size, y + size, 0, 0, 1, 1, color);
        }

        public void submit(GuiGraphicsExtractor g, LinearDynamicTexture texture) {
            if (count == 0) return;
            submit(g, net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                    TextureSetup.singleTexture(texture.getTextureView(), texture.getSampler()));
        }

        private void submit(GuiGraphicsExtractor g, RenderPipeline pipeline, TextureSetup textureSetup) {
            if (this.count == 0 || pipeline == null || textureSetup == null || !(g instanceof GuiGraphicsAccess access)) {
                reset();
                return;
            }
            Matrix3x2f pose = new Matrix3x2f(g.pose());
            ScreenRectangle scissor = access.particlepanel$currentScissor();
            int bx0 = (int) Math.floor(this.minX);
            int by0 = (int) Math.floor(this.minY);
            int bx1 = (int) Math.ceil(this.maxX);
            int by1 = (int) Math.ceil(this.maxY);
            ScreenRectangle rect = new ScreenRectangle(bx0, by0, Math.max(1, bx1 - bx0), Math.max(1, by1 - by0))
                    .transformMaxBounds(pose);
            ScreenRectangle bounds = scissor != null ? scissor.intersection(rect) : rect;
            if (bounds != null) {
                float[] outCoords = new float[this.count << 3];
                int[] outColors = new int[this.count];
                System.arraycopy(this.coords, 0, outCoords, 0, this.count << 3);
                System.arraycopy(this.colors, 0, outColors, 0, this.count);
                access.particlepanel$submitElement(new BatchedQuadRenderState(
                        pipeline, textureSetup, pose, scissor, bounds, outCoords, outColors, this.count));
            }
            reset();
        }
    }
}
