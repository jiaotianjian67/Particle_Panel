// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import com.particlepanel.panel.SparkMotion.Kind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Shell dynamics inspired by <a href="https://github.com/TianKong-y/DynFirework">TianKong-y/DynFirework</a>.
 * Keep the original star sampling and lifetime curves. Only the execution of the per-spark
 * motion formulas changes, so short-lived, overlapping star heads retain their brightness.
 */
public final class FireworkPhysicsEngine {
    public static final boolean OPT_V5_A = Boolean.parseBoolean(System.getProperty("particlepanel.optV5A", "true"));
    private static final int MAX_ACTIVE_STARS = 4800;
    private static final Random RANDOM = new Random();
    private static final List<ActiveStar> STARS = new ArrayList<>();
    private static final List<ScheduledAction> SCHEDULED = new ArrayList<>();
    private static long tickClock;
    static void seed(long seed) { RANDOM.setSeed(seed); }

    private FireworkPhysicsEngine() {
    }

    public static void clear() {
        for (ActiveStar st : STARS) {
            if (st.headParticle != null) {
                st.headParticle.remove();
                st.headParticle = null;
            }
        }
        STARS.clear();
        SCHEDULED.clear();
    }

    /** Called only by the opt-in pair test, never in the render loop. */
    public static long devStateHash() {
        long h=1;
        for (ActiveStar s:STARS) {
            for (double v:new double[]{s.x,s.y,s.z,s.vx,s.vy,s.vz,s.baseRgb1,s.baseRgb2})
                h=31*h+Double.doubleToLongBits(v);
        }
        return h;
    }

    public static int activeStarCount() {
        return STARS.size();
    }

    /** Spawns a shell detonation or ground jet using true 20-TPS ballistic simulation. */
    public static void spawnShell(FireworkPreset preset, double[] origin, double scale, double yawDeg,
            String text, List<ColorFrame> colorFrames, double lifeScale, EffectParams effects,
            boolean sound, Minecraft client) {
        if (preset == null || origin == null || client == null || client.level == null) {
            return;
        }
        EffectParams fx = effects == null ? new EffectParams() : effects.copy();
        fx.clampValues();
        FireworkQuality quality = FireworkQuality.current();
        FireworkPhysicsProfile prof = FireworkPhysicsProfile.of(preset.family);
        double scaleNorm = Math.max(0.28, scale / 3.0) * preset.sizeScale;
        double lf = Math.max(0.4, Math.min(2.5, lifeScale));
        List<ColorFrame> frames = sanitizeFrames(colorFrames);

        if (prof.behavior == FireworkPhysicsProfile.Behavior.GROUND_JET) {
            spawnGroundJet(preset, origin, scaleNorm, yawDeg, frames, lf, fx, quality, prof, sound, client);
            return;
        }
        if (preset.family == FireworkFamily.WATERFALL) {
            spawnWaterfallCurtain(preset, origin, scaleNorm, yawDeg, frames, lf, fx, quality, prof);
            return;
        }

        // Dramatic multi-layered ignition core flash & expanding shockwave
        spawnIgnitionFlash(origin, scaleNorm, preset.color1, prof.flashIntensity * fx.brightness);
        if (prof.flashIntensity >= 1.1) {
            spawnShockwave(origin, scaleNorm, preset.color1, fx.brightness);
        }

        // Primary star burst
        int count = Math.max(12, (int) Math.round(prof.starCount * preset.densityScale * fx.density));
        if (preset.family == FireworkFamily.PALM) {
            count = Math.max(10, (int) Math.round(14 * preset.densityScale * fx.density));
        } else if (preset.family == FireworkFamily.CROSSETTE) {
            count = Math.max(18, (int) Math.round(44 * preset.densityScale * fx.density));
        }

        int life = clampInt((int) Math.round(prof.starLife * lf), 20, 320);
        double speedBase = prof.burstSpeed * Math.pow(scaleNorm, 0.85) * fx.burstPower;
        boolean spherical = "球形".equals(preset.family.category);
        if (spherical) {
            // Vary the shell radius as a unit so the slower interior stars do not erase
            // the spherical silhouette. Keep the explicit scale and burst-power controls.
            double variation = 0.84 + RANDOM.nextDouble() * 0.36;
            speedBase *= variation * 0.87;
            count = quality.shellCount(count, Math.pow(scaleNorm, 0.85) * fx.burstPower * variation);
        }
        List<double[]> dirs = generateDirections(preset, count, text, 0);
        double gravBase = prof.gravity * fx.gravity;
        double dragBase = adjustDrag(prof.linearDrag, fx.drag);
        // A slightly gentler deceleration lets the slower shell keep its spread.
        if (spherical) dragBase = Math.pow(dragBase, 0.87);
        final double waveDrag = dragBase;

        int c1 = ColorUtil.vivid(preset.color1, 0.12);
        int c2 = ColorUtil.vivid(preset.color2, 0.12);
        double swirlVal = (prof.behavior == FireworkPhysicsProfile.Behavior.SWIRL_BEE)
                ? (preset.family == FireworkFamily.BEES || preset.family == FireworkFamily.SWARM ? 0.085 : 0.048)
                : 0.0;

        emitStarWave(origin, dirs, yawDeg, speedBase, prof, dragBase, gravBase, swirlVal,
                life, c1, c2, preset.colorMode, frames, fx, quality,
                preset.family == FireworkFamily.CROSSETTE ? (int) Math.max(10, life * 0.30) : 0,
                preset.family == FireworkFamily.CRACKLE,
                prof.behavior == FireworkPhysicsProfile.Behavior.STROBE,
                1.0, spherical);

        // Secondary cores, concentric rings, or staggered breaks
        if (preset.family == FireworkFamily.PISTIL || preset.family == FireworkFamily.CHRYSANTHEMUM
                || preset.family == FireworkFamily.BALL_IN_BALL) {
            int innerCount = Math.max(24, count / 2);
            List<double[]> innerDirs = FireworkShapes.sphere(innerCount, RANDOM);
            int innerCol = ColorUtil.vivid(preset.family == FireworkFamily.CHRYSANTHEMUM ? 0xFFF4D6 : preset.color2, 0.15);
            emitStarWave(origin, innerDirs, yawDeg, speedBase * 0.46, prof, dragBase, gravBase * 0.85, 0.0,
                    (int) (life * 0.78), innerCol, 0xFFFFFF, ColorMode.SOLID, null, fx, quality,
                    0, false, false, 0.82, false);
        } else if (preset.family == FireworkFamily.DOUBLE_RING || preset.family == FireworkFamily.TRIPLE_RING) {
            List<double[]> ring2 = FireworkShapes.ring(Math.max(40, count / 2), -24, 0.65);
            emitStarWave(origin, ring2, yawDeg, speedBase * 0.74, prof, dragBase, gravBase, 0.0,
                    (int) (life * 0.92), c2, 0xFFFFFF, ColorMode.SOLID, null, fx, quality,
                    0, false, false, 0.92, false);
            if (preset.family == FireworkFamily.TRIPLE_RING) {
                List<double[]> ring3 = FireworkShapes.ring(Math.max(30, count / 3), 0, 0.42);
                emitStarWave(origin, ring3, yawDeg, speedBase * 0.50, prof, dragBase, gravBase, 0.0,
                        (int) (life * 0.85), 0xFFFFFF, c1, ColorMode.SOLID, null, fx, quality,
                        0, false, false, 0.85, false);
            }
        } else if (preset.family == FireworkFamily.SATURN) {
            List<double[]> satRing = FireworkShapes.ring(Math.max(48, count / 2), 58, 1.32);
            emitStarWave(origin, satRing, yawDeg, speedBase * 1.12, prof, dragBase, gravBase * 0.88, 0.0,
                    life, c2, 0xFFF4DC, ColorMode.SOLID, null, fx, quality, 0, false, false, 0.92, false);
        } else if (preset.family == FireworkFamily.DOUBLE_BURST || preset.family == FireworkFamily.TRIPLE_BURST
                || preset.family == FireworkFamily.MULTI_BREAK) {
            final double waveSpeed = speedBase;
            final int subCount2 = Math.max(40, count * 2 / 3);
            final int subCount3 = Math.max(32, count / 2);
            double[] off2 = new double[]{
                    origin[0] + (RANDOM.nextDouble() - 0.5) * 3.0 * scaleNorm,
                    origin[1] + (preset.family == FireworkFamily.MULTI_BREAK ? 2.8 : 0.8) * scaleNorm,
                    origin[2] + (RANDOM.nextDouble() - 0.5) * 3.0 * scaleNorm
            };
            SCHEDULED.add(new ScheduledAction(tickClock + 11, () -> {
                spawnIgnitionFlash(off2, scaleNorm * 0.82, preset.color2, fx.brightness * 1.2);
                List<double[]> pts2 = FireworkShapes.sphere(subCount2, RANDOM);
                emitStarWave(off2, pts2, yawDeg, waveSpeed * 0.78, prof, waveDrag, gravBase, 0.0,
                        (int) (life * 0.88), c2, 0xFFFFFF, ColorMode.GRADIENT, null, fx, quality, 0, false, false, 0.9, false);
                if (!ShowRunner.restoring() && sound && client.level != null) {
                    playSubBlast(client, off2, 0.85f, 1.15f);
                }
            }));
            if (preset.family == FireworkFamily.TRIPLE_BURST || preset.family == FireworkFamily.MULTI_BREAK) {
                double[] off3 = new double[]{
                        origin[0] + (RANDOM.nextDouble() - 0.5) * 4.0 * scaleNorm,
                        origin[1] - 2.0 * scaleNorm,
                        origin[2] + (RANDOM.nextDouble() - 0.5) * 4.0 * scaleNorm
                };
                SCHEDULED.add(new ScheduledAction(tickClock + 21, () -> {
                    spawnIgnitionFlash(off3, scaleNorm * 0.70, 0xFFF4D0, fx.brightness * 1.15);
                    List<double[]> pts3 = FireworkShapes.sphere(subCount3, RANDOM);
                    emitStarWave(off3, pts3, yawDeg, waveSpeed * 0.62, prof, waveDrag, gravBase, 0.0,
                            (int) (life * 0.80), 0xFFF7DC, c1, ColorMode.SOLID, null, fx, quality, 0, false, true, 0.85, false);
                    if (!ShowRunner.restoring() && sound && client.level != null) {
                        playSubBlast(client, off3, 0.80f, 1.30f);
                    }
                }));
            }
        }

        // Lingering smoke & falling embers at burst center
        if (fx.smoke > 0 && FireworkQuality.burstSmokeEnabled()) spawnBurstSmoke(origin, scaleNorm, fx.smoke);
        spawnBurstDebris(origin, scaleNorm, life, c1, fx.debris, fx.gravity, fx.brightness);

        // Delayed secondary crackle / twinkle audio for realism
        if (!ShowRunner.restoring() && sound && (preset.family == FireworkFamily.CRACKLE || preset.family == FireworkFamily.STROBE
                || preset.family == FireworkFamily.CROSSETTE || preset.family == FireworkFamily.GLITTER
                || preset.family == FireworkFamily.WILLOW || preset.family == FireworkFamily.CROWN)) {
            int delayTicks = preset.family == FireworkFamily.CROSSETTE ? Math.max(10, life * 3 / 10) : Math.max(16, life / 2);
            SCHEDULED.add(new ScheduledAction(tickClock + delayTicks, () -> {
                if (client.level != null) {
                    client.level.playLocalSound(origin[0], origin[1], origin[2],
                            SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS,
                            1.15f, 0.92f + RANDOM.nextFloat() * 0.25f, false);
                }
            }));
        }
    }

    private static void spawnGroundJet(FireworkPreset preset, double[] origin, double scaleNorm, double yawDeg,
            List<ColorFrame> frames, double lf, EffectParams fx, FireworkQuality quality, FireworkPhysicsProfile prof,
            boolean sound, Minecraft client) {
        int pulses = preset.family == FireworkFamily.MINE ? 3 : 22;
        int interval = preset.family == FireworkFamily.MINE ? 2 : 2;
        int c1 = ColorUtil.vivid(preset.color1, 0.12);
        int c2 = ColorUtil.vivid(preset.color2, 0.12);
        int perPulse = preset.family == FireworkFamily.MINE ? 42 : 12;
        double dragBase = adjustDrag(prof.linearDrag, fx.drag);
        double gravBase = prof.gravity * fx.gravity;
        int life = clampInt((int) Math.round(prof.starLife * lf), 22, 220);

        spawnIgnitionFlash(origin, scaleNorm * 0.75, preset.color1, fx.brightness);
        for (int p = 0; p < pulses; p++) {
            int delay = p * interval;
            Runnable emit = () -> {
                List<double[]> dirs = new ArrayList<>(perPulse);
                double spreadCone = preset.family == FireworkFamily.MINE ? 0.52 : (preset.family == FireworkFamily.VOLCANO ? 0.34 : 0.24);
                for (int i = 0; i < perPulse; i++) {
                    double ang = RANDOM.nextDouble() * Math.PI * 2.0;
                    double rad = RANDOM.nextDouble() * spreadCone;
                    double vy = 0.72 + RANDOM.nextDouble() * 0.42;
                    dirs.add(new double[]{Math.cos(ang) * rad, vy, Math.sin(ang) * rad});
                }
                emitStarWave(origin, dirs, yawDeg, prof.burstSpeed * Math.pow(scaleNorm, 0.72) * fx.burstPower,
                        prof, dragBase, gravBase, 0.0, life, c1, c2, preset.colorMode, frames, fx, quality, 0, false, false, 0.95, false);
                if (!ShowRunner.restoring() && sound && client.level != null && RANDOM.nextFloat() < 0.35f) {
                    client.level.playLocalSound(origin[0], origin[1], origin[2],
                            SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS,
                            0.55f, 1.15f + RANDOM.nextFloat() * 0.25f, false);
                }
            };
            if (delay == 0) {
                emit.run();
            } else {
                SCHEDULED.add(new ScheduledAction(tickClock + delay, emit));
            }
        }
    }

    public static void tick(Minecraft client) {
        if (client == null || client.level == null) {
            if (!STARS.isEmpty() || !SCHEDULED.isEmpty()) {
                clear();
            }
            return;
        }
        tickClock++;

        for (Iterator<ScheduledAction> it = SCHEDULED.iterator(); it.hasNext(); ) {
            ScheduledAction act = it.next();
            if (tickClock >= act.dueTick) {
                it.remove();
                try {
                    act.action.run();
                } catch (RuntimeException ignored) {
                    // Never break simulation tick on an individual sub-burst.
                }
            }
        }

        if (STARS.isEmpty()) {
            return;
        }

        int trackedNow = Runner.trackedCount();
        int headInterval = trackedNow >= 24000 ? 3 : trackedNow >= 14000 ? 2 : 1;
        boolean shaders = FireworkShaderState.active();
        double headroom = trackedNow > 32000 ? 0.25 : (trackedNow > 22000 ? 0.55 : 1.0);
        boolean optA = OPT_V5_A;
        Camera cam = (optA && client.gameRenderer != null) ? client.gameRenderer.getMainCamera() : null;
        boolean hasCam = cam != null;
        double camX = 0.0, camY = 0.0, camZ = 0.0;
        double fwdX = 0.0, fwdY = 0.0, fwdZ = 1.0;
        if (hasCam) {
            Vec3 cPos = cam.position();
            Vec3 fwd = Vec3.directionFromRotation(cam.xRot(), cam.yRot());
            camX = cPos.x;
            camY = cPos.y;
            camZ = cPos.z;
            fwdX = fwd.x;
            fwdY = fwd.y;
            fwdZ = fwd.z;
        }
        List<ActiveStar> spawnedSubStars = null;

        for (int i = STARS.size() - 1; i >= 0; i--) {
            ActiveStar st = STARS.get(i);
            st.age++;
            if (st.age > st.maxAge) {
                if (st.crackle && !st.isSubStar && trackedNow < Runner.MAX_TRACKED - 400) {
                    spawnCrackleBurst(st);
                }
                removeStar(i);
                continue;
            }

            double px = st.x;
            double py = st.y;
            double pz = st.z;

            double speed = Math.sqrt(st.vx * st.vx + st.vy * st.vy + st.vz * st.vz);
            double dragFactor = st.linearDrag / (1.0 + st.quadDrag * speed);
            st.vx *= dragFactor;
            st.vy *= dragFactor;
            st.vz *= dragFactor;
            st.vy -= st.gravity;

            if (st.swirl != 0.0) {
                double rx = -st.vz * st.swirl;
                double rz = st.vx * st.swirl;
                st.vx += rx + (RANDOM.nextDouble() - 0.5) * 0.04;
                st.vz += rz + (RANDOM.nextDouble() - 0.5) * 0.04;
                st.vy += (RANDOM.nextDouble() - 0.5) * 0.03;
            }
            // Gentle atmospheric wind drift
            st.vx += 0.0012;
            st.vz += 0.0005;

            st.x += st.vx;
            st.y += st.vy;
            st.z += st.vz;

            // Crossette mid-air split into 4 orthogonal bright stars
            if (st.splitAt > 0 && !st.splitDone && st.age >= st.splitAt && STARS.size() < MAX_ACTIVE_STARS - 16) {
                st.splitDone = true;
                spawnIgnitionFlash(new double[]{st.x, st.y, st.z}, 0.36, st.baseRgb1, st.brightness * 1.1);
                if (spawnedSubStars == null) {
                    spawnedSubStars = new ArrayList<>(16);
                }
                createCrossetteChildren(st, spawnedSubStars);
                removeStar(i);
                continue;
            }

            double lifeT = st.age / (double) Math.max(1, st.maxAge);
            int curRgb = resolveStarColor(st, lifeT);

            float r = ((curRgb >> 16) & 0xFF) / 255f;
            float g = ((curRgb >> 8) & 0xFF) / 255f;
            float b = (curRgb & 0xFF) / 255f;

            // Incandescent white-hot ignition blend on early burst ticks (restrained to preserve colour saturation)
            if (st.age <= 4) {
                double hot = (5 - st.age) * (shaders ? 0.03 : 0.05) * Math.min(1.4, st.brightness);
                r = (float) Math.min(1.0, r + (1.0 - r) * hot);
                g = (float) Math.min(1.0, g + (0.98 - g) * hot);
                b = (float) Math.min(1.0, b + (0.88 - b) * hot);
            }

            // Cooling fade at final 25% of lifetime + optional Strobe modulation
            float alpha = lifeT > 0.72 ? (float) Math.max(0.08, 1.0 - (lifeT - 0.72) / 0.28) : 1.0f;
            boolean hold = false;
            if (st.strobeFreq > 0.0) {
                double sWave = 0.5 + 0.5 * Math.sin(st.age * st.strobeFreq + st.strobePhase);
                if (sWave < 0.34) {
                    hold = true;
                    alpha *= 0.18f;
                } else {
                    r = Math.min(1.0f, r * 1.15f + 0.15f);
                    g = Math.min(1.0f, g * 1.15f + 0.15f);
                    b = Math.min(1.0f, b * 1.15f + 0.15f);
                }
            }

            double headSize = Math.max(0.4, Math.min(4.0, st.size * (0.78 + 0.28 * st.brightness) * (lifeT > 0.75 ? 0.72 : 1.0)));

            if (shaders) {
                headSize *= 0.88;
            } else if (st.spherical && st.age <= 6) {
                headSize *= 1.0 + (7 - st.age) * 0.026;
            } else if (st.age > 6) {
                headSize *= 0.92;
            }

            if (optA) {
                float peak = Math.max(r, Math.max(g, b));
                r = enhanceStarChroma(r, peak);
                g = enhanceStarChroma(g, peak);
                b = enhanceStarChroma(b, peak);
                float newPeak = Math.max(r, Math.max(g, b));
                if (newPeak > 0.05f && newPeak < 0.98f) {
                    float lift = Math.min(1.22f, 0.98f / newPeak);
                    r = Math.min(1.0f, r * lift);
                    g = Math.min(1.0f, g * lift);
                    b = Math.min(1.0f, b * lift);
                }
                // Keep the peak bright on a compact footprint, even with shader bloom.
                float visAlpha = (hold && alpha <= 0.3f) ? 0.0f : alpha;
                float persistentSize = (float) Math.min(4.0, headSize * (shaders ? 0.98 : 1.0));
                if (st.headParticle == null || !st.headParticle.isAlive()) {
                    st.headParticle = Runner.spawnPersistentHead(
                            px, py, pz, r, g, b, visAlpha, persistentSize, st.maxAge + 8);
                    if (st.headParticle instanceof FireworkParticleAccess acc) {
                        acc.particlepanel$updateHeadPos(st.x, st.y, st.z);
                    }
                } else {
                    if (st.headParticle instanceof FireworkParticleAccess acc) {
                        acc.particlepanel$updateHeadPos(st.x, st.y, st.z);
                    }
                    if (st.headParticle instanceof FireworkQuadAccess quad) {
                        quad.particlepanel$setVisuals(r, g, b, visAlpha, persistentSize);
                    }
                }
                if (!shaders && (st.age == 1
                        || (st.strobeFreq > 0.0 && alpha > 0.85f && RANDOM.nextFloat() < 0.28f))) {
                    Runner.spawnTracked(
                            ParticleCatalog.FIREWORK.create(toRgbInt(r, g, b), 1.0),
                            st.x, st.y, st.z, st.x, st.y, st.z,
                            0.45f + 0.55f * r, 0.45f + 0.55f * g, 0.45f + 0.55f * b, 0.92f,
                            st.vx * 0.25, st.vy * 0.25, st.vz * 0.25,
                            5, null, 0, true);
                }

                // Distance-accumulated ember trail with area-preserving LOD & behind-camera throttling
                double effTrail = st.trailRate * headroom;
                if (effTrail > 0.02 && (!hold || RANDOM.nextFloat() < 0.4f)) {
                    double stepDist = Math.sqrt(st.vx * st.vx + st.vy * st.vy + st.vz * st.vz);
                    double distLod = 1.0;
                    boolean behindCam = false;
                    if (hasCam) {
                        double dx = st.x - camX;
                        double dy = st.y - camY;
                        double dz = st.z - camZ;
                        double camDist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (camDist > 45.0) {
                            distLod = Math.min(2.1, 1.0 + (camDist - 45.0) / 55.0);
                        }
                        double dot = dx * fwdX + dy * fwdY + dz * fwdZ;
                        behindCam = dot < -8.0;
                    }
                    // Dense trails already overlap. Limit distant widening to keep strands distinct.
                    double areaComp = Math.min(1.14, Math.sqrt(distLod));
                    if (behindCam) {
                        distLod *= 3.0;
                    }
                    double rateClamped = Math.max(0.45, Math.min(1.0, effTrail));
                    double spacing = (st.quality.spacing / rateClamped) * distLod;
                    st.trailAccum += stepDist;
                    int emitCount = Math.min(st.quality.trailLimit, (int) (st.trailAccum / spacing));
                    if (emitCount > 0) {
                        st.trailAccum -= emitCount * spacing;
                        if (st.trailAccum > spacing) {
                            st.trailAccum = spacing * 0.5;
                        }
                        int trailRgb;
                        if (st.trailWarmGold) {
                            trailRgb = ColorUtil.lerp(0xFFE7A8, 0xFF8C24, Math.min(1.0, lifeT * 0.85));
                        } else {
                            trailRgb = ColorUtil.lerp(curRgb, 0xFFE0A8, 0.14);
                        }
                        float tr = ((trailRgb >> 16) & 0xFF) / 255f;
                        float tg = ((trailRgb >> 8) & 0xFF) / 255f;
                        float tb = (trailRgb & 0xFF) / 255f;
                        int tLife = Math.max(5, (int) Math.round(st.trailLife * 0.86 * (1.0 - lifeT * 0.45)));
                        for (int s = 0; s < emitCount; s++) {
                            double frac = (s + 0.5) / emitCount;
                            double tx = px + (st.x - px) * frac + (RANDOM.nextDouble() - 0.5) * 0.05;
                            double ty = py + (st.y - py) * frac + (RANDOM.nextDouble() - 0.5) * 0.05;
                            double tz = pz + (st.z - pz) * frac + (RANDOM.nextDouble() - 0.5) * 0.05;
                            double tSize = Math.max(shaders ? 0.38 : 0.55,
                                    Math.min(3.6, headSize * (0.43 + 0.15 * RANDOM.nextDouble()) * areaComp));
                            double tvx = st.vx * 0.14 + (RANDOM.nextDouble() - 0.5) * 0.025;
                            double tvy = st.vy * 0.14 - 0.015;
                            double tvz = st.vz * 0.14 + (RANDOM.nextDouble() - 0.5) * 0.025;
                            Runner.spawnTracked(
                                    Runner.fireworkDust(trailRgb, tSize),
                                    tx, ty, tz, tx, ty, tz,
                                    tr, tg, tb, 0.95f,
                                    tvx, tvy, tvz,
                                    tLife, st.trailWarmGold ? Kind.GOLD : Kind.EMBER, 0, true);
                        }
                    }
                }
            } else {
                // Spawn fullbright star head particle with smooth velocity interpolation
                boolean emitHead = st.age == 1 || st.strobeFreq > 0
                        || (st.age + i) % headInterval == 0;
                if (emitHead && (!hold || alpha > 0.3f)) {
                    // Increase colour separation at the same peak channel. Neutral sparks stay neutral.
                    float peak = Math.max(r, Math.max(g, b));
                    r = enhanceStarChroma(r, peak);
                    g = enhanceStarChroma(g, peak);
                    b = enhanceStarChroma(b, peak);
                    float newPeak = Math.max(r, Math.max(g, b));
                    if (newPeak > 0.05f && newPeak < 0.98f) {
                        float lift = Math.min(1.22f, 0.98f / newPeak);
                        r = Math.min(1.0f, r * lift);
                        g = Math.min(1.0f, g * lift);
                        b = Math.min(1.0f, b * lift);
                    }
                    int headRgb = toRgbInt(r, g, b);
                    Runner.spawnTracked(
                            Runner.fireworkDust(headRgb, headSize),
                            px, py, pz, st.x, st.y, st.z,
                            r, g, b, alpha,
                            st.vx * 0.75, st.vy * 0.75, st.vz * 0.75,
                            3, Kind.HEAD, 0, true);
                    if (!shaders && (st.age == 1
                            || (st.strobeFreq > 0.0 && alpha > 0.85f && RANDOM.nextFloat() < 0.28f))) {
                        Runner.spawnTracked(
                                ParticleCatalog.FIREWORK.create(headRgb, 1.0),
                                st.x, st.y, st.z, st.x, st.y, st.z,
                                0.45f + 0.55f * r, 0.45f + 0.55f * g, 0.45f + 0.55f * b, 0.92f,
                                st.vx * 0.25, st.vy * 0.25, st.vz * 0.25,
                                5, null, 0, true);
                    }
                }

                // Sub-stepped physical ember trail along (px,py,pz) -> (x,y,z)
                double effTrail = st.trailRate * headroom;
                if (effTrail > 0.02 && (!hold || RANDOM.nextFloat() < 0.4f)) {
                    double stepDist = Math.sqrt(st.vx * st.vx + st.vy * st.vy + st.vz * st.vz);
                    int subSteps = Math.max(1, Math.min(st.quality.trailLimit, (int) Math.ceil(stepDist * 1.45 * effTrail)));
                    int trailRgb;
                    if (st.trailWarmGold) {
                        trailRgb = ColorUtil.lerp(0xFFE7A8, 0xFF8C24, Math.min(1.0, lifeT * 0.85));
                    } else {
                        trailRgb = ColorUtil.lerp(curRgb, 0xFFE0A8, 0.14);
                    }
                    float tr = ((trailRgb >> 16) & 0xFF) / 255f;
                    float tg = ((trailRgb >> 8) & 0xFF) / 255f;
                    float tb = (trailRgb & 0xFF) / 255f;
                    int tLife = Math.max(6, (int) Math.round(st.trailLife * (1.0 - lifeT * 0.45)));
                    for (int s = 0; s < subSteps; s++) {
                        if (s > 0 && effTrail < 0.85 && RANDOM.nextDouble() > effTrail) {
                            continue;
                        }
                        double frac = (s + 0.5) / subSteps;
                        double tx = px + (st.x - px) * frac + (RANDOM.nextDouble() - 0.5) * 0.06;
                        double ty = py + (st.y - py) * frac + (RANDOM.nextDouble() - 0.5) * 0.06;
                        double tz = pz + (st.z - pz) * frac + (RANDOM.nextDouble() - 0.5) * 0.06;

                        double tSize = Math.max(shaders ? 0.38 : 0.55,
                                Math.min(3.5, headSize * (0.43 + 0.15 * RANDOM.nextDouble())));
                        double tvx = st.vx * 0.14 + (RANDOM.nextDouble() - 0.5) * 0.025;
                        double tvy = st.vy * 0.14 - 0.015;
                        double tvz = st.vz * 0.14 + (RANDOM.nextDouble() - 0.5) * 0.025;
                        Runner.spawnTracked(
                                Runner.fireworkDust(trailRgb, tSize),
                                tx, ty, tz, tx, ty, tz,
                                tr, tg, tb, 0.95f,
                                tvx, tvy, tvz,
                                tLife, st.trailWarmGold ? Kind.GOLD : Kind.EMBER, 0, true);
                    }
                }
            }

            if (st.crackle && !st.isSubStar && lifeT > 0.72 && RANDOM.nextDouble() < 0.09) {
                spawnCrackleBurst(st);
            }
        }

        if (spawnedSubStars != null && !spawnedSubStars.isEmpty()) {
            STARS.addAll(spawnedSubStars);
        }
    }

    private static void removeStar(int i) {
        ActiveStar dead = STARS.get(i);
        if (dead.headParticle != null) {
            dead.headParticle.remove();
            dead.headParticle = null;
        }
        int last = STARS.size() - 1;
        if (last != i) STARS.set(i, STARS.get(last));
        STARS.remove(last);
    }

    private static void spawnWaterfallCurtain(FireworkPreset preset, double[] origin, double scaleNorm, double yawDeg,
            List<ColorFrame> frames, double lf, EffectParams fx, FireworkQuality quality, FireworkPhysicsProfile prof) {
        int count = Math.max(24, (int) Math.round(90 * preset.densityScale * fx.density));
        int pulses = 14;
        double yawRad = Math.toRadians(yawDeg);
        double cosY = Math.cos(yawRad);
        double sinY = Math.sin(yawRad);
        int c1 = ColorUtil.vivid(preset.color1, 0.12);
        int c2 = ColorUtil.vivid(preset.color2, 0.12);
        double dragBase = adjustDrag(prof.linearDrag, fx.drag);
        double gravBase = prof.gravity * fx.gravity;
        int life = clampInt((int) Math.round(prof.starLife * lf), 30, 260);
        spawnIgnitionFlash(origin, scaleNorm * 0.7, c1, fx.brightness);
        int perPulse = Math.max(4, count / 4);
        for (int p = 0; p < pulses; p++) {
            int delay = p * 3;
            Runnable emit = () -> {
                for (int i = 0; i < perPulse && STARS.size() < MAX_ACTIVE_STARS; i++) {
                    double u = (RANDOM.nextDouble() * 2.0 - 1.0) * 6.5 * scaleNorm;
                    double w = (RANDOM.nextDouble() - 0.5) * 1.4 * scaleNorm;
                    double rx = -u * cosY - w * sinY;
                    double rz = -u * sinY + w * cosY;
                    ActiveStar st = new ActiveStar(quality);
                    st.x = origin[0] + rx;
                    st.y = origin[1] + (RANDOM.nextDouble() - 0.5) * 0.6;
                    st.z = origin[2] + rz;
                    st.vx = (RANDOM.nextDouble() - 0.5) * 0.08;
                    st.vy = -0.10 - RANDOM.nextDouble() * 0.16;
                    st.vz = (RANDOM.nextDouble() - 0.5) * 0.08;
                    st.baseRgb1 = frames != null && !frames.isEmpty() ? frames.get(0).rgb : c1;
                    st.baseRgb2 = c2;
                    st.linearDrag = dragBase;
                    st.quadDrag = prof.quadDrag;
                    st.gravity = gravBase;
                    st.size = prof.starSize;
                    st.trailRate = prof.trailRate * fx.trail;
                    st.trailLife = prof.trailLife;
                    st.trailWarmGold = true;
                    st.brightness = fx.brightness;
                    st.maxAge = life;
                    st.frames = frames;
                    STARS.add(st);
                }
            };
            if (delay == 0) emit.run(); else SCHEDULED.add(new ScheduledAction(tickClock + delay, emit));
        }
    }

    private static void emitStarWave(double[] origin, List<double[]> dirs, double yawDeg, double speedBase,
            FireworkPhysicsProfile prof, double dragBase, double gravBase, double swirl, int life,
            int c1, int c2, ColorMode colorMode, List<ColorFrame> frames, EffectParams fx, FireworkQuality quality,
            int splitAt, boolean crackle, boolean strobe, double scaleWeight, boolean spherical) {
        if (dirs.isEmpty()) {
            return;
        }
        double yawRad = Math.toRadians(yawDeg);
        double cosY = Math.cos(yawRad);
        double sinY = Math.sin(yawRad);
        int n = dirs.size();
        for (int i = 0; i < n && STARS.size() < MAX_ACTIVE_STARS; i++) {
            double[] p = dirs.get(i);
            double u = p[0];
            double v = p[1];
            double w = p[2];
            double rx = -u * cosY - w * sinY;
            double rz = -u * sinY + w * cosY;

            // Organic velocity jitter so bursts look natural rather than sterile geometric shells
            double jitter = 0.90 + RANDOM.nextDouble() * 0.22;
            // Spread the existing ~23% inner stars across latitudes instead of pulling
            // random clusters out of the outer shell. The sphere uses golden-angle order.
            if (spherical && (i * 13 % 57) < 13) {
                jitter *= 0.56 + RANDOM.nextDouble() * 0.26;
            }
            double vx = rx * speedBase * jitter + (RANDOM.nextDouble() - 0.5) * 0.04;
            double vy = v * speedBase * jitter + (RANDOM.nextDouble() - 0.5) * 0.04;
            double vz = rz * speedBase * jitter + (RANDOM.nextDouble() - 0.5) * 0.04;

            int starCol1;
            int starCol2;
            if (frames != null && !frames.isEmpty()) {
                starCol1 = frames.get(0).rgb;
                starCol2 = frames.get(frames.size() - 1).rgb;
            } else if (colorMode == ColorMode.RAINBOW) {
                starCol1 = ColorUtil.hsv((i + 0.5) / n * 360.0 + RANDOM.nextDouble() * 18.0, 0.92, 1.0);
                starCol2 = ColorUtil.vivid(starCol1, 0.10);
            } else if (colorMode == ColorMode.GRADIENT) {
                starCol1 = ColorUtil.vivid(ColorUtil.lerp(c1, c2, (i + 0.5) / n), 0.12);
                starCol2 = ColorUtil.vivid(c2, 0.10);
            } else {
                starCol1 = c1;
                starCol2 = c2;
            }

            ActiveStar st = new ActiveStar(quality);
            st.x = origin[0] + rx * 0.15;
            st.y = origin[1] + v * 0.15;
            st.z = origin[2] + rz * 0.15;
            st.vx = vx;
            st.vy = vy;
            st.vz = vz;
            st.baseRgb1 = starCol1;
            st.baseRgb2 = starCol2;
            st.linearDrag = dragBase;
            st.quadDrag = prof.quadDrag;
            st.gravity = gravBase;
            st.swirl = swirl;
            st.size = prof.starSize * scaleWeight;
            st.trailRate = prof.trailRate * fx.trail;
            st.trailLife = Math.max(6, (int) Math.round(prof.trailLife * (0.75 + 0.25 * fx.trail)));
            st.trailWarmGold = prof.trailWarmGold;
            st.brightness = fx.brightness;
            st.maxAge = Math.max(16, (int) Math.round(life * (0.88 + RANDOM.nextDouble() * 0.24)));
            st.splitAt = splitAt > 0 ? Math.max(6, splitAt + RANDOM.nextInt(5) - 2) : 0;
            st.crackle = crackle;
            st.strobeFreq = strobe ? (1.25 + RANDOM.nextDouble() * 0.75) : (fx.twinkle > 1.25 ? 0.95 : 0.0);
            st.strobePhase = RANDOM.nextDouble() * Math.PI * 2.0;
            st.frames = frames;
            st.spherical = spherical;
            STARS.add(st);
        }
    }

    private static void createCrossetteChildren(ActiveStar parent, List<ActiveStar> out) {
        double speed = Math.max(0.32, Math.hypot(parent.vx, Math.hypot(parent.vy, parent.vz)) * 0.92 + 0.34);
        double[] axis = new double[]{parent.vx, parent.vy, parent.vz};
        double len = Math.sqrt(axis[0] * axis[0] + axis[1] * axis[1] + axis[2] * axis[2]);
        if (len < 1e-4) {
            axis[0] = 0; axis[1] = 1; axis[2] = 0;
        } else {
            axis[0] /= len; axis[1] /= len; axis[2] /= len;
        }
        double[] up = Math.abs(axis[1]) < 0.85 ? new double[]{0, 1, 0} : new double[]{1, 0, 0};
        double[] u = cross(axis, up);
        normalize(u);
        double[] v = cross(axis, u);
        normalize(v);

        double[][] dirs = {
                {u[0], u[1], u[2]},
                {-u[0], -u[1], -u[2]},
                {v[0], v[1], v[2]},
                {-v[0], -v[1], -v[2]}
        };
        int childCol = RANDOM.nextBoolean() ? 0xFFF7E0 : parent.baseRgb2;
        for (double[] d : dirs) {
            ActiveStar child = new ActiveStar(parent.quality);
            child.x = parent.x;
            child.y = parent.y;
            child.z = parent.z;
            child.vx = parent.vx * 0.25 + d[0] * speed;
            child.vy = parent.vy * 0.25 + d[1] * speed + 0.08;
            child.vz = parent.vz * 0.25 + d[2] * speed;
            child.baseRgb1 = ColorUtil.vivid(childCol, 0.12);
            child.baseRgb2 = parent.baseRgb1;
            child.linearDrag = 0.915;
            child.quadDrag = 0.032;
            child.gravity = parent.gravity * 1.1;
            child.size = Math.max(1.5, parent.size * 0.74);
            child.trailRate = Math.max(0.65, parent.trailRate * 0.85);
            child.trailLife = 12;
            child.trailWarmGold = false;
            child.brightness = parent.brightness;
            child.maxAge = Math.max(18, parent.maxAge - parent.age);
            child.isSubStar = true;
            out.add(child);
        }
    }

    private static void spawnCrackleBurst(ActiveStar st) {
        for (int i = 0; i < 4; i++) {
            double ang = RANDOM.nextDouble() * Math.PI * 2.0;
            double z = RANDOM.nextDouble() * 2.0 - 1.0;
            double r = Math.sqrt(Math.max(0.0, 1.0 - z * z));
            double spd = 0.35 + RANDOM.nextDouble() * 0.35;
            double vx = Math.cos(ang) * r * spd;
            double vy = z * spd;
            double vz = Math.sin(ang) * r * spd;
            int col = i == 0 ? 0xFFFFFF : 0xFFE484;
            Runner.spawnTracked(
                    ParticleCatalog.FIREWORK.create(col, 1.0),
                    st.x, st.y, st.z, st.x, st.y, st.z,
                    1.0f, 0.94f, 0.72f, 1.0f,
                    vx, vy, vz, 8,
                    Kind.CRACKLE, 0, true);
        }
    }

    private static void spawnIgnitionFlash(double[] origin, double scaleNorm, int accentColor, double brightness) {
        boolean shaders = FireworkShaderState.active();
        int coreCount = Math.max(8, Math.min(20, (int) Math.round(14 * brightness)));
        int warmCore = ColorUtil.lerp(0xFFFFFF, ColorUtil.vivid(accentColor, 0.15), shaders ? 0.78 : 0.25);
        float cr = ((warmCore >> 16) & 0xFF) / 255f;
        float cg = ((warmCore >> 8) & 0xFF) / 255f;
        float cb = (warmCore & 0xFF) / 255f;
        double coreSize = (shaders ? 0.48 : 0.82) * Math.min(4.0, 3.2 * Math.min(1.3, 0.8 + scaleNorm * 0.3));
        for (int i = 0; i < coreCount; i++) {
            double ox = (RANDOM.nextDouble() - 0.5) * 0.9 * scaleNorm;
            double oy = (RANDOM.nextDouble() - 0.5) * 0.9 * scaleNorm;
            double oz = (RANDOM.nextDouble() - 0.5) * 0.9 * scaleNorm;
            Runner.spawnTracked(
                    Runner.fireworkDust(warmCore, coreSize),
                    origin[0] + ox, origin[1] + oy, origin[2] + oz,
                    origin[0], origin[1], origin[2],
                    cr, cg, cb, 1.0f,
                    ox * 0.2, oy * 0.2, oz * 0.2,
                    6, Kind.CORE, 0, true);
        }
    }

    private static void spawnShockwave(double[] origin, double scaleNorm, int accentColor, double brightness) {
        int base = OPT_V5_A ? 20 : 28;
        int ringCount = Math.max(14, Math.min(40, (int) Math.round(base * brightness)));
        int col = ColorUtil.lerp(0xFFFBE6, ColorUtil.vivid(accentColor, 0.12), 0.3);
        float cr = ((col >> 16) & 0xFF) / 255f;
        float cg = ((col >> 8) & 0xFF) / 255f;
        float cb = (col & 0xFF) / 255f;
        double ringSize = OPT_V5_A ? 1.8 : 1.6;
        double spd = 1.85 * Math.pow(scaleNorm, 0.6);
        for (int i = 0; i < ringCount; i++) {
            double a = (i / (double) ringCount) * Math.PI * 2.0;
            double vx = Math.cos(a) * spd;
            double vz = Math.sin(a) * spd;
            double vy = (RANDOM.nextDouble() - 0.5) * 0.08;
            Runner.spawnTracked(
                    Runner.fireworkDust(col, ringSize),
                    origin[0], origin[1], origin[2], origin[0], origin[1], origin[2],
                    cr, cg, cb, 0.95f, vx, vy, vz, 10,
                    Kind.RING, 0, true);
        }
    }

    private static void spawnBurstSmoke(double[] origin, double scaleNorm, double smokeMult) {
        int base = OPT_V5_A ? 20 : 28;
        int count = (int) Math.round(base * smokeMult);
        double smokeSize = OPT_V5_A ? 3.1 : 2.8;
        for (int i = 0; i < count; i++) {
            double a = RANDOM.nextDouble() * Math.PI * 2.0;
            double b = RANDOM.nextDouble() * 2.0 - 1.0;
            double r = Math.sqrt(Math.max(0.0, 1.0 - b * b));
            double rad = Math.cbrt(RANDOM.nextDouble()) * 2.4 * scaleNorm;
            double ox = Math.cos(a) * r * rad;
            double oy = b * rad;
            double oz = Math.sin(a) * r * rad;
            Runner.spawnTracked(
                    ParticleCatalog.WHITE_SMOKE.create(0xC0B8A8, smokeSize),
                    origin[0] + ox, origin[1] + oy, origin[2] + oz,
                    origin[0], origin[1], origin[2],
                    0.75f, 0.72f, 0.68f, 0.62f,
                    ox * 0.025, 0.015, oz * 0.025, 72,
                    Kind.SMOKE, 0, false);
        }
    }

    private static void spawnBurstDebris(double[] origin, double scaleNorm, int life, int color,
            double debrisMult, double gravityMult, double brightness) {
        int base = OPT_V5_A ? 32 : 48;
        int count = (int) Math.round(base * debrisMult);
        if (count <= 0) {
            return;
        }
        int debLife = Math.min(180, Math.max(45, life + 25));
        double g = 0.014 * gravityMult;
        double speedScale = Math.pow(scaleNorm, 0.6);
        int col = ColorUtil.lerp(0xFFB45C, color, 0.25);
        float cr = ((col >> 16) & 0xFF) / 255f;
        float cg = ((col >> 8) & 0xFF) / 255f;
        float cb = (col & 0xFF) / 255f;
        double debSize = Math.min(1.85, (OPT_V5_A ? 1.24 : 1.15) * Math.min(1.4, brightness));
        for (int i = 0; i < count; i++) {
            double a = RANDOM.nextDouble() * Math.PI * 2.0;
            double b = RANDOM.nextDouble() * 2.0 - 1.0;
            double ring = Math.sqrt(Math.max(0.0, 1.0 - b * b));
            double spd = (0.35 + RANDOM.nextDouble() * 0.65) * speedScale;
            double vx = Math.cos(a) * ring * spd;
            double vy = b * spd;
            double vz = Math.sin(a) * ring * spd;
            Runner.spawnTracked(
                    Runner.fireworkDust(col, debSize),
                    origin[0], origin[1], origin[2], origin[0], origin[1], origin[2],
                    cr, cg, cb, 0.92f, vx, vy, vz, debLife, Kind.DEBRIS, g, true);
        }
    }

    private static void playSubBlast(Minecraft client, double[] pos, float vol, float pitch) {
        client.level.playLocalSound(pos[0], pos[1], pos[2],
                SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, vol, pitch, false);
    }

    private static List<double[]> generateDirections(FireworkPreset preset, int count, String text, int seedIdx) {
        return switch (preset.family) {
            case NEBULA -> FireworkShapes.sphereShell(count, RANDOM, 0.35);
            case RING -> FireworkShapes.ring(count, 0, 1.0);
            case DOUBLE_RING -> FireworkShapes.ring(count, 18, 1.0);
            case TRIPLE_RING -> FireworkShapes.ring(count, 20, 1.0);
            case TILT_RING -> FireworkShapes.ring(count, 36, 1.0);
            case PISTIL -> FireworkShapes.ring(count, 0, 1.0);
            case SATURN -> FireworkShapes.sphere(count, RANDOM);
            case HEART -> FireworkShapes.heart(count);
            case STAR5 -> FireworkShapes.star(count, 5, 0.45);
            case STAR6 -> FireworkShapes.star(count, 6, 0.50);
            case CROSS -> FireworkShapes.cross(count);
            case X_CROSS -> FireworkShapes.xCross(count);
            case SNOWFLAKE -> FireworkShapes.snowflake(count);
            case SMILEY -> FireworkShapes.smiley(count);
            case BUTTERFLY -> FireworkShapes.butterfly(count);
            case ROSE -> FireworkShapes.rose(count);
            case LOTUS -> FireworkShapes.lotus(count);
            case CUBE -> FireworkShapes.cubeEdges(count);
            case GALAXY -> FireworkShapes.galaxy(count, 3, RANDOM);
            case SPIRAL -> FireworkShapes.spiral2D(count, 2.5);
            case PALM -> {
                List<double[]> palm = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    double a = (i / (double) count) * Math.PI * 2.0 + RANDOM.nextDouble() * 0.25;
                    double elev = 0.25 + (i % 3) * 0.28 + RANDOM.nextDouble() * 0.15;
                    double hor = Math.sqrt(Math.max(0.1, 1.0 - elev * elev * 0.5));
                    palm.add(new double[]{Math.cos(a) * hor, elev, Math.sin(a) * hor});
                }
                yield palm;
            }
            case WATERFALL -> FireworkShapes.waterfall(count, RANDOM);
            case PEACOCK -> FireworkShapes.peacock(count);
            case FAN -> FireworkShapes.fan(count, 130, 9);
            case PINWHEEL -> FireworkShapes.pinwheel(count);
            case WAVE -> FireworkShapes.wave(count);
            case TORNADO -> FireworkShapes.tornado(count);
            case FISH -> FireworkShapes.fishSwarm(count, RANDOM);
            case HORSETAIL -> FireworkShapes.horsetail(count);
            case DIAMOND -> FireworkShapes.diamond(count);
            case TRIANGLE -> FireworkShapes.triangle(count);
            case NOTE -> FireworkShapes.note(count);
            case GHOST -> FireworkShapes.ghost(count, RANDOM);
            case PARACHUTE -> FireworkShapes.parachute(count);
            case SERPENT -> FireworkShapes.serpent(count);
            case JELLYFISH -> FireworkShapes.jellyfishCap(count, RANDOM);
            case COMET -> FireworkShapes.line(count, 1.6, 0.65, 0.4, 0.25, RANDOM);
            case METEOR -> FireworkShapes.line(count, -1.8, -0.5, -0.4, 0.25, RANDOM);
            case ROCKET -> FireworkShapes.line(count, 0.15, 2.1, 0.15, 0.18, RANDOM);
            case TEXT -> {
                String content = text != null && !text.isBlank() ? text : preset.defaultText;
                List<double[]> raw = FireworkText.points(content);
                if (raw.size() <= count) {
                    yield raw;
                }
                List<double[]> sampled = new ArrayList<>(count);
                int step = Math.max(1, raw.size() / count);
                for (int i = 0; i < raw.size() && sampled.size() < count; i += step) {
                    sampled.add(raw.get(i));
                }
                yield sampled;
            }
            default -> FireworkShapes.sphere(count, RANDOM);
        };
    }

    private static int resolveStarColor(ActiveStar st, double lifeT) {
        if (st.frames != null && st.frames.size() >= 2) {
            List<ColorFrame> fs = st.frames;
            if (lifeT <= fs.get(0).at) {
                return fs.get(0).rgb;
            }
            for (int i = 1; i < fs.size(); i++) {
                ColorFrame prev = fs.get(i - 1);
                ColorFrame next = fs.get(i);
                if (lifeT <= next.at) {
                    double span = Math.max(0.001, next.at - prev.at);
                    return ColorUtil.lerp(prev.rgb, next.rgb, (lifeT - prev.at) / span);
                }
            }
            return fs.get(fs.size() - 1).rgb;
        }
        if (st.trailWarmGold && lifeT > 0.45) {
            return ColorUtil.lerp(st.baseRgb1, 0xFFAE38, (lifeT - 0.45) / 0.55 * 0.65);
        }
        return ColorUtil.lerp(st.baseRgb1, st.baseRgb2, Math.min(1.0, lifeT * 0.75));
    }

    private static List<ColorFrame> sanitizeFrames(List<ColorFrame> frames) {
        if (frames == null || frames.isEmpty()) {
            return null;
        }
        List<ColorFrame> copy = new ArrayList<>(frames.size());
        for (ColorFrame f : frames) {
            if (f != null) {
                copy.add(f.copy());
            }
        }
        copy.sort(Comparator.comparingDouble(f -> f.at));
        return copy.isEmpty() ? null : copy;
    }

    private static double adjustDrag(double linearDrag, double dragMult) {
        double loss = (1.0 - linearDrag) * dragMult;
        return Math.max(0.75, Math.min(0.985, 1.0 - loss));
    }

    private static int clampInt(int v, int min, int max) {
        return v < min ? min : (v > max ? max : v);
    }

    private static float enhanceStarChroma(float channel, float peak) {
        return Math.max(0.0f, peak - (peak - channel) * 1.18f);
    }

    private static int toRgbInt(float r, float g, float b) {
        int ir = clampInt(Math.round(r * 255f), 0, 255);
        int ig = clampInt(Math.round(g * 255f), 0, 255);
        int ib = clampInt(Math.round(b * 255f), 0, 255);
        return (ir << 16) | (ig << 8) | ib;
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{
                a[1] * b[2] - a[2] * b[1],
                a[2] * b[0] - a[0] * b[2],
                a[0] * b[1] - a[1] * b[0]
        };
    }

    private static void normalize(double[] v) {
        double len = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (len > 1e-6) {
            v[0] /= len;
            v[1] /= len;
            v[2] /= len;
        }
    }

    private static final class ActiveStar {
        final FireworkQuality quality;

        ActiveStar(FireworkQuality quality) {
            this.quality = quality;
        }

        double x, y, z;
        double vx, vy, vz;
        int baseRgb1;
        int baseRgb2;
        double linearDrag;
        double quadDrag;
        double gravity;
        double swirl;
        double size;
        double trailRate;
        int trailLife;
        boolean trailWarmGold;
        double brightness;
        int age;
        int maxAge;
        int splitAt;
        boolean splitDone;
        boolean crackle;
        double strobeFreq;
        double strobePhase;
        List<ColorFrame> frames;
        boolean isSubStar;
        boolean spherical;
        net.minecraft.client.particle.Particle headParticle;
        double trailAccum = 0.18;
    }

    private record ScheduledAction(long dueTick, Runnable action) {
    }
}
