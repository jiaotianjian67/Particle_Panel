// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.mixin;

import com.particlepanel.panel.FireworkQuadAccess;
import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Primitive visual cooling, alpha fading, size tapering, and live star-head updates for
 * {@link SingleQuadParticle} instances controlled by {@link com.particlepanel.panel.FireworkPhysicsEngine}
 * and {@link com.particlepanel.panel.ShowRunner}.
 */
@Mixin(SingleQuadParticle.class)
public abstract class SingleQuadParticleMixin implements FireworkQuadAccess {
    @Shadow
    protected float quadSize;
    @Shadow
    protected float rCol;
    @Shadow
    protected float gCol;
    @Shadow
    protected float bCol;
    @Shadow
    protected float alpha;

    @Unique
    private boolean particlepanel$hasVisualRamp;
    @Unique
    private float particlepanel$rCool = 1.0f;
    @Unique
    private float particlepanel$gCool = 1.0f;
    @Unique
    private float particlepanel$bCool = 1.0f;
    @Unique
    private float particlepanel$rFloor;
    @Unique
    private float particlepanel$gFloor;
    @Unique
    private float particlepanel$bFloor;
    @Unique
    private float particlepanel$alphaFade;
    @Unique
    private float particlepanel$sizeStart;
    @Unique
    private float particlepanel$sizeEnd;

    @Override
    public void particlepanel$configureBallisticVisual(
            float rCool, float gCool, float bCool,
            float rFloor, float gFloor, float bFloor,
            float alphaFadePerTick, float sizeStart, float sizeEnd) {
        this.particlepanel$hasVisualRamp = true;
        this.particlepanel$rCool = rCool;
        this.particlepanel$gCool = gCool;
        this.particlepanel$bCool = bCool;
        this.particlepanel$rFloor = rFloor;
        this.particlepanel$gFloor = gFloor;
        this.particlepanel$bFloor = bFloor;
        this.particlepanel$alphaFade = alphaFadePerTick;
        this.particlepanel$sizeStart = 0.1125f * sizeStart;
        this.particlepanel$sizeEnd = 0.1125f * sizeEnd;
        if (sizeStart > 0) this.quadSize = this.particlepanel$sizeStart;
    }

    @Override
    public void particlepanel$setVisuals(float r, float g, float b, float alpha, float size) {
        this.rCol = r;
        this.gCol = g;
        this.bCol = b;
        this.alpha = alpha;
        this.quadSize = 0.1125f * size;
    }

    @Override
    public void particlepanel$tickVisuals(int age, int lifetime) {
        if (!this.particlepanel$hasVisualRamp) {
            return;
        }
        if (this.particlepanel$rCool < 0.9999f) {
            this.rCol = Math.max(this.particlepanel$rFloor, this.rCol * this.particlepanel$rCool);
        }
        if (this.particlepanel$gCool < 0.9999f) {
            this.gCol = Math.max(this.particlepanel$gFloor, this.gCol * this.particlepanel$gCool);
        }
        if (this.particlepanel$bCool < 0.9999f) {
            this.bCol = Math.max(this.particlepanel$bFloor, this.bCol * this.particlepanel$bCool);
        }
        if (this.particlepanel$alphaFade > 0.0f) {
            this.alpha = Math.max(0.0f, this.alpha - this.particlepanel$alphaFade);
        }
        if (this.particlepanel$sizeStart > 0.0f && lifetime > 0) {
            float t = Math.min(1.0f, age / (float) lifetime);
            this.quadSize = this.particlepanel$sizeStart + (this.particlepanel$sizeEnd - this.particlepanel$sizeStart) * t;
        }
    }
}
