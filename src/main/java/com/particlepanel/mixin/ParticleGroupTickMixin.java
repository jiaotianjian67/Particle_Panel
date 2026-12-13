// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.mixin;

import com.noone.particleex.util.IParticle;
import com.particlepanel.panel.FireworkParticleAccess;
import com.particlepanel.render.ParticleExtractFast;
import java.util.Optional;
import java.util.Queue;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.core.particles.ParticleLimit;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Single-pass O(N) poll/add tick compaction for {@link ParticleGroup} eliminating Guava/ArrayDeque
 * O(N*K) middle-element shifts during dense firework decay, and dispatching ParticlePanel-owned
 * particles directly to native ballistic updates without {@code ParticleEx.customTick()} overhead.
 */
@Mixin(value = ParticleGroup.class, priority = 1100)
public abstract class ParticleGroupTickMixin<P extends Particle> {
    @Shadow
    @Final
    protected ParticleEngine engine;
    @Shadow
    @Final
    protected Queue<P> particles;

    @Inject(method = "tickParticles", at = @At("HEAD"), cancellable = true)
    private void particlepanel$fastTickParticles(CallbackInfo ci) {
        boolean paused=com.particlepanel.panel.ShowRunner.isPaused();
        if ((!ParticleExtractFast.ENABLED && !paused) || this.particles.isEmpty()) {
            return;
        }
        int n = this.particles.size();
        for (int i = 0; i < n; i++) {
            P p = this.particles.poll();
            if (p == null) {
                break;
            }
            try {
                if (paused && p instanceof FireworkParticleAccess firework
                        && (firework.particlepanel$isNativeTick() || firework.particlepanel$isFullbright())) {
                    firework.particlepanel$freezePosition();
                } else if (p instanceof FireworkParticleAccess fpa && fpa.particlepanel$isNativeTick()) {
                    fpa.particlepanel$nativeTick();
                } else if (p instanceof IParticle ip) {
                    ip.customTick();
                } else {
                    p.tick();
                }
            } catch (Throwable t) {
                CrashReport report = CrashReport.forThrowable(t, "Ticking Particle");
                CrashReportCategory cat = report.addCategory("Particle being ticked");
                cat.setDetail("Particle", p::toString);
                cat.setDetail("Particle Type", () -> String.valueOf(p.getGroup()));
                throw new ReportedException(report);
            }
            if (p.isAlive()) {
                this.particles.add(p);
            } else {
                Optional<ParticleLimit> limit = p.getParticleLimit();
                if (limit.isPresent()) {
                    ((ParticleEngineAccess) this.engine).particlepanel$updateCount(limit.get(), -1);
                }
            }
        }
        ci.cancel();
    }
}
