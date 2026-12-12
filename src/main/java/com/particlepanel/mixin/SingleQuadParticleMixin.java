// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.mixin;

import com.particlepanel.panel.FireworkQuadAccess;
import com.particlepanel.render.ParticleExtractFast;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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
    @Shadow
    protected float roll;
    @Shadow
    protected float oRoll;

    @Shadow
    public abstract SingleQuadParticle.FacingCameraMode getFacingCameraMode();

    @Shadow
    protected abstract void extractRotatedQuad(QuadParticleRenderState state, Camera camera, Quaternionf rotation, float partialTick);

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

    @Override
    public void particlepanel$tickSparkVisual(byte sparkKind, int t, float baseAlpha, float fade, float opacity) {
        switch (sparkKind) {
            case 1 -> this.alpha = Math.max(0.0f, baseAlpha * (1.0f - t * 0.35f) * opacity);
            case 2 -> {
                this.rCol = Math.max(0.32f, this.rCol * 0.976f);
                this.gCol = Math.max(0.11f, this.gCol * 0.932f);
                this.bCol = Math.max(0.03f, this.bCol * 0.875f);
                this.alpha = Math.max(0.0f, (1.0f - t * fade) * opacity);
            }
            case 3 -> {
                this.rCol = Math.max(0.22f, this.rCol * 0.968f);
                this.gCol = Math.max(0.18f, this.gCol * 0.958f);
                this.bCol = Math.max(0.16f, this.bCol * 0.950f);
                this.alpha = Math.max(0.0f, (1.0f - t * fade) * opacity);
            }
            case 4 -> this.alpha = Math.max(0.0f, 0.85f * (1.0f - t * 0.11f) * opacity);
            case 5 -> this.alpha = Math.max(0.0f, (1.0f - t * fade) * opacity);
            case 6 -> this.alpha = Math.max(0.0f, (1.0f - t * 0.14f) * opacity);
            case 7 -> this.alpha = Math.max(0.0f, (1.0f - t * 0.18f) * opacity);
            case 8 -> this.alpha = Math.max(0.0f, (1.0f - t * 0.22f) * opacity);
            case 9 -> this.alpha = Math.max(0.0f, 0.58f * (1.0f - t * 0.014f) * opacity);
            default -> {
            }
        }
    }

    @Inject(method = "extract", at = @At("HEAD"), cancellable = true)
    private void particlepanel$fastExtract(QuadParticleRenderState state, Camera camera, float partialTick, CallbackInfo ci) {
        if (!ParticleExtractFast.ENABLED) {
            return;
        }
        Quaternionf q = ParticleExtractFast.scratchQuat();
        this.getFacingCameraMode().setRotation(q, camera, partialTick);
        if (this.roll != 0.0F) {
            q.rotateZ(Mth.lerp(partialTick, this.oRoll, this.roll));
        }
        this.extractRotatedQuad(state, camera, q, partialTick);
        ci.cancel();
    }
}
