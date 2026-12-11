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

    private static Show show;
    private static double[] origin;
    private static int age;
    private static boolean playing;
    private static boolean stashed;
    private static boolean[] fired;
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
        show = copy;
        origin = forcedOrigin != null ? forcedOrigin.clone() : resolveOrigin(client, copy);
        age = 0;
        playing = true;
        fired = new boolean[copy.shots.size()];
        PENDING.clear();
        ROCKETS.clear();
        stashed = false;
    }

    public static void stop() {
        playing = false;
        PENDING.clear();
        ROCKETS.clear();
    }

    public static boolean isPlaying() {
        return playing;
    }

    public static int age() {
        return age;
    }

    public static int duration() {
        return show == null ? 0 : show.durationTicks();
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
        Scene scene = preset.buildScene(shot.scale, yawOf(client), shot.text,
                shot.colorFrames.isEmpty() ? null : shot.colorFrames, shot.lifeScale(), shot.effects);
        boolean ok = Runner.spawnSceneAt(scene, pos, client);
        if (ok && shot.sound) {
            playBlast(client, pos);
        }
        return ok;
    }

    public static void tick(Minecraft client) {
        if (!playing) {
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
                double t0 = Math.max(0.0, (age - 1 - rocket.start) / (double) dur);
                double t1 = Math.max(0.0, (age - rocket.start) / (double) dur);
                for (int sub = 1; sub <= 5; sub++) {
                    double t = t0 + (t1 - t0) * sub / 5.0;
                    double eased = t * t * t;
                    double[] p = GizmoMath.evalParabola(rocket.from, rocket.to, eased);
                    Runner.spawnTrailPuff(client, p[0], p[1], p[2], sub == 5);
                    if (sub == 5 && age >= rocket.end - 2) {
                        Runner.spawnTrailHead(client, p[0], p[1], p[2], rocket.color);
                    }
                }
            }
            if (age > rocket.end) {
                rockets.remove();
            }
        }
        for (Iterator<Pending> iterator = PENDING.iterator(); iterator.hasNext(); ) {
            Pending pending = iterator.next();
            if (age >= pending.due) {
                Runner.spawnSceneAt(pending.scene, pending.origin, client);
                if (pending.sound) {
                    playBlast(client, pending.origin);
                }
                iterator.remove();
            }
        }
        for (int i = 0; i < show.shots.size(); i++) {
            Shot shot = show.shots.get(i);
            if (!shot.enabled || (fired != null && fired[i])) {
                continue;
            }
            if (shot.time <= age) {
                fire(client, shot);
                if (fired != null) {
                    fired[i] = true;
                }
            }
        }
        age++;
        int duration = show.durationTicks();
        if (!show.loop && !stashed && age > duration + 1) {
            stashed = true;
            ShowStore.stash(show);
        }
        if (age > duration) {
            if (show.loop) {
                age = 0;
                fired = new boolean[show.shots.size()];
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
        double[] pos = shotPosition(origin, shot);
        double yaw = yawOf(client);
        Scene scene = preset.buildScene(shot.scale, yaw, shot.text,
                shot.colorFrames.isEmpty() ? null : shot.colorFrames, shot.lifeScale(), shot.effects);
        boolean launch = shot.launch && show != null && show.launchTrails;
        boolean sound = shot.sound && (show == null || show.sounds);
        if (launch) {
            double[] launchPos = shot.customLaunch
                    ? new double[]{origin[0] + shot.launchX, origin[1] + shot.launchY, origin[2] + shot.launchZ}
                    : new double[]{pos[0], groundBelow(client, pos), pos[2]};
            ROCKETS.add(new Rocket(age, age + TRAIL_TICKS, launchPos, pos,
                    ColorUtil.vivid(preset.color1, 0.3)));
            if (sound) {
                playLaunch(client, launchPos);
            }
            PENDING.add(new Pending(age + TRAIL_TICKS, scene, pos, sound));
        } else {
            Runner.spawnSceneAt(scene, pos, client);
            if (sound) {
                playBlast(client, pos);
            }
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

    private static void playBlast(Minecraft client, double[] pos) {
        if (client.level == null) {
            return;
        }
        client.level.playLocalSound(pos[0], pos[1], pos[2], SoundEvents.FIREWORK_ROCKET_BLAST,
                SoundSource.PLAYERS, 1.1F, 0.9F + RANDOM.nextFloat() * 0.2F, false);
    }

    private static void playLaunch(Minecraft client, double[] pos) {
        if (client.level == null) {
            return;
        }
        client.level.playLocalSound(pos[0], pos[1], pos[2], SoundEvents.FIREWORK_ROCKET_LAUNCH,
                SoundSource.PLAYERS, 0.65F, 1.0F + RANDOM.nextFloat() * 0.2F, false);
    }

    private record Pending(int due, Scene scene, double[] origin, boolean sound) {
    }

    private record Rocket(int start, int end, double[] from, double[] to, int color) {
    }
}
