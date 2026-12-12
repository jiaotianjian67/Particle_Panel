// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.mixin;

import com.particlepanel.panel.DustSpriteAccess;
import net.minecraft.client.particle.DustParticleBase;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(DustParticleBase.class)
public abstract class DustParticleBaseMixin implements DustSpriteAccess {
    @Shadow
    @Final
    private SpriteSet sprites;

    @Override
    public void particlepanel$updateDustSprite() {
        ((SingleQuadParticle) (Object) this).setSpriteFromAge(this.sprites);
    }
}
