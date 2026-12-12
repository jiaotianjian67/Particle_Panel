// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Lightweight frame-delta exponential animation engine for UI hover transitions,
 * click pulses, sliding tab indicators, modal reveals, and smooth dock gliding.
 */
public final class UiAnimator {
    private static final class Entry {
        float value;
        long lastSeenFrame;

        Entry(float value, long lastSeenFrame) {
            this.value = value;
            this.lastSeenFrame = lastSeenFrame;
        }
    }

    private static final Map<String, Entry> VALUES = new HashMap<>();
    private static long lastNs;
    private static float dt = 0.016f;
    private static long frameSeq;

    private static int clickX = -9999;
    private static int clickY = -9999;
    private static long clickNs;
    private static boolean anyMovedThisFrame;

    private UiAnimator() {
    }

    /** Advances the animation clock once per rendered GUI frame. */
    public static void beginFrame() {
        anyMovedThisFrame = false;
        long now = System.nanoTime();
        if (lastNs != 0L) {
            float raw = (now - lastNs) / 1_000_000_000.0f;
            dt = Math.max(0.001f, Math.min(0.05f, raw));
        } else {
            dt = 0.016f;
        }
        lastNs = now;
        frameSeq++;
        if ((frameSeq & 127L) == 0L && VALUES.size() > 256) {
            Iterator<Map.Entry<String, Entry>> it = VALUES.entrySet().iterator();
            while (it.hasNext()) {
                if (frameSeq - it.next().getValue().lastSeenFrame > 240L) {
                    it.remove();
                }
            }
        }
    }

    public static float dt() {
        return dt;
    }

    public static boolean hadActiveAnimations() {
        return anyMovedThisFrame || (clickNs != 0L && (System.nanoTime() - clickNs) <= 170_000_000L);
    }

    /** Clears all cached animation state (called when closing editor screens). */
    public static void clear() {
        VALUES.clear();
        lastNs = 0L;
        clickNs = 0L;
        clickX = -9999;
        clickY = -9999;
    }

    /** Resets keys matching a prefix so a modal/drawer replays its reveal animation cleanly. */
    public static void reset(String key) {
        if (key != null) {
            VALUES.remove(key);
        }
    }

    /** Records a mouse click position so interactive widgets inside it show a subtle press pulse. */
    public static void notifyClick(int mx, int my) {
        clickX = mx;
        clickY = my;
        clickNs = System.nanoTime();
    }

    /** Returns a decaying click-pulse level {@code [0..1]} if the last click landed inside the box. */
    public static float clickPulseAt(int x, int y, int w, int h) {
        if (clickNs == 0L || clickX < x || clickX >= x + w || clickY < y || clickY >= y + h) {
            return 0.0f;
        }
        float ageSec = (System.nanoTime() - clickNs) / 1_000_000_000.0f;
        if (ageSec < 0.0f || ageSec > 0.16f) {
            return 0.0f;
        }
        return 1.0f - easeOutCubic(ageSec / 0.16f);
    }

    public static float smooth(String key, float target, float speed) {
        return smooth(key, target, speed, target);
    }

    public static float smooth(String key, float target, float speed, float initial) {
        Entry e = VALUES.get(key);
        if (e == null) {
            anyMovedThisFrame |= Math.abs(target - initial) >= 0.0008f;
            VALUES.put(key, new Entry(initial, frameSeq));
            return initial;
        }
        e.lastSeenFrame = frameSeq;
        if (Math.abs(target - e.value) < 0.0008f) {
            e.value = target;
            return target;
        }
        float factor = 1.0f - (float) Math.exp(-speed * dt);
        e.value += (target - e.value) * factor;
        anyMovedThisFrame = true;
        return e.value;
    }

    public static float hoverLevel(String key, boolean hovered) {
        return smooth(key, hovered ? 1.0f : 0.0f, 18.0f, hovered ? 1.0f : 0.0f);
    }

    public static float easeOutCubic(float t) {
        float c = Math.max(0.0f, Math.min(1.0f, t));
        float inv = 1.0f - c;
        return 1.0f - inv * inv * inv;
    }

    public static int withAlpha(int argb, float alphaMul) {
        int a = (argb >>> 24) & 0xFF;
        int na = Math.max(0, Math.min(255, Math.round(a * Math.max(0.0f, Math.min(1.0f, alphaMul)))));
        return (na << 24) | (argb & 0xFFFFFF);
    }
}
