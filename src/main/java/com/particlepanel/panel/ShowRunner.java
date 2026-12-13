// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import com.particlepanel.viewport.GizmoMath;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Plays a {@link Show}: schedules each shot, builds the firework scene and spawns it through
 * {@link Runner}. Also handles the rising launch trail, blast sounds and looping.
 */
public final class ShowRunner {
    private static final int TRAIL_TICKS = 26;
    private static final Random RANDOM = new Random();
    private static final List<Rocket> ROCKETS = new ArrayList<>();

    private static boolean hosted;
    private static boolean paused;

    public static boolean isPaused() { return paused; }
    public static boolean canPause() {
        return playing || paused || FireworkPhysicsEngine.activeStarCount()>0;
    }

    public static void setPaused(boolean value) {
        if (paused==value) return;
        paused=value;
        if (paused) Runner.freezeFireworks();
        com.particlepanel.ui.UiFrameCache.markDirty();
    }
    private static long sessionSeed;
    private static float hostYaw;
    public static String hostedName() { return hosted ? show.name : ""; }

    public static Vec3 hostedCenter() {
        return hosted ? center(show, origin) : null;
    }

    public static Vec3 center(Show source, double[] base) {
        double x=0, y=0, z=0;
        int count=0;
        for (Shot shot : source.shots) {
            if (!shot.enabled) continue;
            x+=shot.offX;
            y+=shot.offY;
            z+=shot.offZ;
            count++;
        }
        int n=Math.max(1,count);
        return new Vec3(base[0]+x/n,base[1]+y/n,base[2]+z/n);
    }

    private static boolean restoring;
    static boolean restoring() { return restoring; }

    /** Replay only recent physics on a large seek. Keep original shot indices for seed derivation. */
    public static void advanceHosted(Minecraft client,int target) {
        if (target-age>420) {
            FireworkPhysicsEngine.clear();
            clearRockets();
            PENDING.clear();
            age=target-420;
            while (nextShot<show.shots.size() && show.shots.get(nextShot).time<age) nextShot++;
        }
        long until=System.nanoTime()+4_000_000L;
        try {
            for(int i=0; hosted && age<target && i<24; i++) {
                restoring=target-age>2;
                FireworkPhysicsEngine.tick(client);
                tick(client);
                if ((age==45 || age==190 || age==390) && System.getProperty("particlepanel.loopbackTest")!=null) {
                    org.slf4j.LoggerFactory.getLogger("ParticlePanel").info("[PAIR] run={} frame={} stars={} hash={}",
                            show.shots.size()==1 ? 1 : 2,age,FireworkPhysicsEngine.activeStarCount(),FireworkPhysicsEngine.devStateHash());
                }
                if (System.nanoTime()>=until) break;
            }
        } finally {
            restoring=false;
        }
    }

    public static boolean isHosted() { return hosted; }

    public static void playHosted(Show source, Minecraft client, long seed, float yaw) {
        stop();
        playAt(source,client,new double[]{source.manualX,source.manualY,source.manualZ});
        hosted=true;
        sessionSeed=seed;
        hostYaw=yaw;
        RANDOM.setSeed(seed);
        FireworkPhysicsEngine.seed(seed);
    }

    private static Show show;
    private static double[] origin;
    private static int age;
    private static boolean playing;
    private static boolean stashed;
    private static int nextShot;
    private static int duration;
    private static final List<Pending> PENDING = new ArrayList<>();
    private static final Map<Long, Double> GROUND_CACHE = new HashMap<>();
    private static ClientLevel lastGroundLevel;
    private static long lastGroundCacheResetMs;

    private ShowRunner() {
    }

    public static void play(Show source, Minecraft client) {
        playAt(source, client, null);
    }

    /** Plays a show at an explicit origin (used by the command-block replay payload). */
    public static void playAt(Show source, Minecraft client, double[] forcedOrigin) {
        if (client == null || client.player == null || client.level == null || source == null) {
            return;
        }
        Show copy = source.copy();
        copy.clampValues();
        setPaused(false);
        hosted = false;
        show = copy;
        origin = forcedOrigin != null ? forcedOrigin.clone() : resolveOrigin(client, copy);
        age = 0;
        playing = true;
        nextShot = 0;
        duration = copy.durationTicks();
        PENDING.clear();
        clearRockets();
        stashed = false;
    }

    public static void stop() {
        setPaused(false);
        hosted = false;
        playing = false;
        PENDING.clear();
        clearRockets();
        FireworkPhysicsEngine.clear();
    }

    private static void clearRockets() {
        for (Rocket rocket : ROCKETS) rocket.remove();
        ROCKETS.clear();
    }

    public static boolean isPlaying() {
        return playing;
    }

    public static int age() {
        return age;
    }

    public static int duration() {
        return duration;
    }

    public static int shotCount() {
        return show == null ? 0 : show.shots.size();
    }

    /** Fires a single shot immediately (preview button). */
    public static boolean preview(Show source, Shot shot, Minecraft client) {
        if (client == null || client.player == null || client.level == null) {
            return false;
        }
        FireworkPreset preset = shot.preset();
        if (preset == null) {
            return false;
        }
        double[] base = resolveOrigin(client, source);
        double[] pos = shotPosition(base, shot);
        List<ColorFrame> frames = shot.colorFrames.isEmpty() ? null : shot.colorFrames;
        FireworkPhysicsEngine.spawnShell(preset, pos, shot.scale, yawOf(client), shot.text,
                frames, shot.lifeScale(), shot.effects, shot.sound, client);
        if (shot.sound) {
            playBlast(client, pos, shot.scale, preset.family);
        }
        return true;
    }

    public static void tick(Minecraft client) {
        if (!playing || paused) {
            return;
        }
        if (client == null || client.player == null || client.level == null || show == null) {
            stop();
            return;
        }
        for (Iterator<Rocket> rockets = ROCKETS.iterator(); rockets.hasNext(); ) {
            Rocket rocket = rockets.next();
            if (age >= rocket.start && age <= rocket.end) {
                int dur = Math.max(1, rocket.end - rocket.start);
                double t = (age - rocket.start) / (double) dur;
                double[] p0 = rocket.last;
                double[] p1 = GizmoMath.evalParabola(rocket.from, rocket.to, 1.0 - Math.pow(1.0 - t, 1.85));
                rocket.last = p1;

                double segDx = p1[0] - p0[0];
                double segDy = p1[1] - p0[1];
                double segDz = p1[2] - p0[2];
                double segDist = Math.sqrt(segDx * segDx + segDy * segDy + segDz * segDz);

                rocket.advance(p0, segDx, segDy, segDz);
                // Keep the core overlapping even during the fastest part of the ascent.
                boolean optA = FireworkPhysicsEngine.OPT_V5_A;
                double trailSpacing = optA ? 0.18 : 0.105;
                int maxSub = optA ? 48 : 96;
                int subSteps = Math.max(1, Math.min(maxSub, (int) Math.ceil(segDist / trailSpacing)));
                float coreStart = optA ? 1.56f : 1.48f;
                float coreEnd = optA ? 0.90f : 0.85f;
                int sparkMod = optA ? 4 : 6;
                for (int sub = 1; sub <= subSteps; sub++) {
                    double frac = sub / (double) subSteps;
                    double tx = p0[0] + segDx * frac + (RANDOM.nextDouble() - 0.5) * 0.035;
                    double ty = p0[1] + segDy * frac + (RANDOM.nextDouble() - 0.5) * 0.035;
                    double tz = p0[2] + segDz * frac + (RANDOM.nextDouble() - 0.5) * 0.035;
                    boolean hotCore = (sub & 1) == 0;
                    Runner.spawnBallisticDust(
                            tx, ty, tz,
                            1.0f, hotCore ? 0.94f : 0.78f, hotCore ? 0.74f : 0.34f, 1.0f,
                            segDx * 0.035 + (RANDOM.nextDouble() - 0.5) * 0.014,
                            segDy * 0.035 - 0.012,
                            segDz * 0.035 + (RANDOM.nextDouble() - 0.5) * 0.014,
                            15, coreStart, coreEnd,
                            0.86f, 0.006f, 0.0f, 0.0f,
                            0.975f, 0.928f, 0.865f, 0.32f, 0.12f, 0.04f,
                            true);
                    if (sub % sparkMod == 0) {
                        Runner.spawnBallisticDust(
                                tx + (RANDOM.nextDouble() - 0.5) * 0.14,
                                ty + (RANDOM.nextDouble() - 0.5) * 0.14,
                                tz + (RANDOM.nextDouble() - 0.5) * 0.14,
                                1.0f, 0.68f, 0.24f, 0.90f,
                                (RANDOM.nextDouble() - 0.5) * 0.04, -0.025, (RANDOM.nextDouble() - 0.5) * 0.04,
                                11, 0.88f, 0.30f,
                                0.84f, 0.008f, 0.0f, 0.0f,
                                0.970f, 0.920f, 0.850f, 0.28f, 0.10f, 0.03f,
                                true);
                    }
                }
                if (((age - rocket.start) & 1) == 0) {
                    Runner.spawnBallisticOption(
                            ParticleCatalog.WHITE_SMOKE.create(0xC2BCB2, 1.0),
                            p1[0], p1[1], p1[2],
                            0.76f, 0.74f, 0.70f, 0.45f,
                            segDx * 0.04, 0.014, segDz * 0.04, 22,
                            0.96f, -0.001f, 0.0f, 0.0f, true, false);
                }
            }
            if (age > rocket.end) {
                rocket.remove();
                rockets.remove();
            }
        }
        for (Iterator<Pending> iterator = PENDING.iterator(); iterator.hasNext(); ) {
            Pending pending = iterator.next();
            if (age >= pending.due) {
                if (hosted) FireworkPhysicsEngine.seed(pending.seed);
                FireworkPhysicsEngine.spawnShell(pending.preset, pending.origin, pending.scale, pending.yaw,
                        pending.text, pending.colorFrames, pending.lifeScale, pending.effects, pending.sound, client);
                if (pending.sound && !restoring) {
                    playBlast(client, pending.origin, pending.scale, pending.preset.family);
                }
                iterator.remove();
            }
        }
        // clampValues() sorted our private snapshot. Consume each event only once per loop.
        while (nextShot < show.shots.size() && show.shots.get(nextShot).time <= age) {
            Shot shot = show.shots.get(nextShot++);
            if (shot.enabled) fire(client, shot);
        }
        age++;
        if (!hosted && !show.loop && !stashed && age > duration + 1) {
            stashed = true;
            ShowStore.stash(show);
        }
        if (age > duration) {
            if (show.loop) {
                age = 0;
                nextShot = 0;
                clearRockets();
                origin = resolveOrigin(client, show);
                PENDING.clear();
            } else if (age > duration + 200) {
                stop();
            }
        }
    }

    private static void fire(Minecraft client, Shot shot) {
        FireworkPreset preset = shot.preset();
        if (preset == null) {
            return;
        }
        long seed = sessionSeed + 0x9E3779B97F4A7C15L * nextShot;
        if (hosted) RANDOM.setSeed(seed);
        double[] pos = shotPosition(origin, shot);
        double yaw = hosted ? hostYaw : yawOf(client);
        List<ColorFrame> frames = shot.colorFrames.isEmpty() ? null : new ArrayList<>(shot.colorFrames);
        EffectParams fx = shot.effects == null ? new EffectParams() : shot.effects.copy();
        boolean launch = shot.launch && show != null && show.launchTrails
                && FireworkPhysicsProfile.of(preset.family).behavior != FireworkPhysicsProfile.Behavior.GROUND_JET;
        boolean sound = shot.sound && (show == null || show.sounds);
        if (launch) {
            double[] launchPos = shot.customLaunch
                    ? new double[]{origin[0] + shot.launchX, origin[1] + shot.launchY, origin[2] + shot.launchZ}
                    : new double[]{pos[0], groundBelow(client, pos), pos[2]};
            Rocket rocket = new Rocket(age, age + TRAIL_TICKS, launchPos, pos,
                    ColorUtil.vivid(preset.color1, 0.42));
            ROCKETS.add(rocket);
            spawnMuzzleFlash(launchPos);
            if (sound && !restoring) {
                playLaunch(client, launchPos);
            }
            PENDING.add(new Pending(age + TRAIL_TICKS, preset, pos, shot.scale, yaw, shot.text,
                    frames, shot.lifeScale(), fx, sound, seed));
        } else {
            if (hosted) FireworkPhysicsEngine.seed(seed);
            FireworkPhysicsEngine.spawnShell(preset, pos, shot.scale, yaw, shot.text,
                    frames, shot.lifeScale(), fx, sound, client);
            if (sound && !restoring) {
                playBlast(client, pos, shot.scale, preset.family);
            }
        }
    }

    private static void spawnMuzzleFlash(double[] pos) {
        for (int i = 0; i < 6; i++) {
            double ox = (RANDOM.nextDouble() - 0.5) * 0.45;
            double oy = RANDOM.nextDouble() * 0.65;
            double oz = (RANDOM.nextDouble() - 0.5) * 0.45;
            Runner.spawnBallisticDust(
                    pos[0] + ox, pos[1] + oy, pos[2] + oz,
                    1.0f, 0.90f, 0.60f, 1.0f,
                    ox * 0.12, 0.26 + RANDOM.nextDouble() * 0.14, oz * 0.12,
                    8, 1.5f, 0.55f,
                    0.88f, 0.016f, 0.0f, 0.0f,
                    0.96f, 0.92f, 0.86f, 0.4f, 0.2f, 0.08f, true);
        }
    }

    /** Exact burst position (without random spread), used for 3D gizmos and previews. */
    public static double[] shotBurstPosition(double[] base, Shot shot) {
        return new double[]{base[0] + shot.offX, base[1] + shot.offY, base[2] + shot.offZ};
    }

    /** Exact launch position (custom if enabled, otherwise ground directly below burst). */
    public static double[] shotLaunchPosition(Minecraft client, double[] base, Shot shot) {
        if (shot.customLaunch) {
            return new double[]{base[0] + shot.launchX, base[1] + shot.launchY, base[2] + shot.launchZ};
        }
        double[] burst = shotBurstPosition(base, shot);
        return new double[]{burst[0], groundBelow(client, burst), burst[2]};
    }

    /** Shot position with its per-shot random spread applied. */
    private static double[] shotPosition(double[] base, Shot shot) {
        double jitterX = shot.spreadX <= 0 ? 0 : (RANDOM.nextDouble() * 2.0 - 1.0) * shot.spreadX;
        double jitterY = shot.spreadY <= 0 ? 0 : (RANDOM.nextDouble() * 2.0 - 1.0) * shot.spreadY;
        double jitterZ = shot.spreadZ <= 0 ? 0 : (RANDOM.nextDouble() * 2.0 - 1.0) * shot.spreadZ;
        return new double[]{base[0] + shot.offX + jitterX, base[1] + shot.offY + jitterY, base[2] + shot.offZ + jitterZ};
    }

    public static double[] resolveOrigin(Minecraft client, Show source) {
        switch (source.originMode) {
            case MANUAL -> {
                return new double[]{source.manualX, source.manualY, source.manualZ};
            }
            case PLAYER -> {
                if (client.player == null) return new double[]{0,80,0};
                Vec3 eye=client.player.getEyePosition();
                double yaw=Math.toRadians(client.player.getYRot());
                return new double[]{eye.x-45*Math.sin(yaw), eye.y+18, eye.z+45*Math.cos(yaw)};
            }
            case CROSSHAIR -> {
                HitResult hit = client.hitResult;
                if (hit != null) {
                    Vec3 location = hit.getLocation();
                    return new double[]{location.x, location.y, location.z};
                }
                return frontOfPlayer(client, 45.0, 18.0);
            }
            case FEET -> {
                if (client.player != null) {
                    return new double[]{client.player.getX(), client.player.getY() + 1.0, client.player.getZ()};
                }
                return new double[]{0, 80, 0};
            }
            default -> {
                return frontOfPlayer(client, 45.0, 18.0);
            }
        }
    }

    /** A point in front of the player's eyes, useful for shows. */
    public static double[] frontOfPlayer(Minecraft client, double distance) {
        return frontOfPlayer(client, distance, 4.0);
    }

    public static double[] frontOfPlayer(Minecraft client, double distance, double lift) {
        if (client.player == null) {
            return new double[]{client.player == null ? 0 : client.player.getX(), 80, 0};
        }
        Vec3 eye = client.player.getEyePosition();
        Vec3 look = client.player.getLookAngle();
        return new double[]{eye.x + look.x * distance, eye.y + look.y * distance + lift, eye.z + look.z * distance};
    }

    public static double yawOf(Minecraft client) {
        return client.player == null ? 0.0 : client.player.getYRot();
    }

    /** Finds the ground under the burst point so the rocket really launches from the surface. */
    public static double groundBelow(Minecraft client, double[] pos) {
        if (client == null || client.level == null) {
            return pos[1] - 25.0;
        }
        long now = System.currentTimeMillis();
        if (client.level != lastGroundLevel || GROUND_CACHE.size() > 256 || now - lastGroundCacheResetMs > 2000L) {
            GROUND_CACHE.clear();
            lastGroundLevel = client.level;
            lastGroundCacheResetMs = now;
        }
        long kx = (long) Math.floor(pos[0] * 2.0);
        long ky = (long) Math.floor(pos[1]);
        long kz = (long) Math.floor(pos[2] * 2.0);
        long key = (kx * 73856093L) ^ (ky * 19349663L) ^ (kz * 83492791L);
        Double cached = GROUND_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        Vec3 from = new Vec3(pos[0], pos[1], pos[2]);
        Vec3 to = from.add(0.0, -80.0, 0.0);
        net.minecraft.world.level.ClipContext context = new net.minecraft.world.level.ClipContext(
                from, to,
                net.minecraft.world.level.ClipContext.Block.OUTLINE,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                client.player);
        net.minecraft.world.phys.BlockHitResult hit = client.level.clip(context);
        double result = (hit != null && hit.getType() == HitResult.Type.BLOCK) ? hit.getLocation().y : pos[1] - 25.0;
        GROUND_CACHE.put(key, result);
        return result;
    }

    private static void playBlast(Minecraft client, double[] pos, double scale, FireworkFamily family) {
        if (client.level == null) {
            return;
        }
        FireworkPhysicsProfile.Behavior beh = FireworkPhysicsProfile.of(family).behavior;
        if (beh == FireworkPhysicsProfile.Behavior.GROUND_JET) {
            client.level.playLocalSound(pos[0], pos[1], pos[2], SoundEvents.FIREWORK_ROCKET_LAUNCH,
                    SoundSource.PLAYERS, 0.85F, 0.85F + RANDOM.nextFloat() * 0.2F, false);
            return;
        }
        float vol = (float) Math.max(0.85, Math.min(2.2, 1.15 + scale * 0.22));
        client.level.playLocalSound(pos[0], pos[1], pos[2], SoundEvents.FIREWORK_ROCKET_LARGE_BLAST,
                SoundSource.PLAYERS, vol, 0.78F + RANDOM.nextFloat() * 0.16F, false);
        client.level.playLocalSound(pos[0], pos[1], pos[2], SoundEvents.FIREWORK_ROCKET_BLAST,
                SoundSource.PLAYERS, vol * 0.75F, 1.05F + RANDOM.nextFloat() * 0.18F, false);
    }

    private static void playLaunch(Minecraft client, double[] pos) {
        if (client.level == null) {
            return;
        }
        client.level.playLocalSound(pos[0], pos[1], pos[2], SoundEvents.FIREWORK_ROCKET_LAUNCH,
                SoundSource.PLAYERS, 0.75F, 0.95F + RANDOM.nextFloat() * 0.2F, false);
    }

    private record Pending(int due, FireworkPreset preset, double[] origin, double scale, double yaw,
            String text, List<ColorFrame> colorFrames, double lifeScale, EffectParams effects, boolean sound, long seed) {
    }

    private static final class Rocket {
        final int start;
        final int end;
        final double[] from;
        final double[] to;
        final int color;
        final Particle[] lead;
        double[] last;

        Rocket(int start, int end, double[] from, double[] to, int color) {
            this.start = start;
            this.end = end;
            this.from = from;
            this.to = to;
            this.color = color;
            this.last = from;
            // Newly queued embers are visible one particle tick later. Keep the leading
            // segment alive and interpolate its two ends in lockstep with the bright tip.
            double[] first = GizmoMath.evalParabola(from, to, 1 - Math.pow(1 - 1.0 / (end - start), 1.85));
            double step = Math.hypot(first[1] - from[1], Math.hypot(first[0] - from[0], first[2] - from[2]));
            boolean optA = FireworkPhysicsEngine.OPT_V5_A;
            double leadSpacing = optA ? 0.19 : 0.11;
            int maxLead = optA ? 48 : 96;
            float trailLeadSize = optA ? 1.54f : 1.45f;
            lead = new Particle[1 + Math.min(maxLead, (int) Math.ceil(step / leadSpacing))];
            for (int i = 0; i < lead.length; i++) {
                lead[i] = Runner.spawnPersistentHead(from[0], from[1], from[2],
                        1f, 0.96f, 0.82f, 1f, i == 0 ? 2.25f : trailLeadSize, end - start + 4);
            }
        }

        void advance(double[] base, double dx, double dy, double dz) {
            for (int i = 0; i < lead.length; i++) {
                Particle particle = lead[i];
                if (particle == null || !particle.isAlive()) continue;
                double f = i == 0 ? 1 : 1 - i / (double) (lead.length - 1);
                ((FireworkParticleAccess) particle).particlepanel$updateHeadPos(
                        base[0] + dx * f, base[1] + dy * f, base[2] + dz * f);
                if (i == 0 && age >= end - 4) {
                    ((FireworkQuadAccess) particle).particlepanel$setVisuals(
                            ((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f,
                            (color & 255) / 255f, 1f, 2.5f);
                }
            }
        }

        void remove() {
            for (Particle particle : lead) {
                if (particle != null) particle.remove();
            }
        }
    }
}
