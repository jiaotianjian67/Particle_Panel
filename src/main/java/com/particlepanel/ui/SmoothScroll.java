// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

/**
 * Exponentially damped smooth scroll offset helper for lists, inspectors, galleries,
 * dropdowns, and timeline lanes. Wheel input updates target smoothly; direct scrollbar
 * dragging or resets snap both current and target immediately.
 */
public final class SmoothScroll {
    private float current;
    private float target;
    private int max;

    public int value() {
        return Math.round(this.current);
    }

    public int targetValue() {
        return Math.round(this.target);
    }

    public int max() {
        return this.max;
    }

    public boolean isMoving() {
        return Math.abs(this.target - this.current) > 0.15f;
    }

    public void setMax(int max) {
        this.max = Math.max(0, max);
        if (this.target > this.max) {
            this.target = this.max;
        } else if (this.target < 0f) {
            this.target = 0f;
        }
        if (this.current > this.max) {
            this.current = this.max;
        } else if (this.current < 0f) {
            this.current = 0f;
        }
    }

    public int update() {
        float diff = this.target - this.current;
        if (Math.abs(diff) < 0.15f) {
            this.current = this.target;
        } else {
            float factor = 1.0f - (float) Math.exp(-16.0f * UiAnimator.dt());
            this.current += diff * factor;
        }
        if (this.current < 0f) {
            this.current = 0f;
        } else if (this.current > this.max) {
            this.current = this.max;
        }
        return Math.round(this.current);
    }

    public void wheel(double scrollY, double pxPerNotch) {
        float next = this.target - (float) (scrollY * pxPerNotch);
        this.target = Math.max(0f, Math.min(this.max, next));
    }

    public void setTarget(int value) {
        this.target = Math.max(0f, Math.min(this.max, value));
    }

    public void jumpTo(int value) {
        float c = Math.max(0, Math.min(this.max, value));
        this.target = c;
        this.current = c;
    }

    public void reset() {
        this.target = 0f;
        this.current = 0f;
    }
}
