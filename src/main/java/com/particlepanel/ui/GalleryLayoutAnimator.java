// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Critically damped spring animator for responsive gallery card bounds {@code (relX, relY, w, h)}.
 * Uses a shared angular frequency across all axes so resizing stretches cards evenly without
 * overlapping siblings, while column-count reflows glide along a smooth non-linear S-curve with
 * zero overshoot.
 */
public final class GalleryLayoutAnimator {
    private static final float OMEGA = 14.0f;

    private static final class CardState {
        float x;
        float y;
        float w;
        float h;
        float vx;
        float vy;
        float vw;
        float vh;
        long seenFrame;

        CardState(float x, float y, float w, float h, long seenFrame) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.seenFrame = seenFrame;
        }
    }

    private final Map<String, CardState> states = new HashMap<>();
    private long frameSeq;
    private float frameDt = 0.016f;
    private int lastCols;
    private int lastRowStep;

    public void reset() {
        this.states.clear();
        this.frameSeq = 0L;
        this.lastCols = 0;
        this.lastRowStep = 0;
    }

    public int lastCols() {
        return this.lastCols;
    }

    public int lastRowStep() {
        return this.lastRowStep;
    }

    public void beginFrame(int cols, int rowStep, float dt) {
        this.frameSeq++;
        this.frameDt = Math.max(0.001f, Math.min(0.05f, dt));
        this.lastCols = Math.max(1, cols);
        this.lastRowStep = Math.max(1, rowStep);
    }

    public void step(String key, float targetX, float targetY, float targetW, float targetH, int[] outRect) {
        CardState st = this.states.get(key);
        if (st == null) {
            st = new CardState(targetX, targetY, targetW, targetH, this.frameSeq);
            this.states.put(key, st);
        } else {
            st.seenFrame = this.frameSeq;
            float dt = this.frameDt;
            float decay = (float) Math.exp(-OMEGA * dt);

            float dx = st.x - targetX;
            if (Math.abs(dx) < 0.12f && Math.abs(st.vx) < 0.5f) {
                st.x = targetX;
                st.vx = 0.0f;
            } else {
                float kx = st.vx + OMEGA * dx;
                st.x = targetX + (dx + kx * dt) * decay;
                st.vx = (st.vx - OMEGA * kx * dt) * decay;
            }

            float dy = st.y - targetY;
            if (Math.abs(dy) < 0.12f && Math.abs(st.vy) < 0.5f) {
                st.y = targetY;
                st.vy = 0.0f;
            } else {
                float ky = st.vy + OMEGA * dy;
                st.y = targetY + (dy + ky * dt) * decay;
                st.vy = (st.vy - OMEGA * ky * dt) * decay;
            }

            float dw = st.w - targetW;
            if (Math.abs(dw) < 0.12f && Math.abs(st.vw) < 0.5f) {
                st.w = targetW;
                st.vw = 0.0f;
            } else {
                float kw = st.vw + OMEGA * dw;
                st.w = targetW + (dw + kw * dt) * decay;
                st.vw = (st.vw - OMEGA * kw * dt) * decay;
            }

            float dh = st.h - targetH;
            if (Math.abs(dh) < 0.12f && Math.abs(st.vh) < 0.5f) {
                st.h = targetH;
                st.vh = 0.0f;
            } else {
                float kh = st.vh + OMEGA * dh;
                st.h = targetH + (dh + kh * dt) * decay;
                st.vh = (st.vh - OMEGA * kh * dt) * decay;
            }
        }
        outRect[0] = Math.round(st.x);
        outRect[1] = Math.round(st.y);
        outRect[2] = Math.round(st.w);
        outRect[3] = Math.round(st.h);
    }

    public void endFrame() {
        Iterator<Map.Entry<String, CardState>> it = this.states.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().seenFrame != this.frameSeq) {
                it.remove();
            }
        }
    }
}
