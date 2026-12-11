// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import com.noone.particleex.util.ParticleUtil;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Spawns and animates particle scenes through AnotherColorBlock's particle utilities.
 *
 * <p>All work happens on the client thread from {@code ClientTickEvents.END_CLIENT_TICK}.</p>
 */
public final class Runner {
    /** Hard safety cap for particles owned by this mod. */
    public static final int MAX_TRACKED = 45000;
    /** Maximum number of particles spawned per layer in a single client tick. */
    private static final int MAX_PER_TICK = 2800;
    /** Global spawn budget per client tick across all layers (keeps frame times sane). */
    private static final int MAX_SPAWN_PER_TICK = 3600;
    /** Maximum number of concurrently running scene instances (loop mode). */
    private static final int MAX_CONCURRENT_RUNS = 3;

    private static final List<Particle> TRACKED = new ArrayList<>();
    private static final List<Run> RUNS = new ArrayList<>();
    private static final Random RANDOM = new Random();

    private static Scene loopScene;
    private static boolean loopEnabled;
    private static int loopCooldown;
    private static int lastSpawnCount;
    private static String lastError;
    private static boolean reportedFailure;
    private static int spawnBudget;

    private Runner() {
    }

    /** Spawns the scene once. */
    public static void spawnOnce(Scene scene, Minecraft client) {
        if (client == null || client.level == null || client.player == null) {
            lastError = "需要先进入世界";
            return;
        }
        if (RUNS.size() >= MAX_CONCURRENT_RUNS) {
            lastError = "同时运行的场景过多";
            return;
        }
        Scene copy = scene.copy();
        copy.clampValues();
        RUNS.add(new Run(copy, origin(client, copy)));
        lastSpawnCount = 0;
    }

    /** Spawns a scene at an explicit origin (used by the fireworks show timeline). */
    public static boolean spawnSceneAt(Scene scene, double[] origin, Minecraft client) {
        if (client == null || client.level == null) {
            lastError = "需要先进入世界";
            return false;
        }
        if (RUNS.size() >= MAX_CONCURRENT_RUNS * 8) {
            lastError = "同时运行的场景过多";
            return false;
        }
        Scene copy = scene.copy();
        copy.clampValues();
        RUNS.add(new Run(copy, new double[]{origin[0], origin[1], origin[2]}));
        return true;
    }

    public static void startLoop(Scene scene) {
        loopEnabled = true;
        loopScene = scene;
        loopCooldown = 0;
    }

    public static void stopLoop() {
        loopEnabled = false;
        loopScene = null;
    }

    public static boolean isLooping() {
        return loopEnabled;
    }

    public static boolean isBusy() {
        return !RUNS.isEmpty();
    }

    public static int trackedCount() {
        return TRACKED.size();
    }

    /** Development helper: the particles currently tracked by this mod. */
    public static List<Particle> devTracked() {
        return TRACKED;
    }

    public static int lastSpawnCount() {
        return lastSpawnCount;
    }

    public static String lastError() {
        return lastError;
    }

    public static void clearError() {
        lastError = null;
    }

    /** Spawns one tracked particle directly from the firework physics engine (optionally fullbright). */
    public static boolean spawnTracked(ParticleOptions options, double x, double y, double z,
            double cx, double cy, double cz, float r, float g, float b, float a,
            double vx, double vy, double vz, int life, String expr, boolean fullbright) {
        if (options == null || TRACKED.size() >= MAX_TRACKED) {
            return false;
        }
        try {
            String safeExpr = expr == null ? "" : expr;
            Particle particle = ParticleUtil.spawnParticle(
                    options, x, y, z, cx, cy, cz,
                    r, g, b, a, vx, vy, vz,
                    Math.max(1, life), safeExpr, 1.0, null);
            if (particle != null) {
                TRACKED.add(particle);
                if (fullbright) {
                    FireworkGlowTracker.markFullbright(particle);
                }
                return true;
            }
        } catch (RuntimeException ignored) {
            // Do not abort simulation on transient particle errors.
        }
        return false;
    }

    /**
     * Spawns one small rocket-trail puff directly, without creating a scene run.
     * Used by ascending shells so launch sparks glow fullbright against night skies.
     */
    public static void spawnTrailPuff(Minecraft client, double x, double y, double z, boolean head) {
        if (client == null || client.level == null) {
            return;
        }
        int budget = MAX_TRACKED - TRACKED.size();
        if (budget <= 0) {
            return;
        }
        int sparks = head ? 4 : 6;
        for (int i = 0; i < sparks && budget > 0; i++) {
            double ox = (RANDOM.nextDouble() - 0.5) * 0.24;
            double oy = (RANDOM.nextDouble() - 0.5) * 0.24;
            double oz = (RANDOM.nextDouble() - 0.5) * 0.24;
            int rgb = i == 0 ? 0xFFF2B8 : 0xFFB038;
            boolean ok = spawnTracked(
                    ParticleCatalog.DUST.create(rgb, head ? 1.15 : 0.85),
                    x + ox, y + oy, z + oz, x, y, z,
                    1.0f, i == 0 ? 0.94f : 0.72f, i == 0 ? 0.72f : 0.24f, 1.0f,
                    (RANDOM.nextDouble() - 0.5) * 0.03, -0.05 - RANDOM.nextDouble() * 0.03, (RANDOM.nextDouble() - 0.5) * 0.03,
                    16,
                    "vx=dx*0.08;vy=-0.045-0.006*t;vz=dz*0.08;cr=max(0.35,cr*0.975);cg=max(0.14,cg*0.930);cb=max(0.04,cb*0.870);alpha=max(0,1-t*0.062)",
                    true);
            if (ok) {
                budget--;
            }
        }
        if (budget > 0 && head) {
            spawnTracked(
                    ParticleCatalog.FIREWORK.create(0xFFE08A, 1.0),
                    x, y, z, x, y, z,
                    1.0f, 0.92f, 0.68f, 1.0f,
                    0.0, -0.04, 0.0, 10, "", true);
            spawnTracked(
                    ParticleCatalog.WHITE_SMOKE.create(0xC2BCB2, 1.0),
                    x, y, z, x, y, z,
                    0.75f, 0.73f, 0.70f, 0.55f,
                    0.0, 0.012, 0.0, 22,
                    "vx=dx*0.02;vy=0.012;vz=dz*0.02;alpha=max(0,0.55*(1-t*0.045))",
                    false);
        }
    }

    /** Bright coloured head spark that links the launch line to the bursting pattern. */
    public static void spawnTrailHead(Minecraft client, double x, double y, double z, int color) {
        if (client == null || client.level == null) {
            return;
        }
        int bright = ColorUtil.vivid(color, 0.42);
        float cr = ((bright >> 16) & 0xFF) / 255f;
        float cg = ((bright >> 8) & 0xFF) / 255f;
        float cb = (bright & 0xFF) / 255f;
        for (int i = 0; i < 4; i++) {
            spawnTracked(
                    ParticleCatalog.DUST.create(bright, 1.9),
                    x, y, z, x, y, z,
                    cr, cg, cb, 1.0f,
                    0.0, 0.04, 0.0, 8,
                    "vx=dx*0.03;vy=0.04;vz=dz*0.03;alpha=max(0,1-t*0.12)",
                    true);
        }
    }

    /** Removes every particle spawned by this mod. */
    public static void clearAll() {
        FireworkPhysicsEngine.clear();
        FireworkGlowTracker.clear();
        for (Particle particle : TRACKED) {
            try {
                particle.remove();
            } catch (RuntimeException ignored) {
                // A particle can already be gone when the level changed.
            }
        }
        TRACKED.clear();
        RUNS.clear();
        stopLoop();
        loopCooldown = 0;
    }

    /** Called every client tick. */
    public static void tick(Minecraft client) {
        if (client == null) {
            return;
        }
        try {
            tickInternal(client);
        } catch (RuntimeException | LinkageError e) {
            // Never let a particle problem crash the game loop; report once and reset.
            if (!reportedFailure) {
                reportedFailure = true;
                lastError = "内部错误: " + e;
                System.err.println("[ParticlePanel] runner failure: " + e);
            }
            RUNS.clear();
        }
    }

    private static void tickInternal(Minecraft client) {
        if (client.level == null) {
            if (!TRACKED.isEmpty() || !RUNS.isEmpty() || loopEnabled) {
                clearAll();
            }
            return;
        }
        purgeDead();
        spawnBudget = MAX_SPAWN_PER_TICK;

        if (loopEnabled && loopScene != null) {
            if (loopCooldown > 0) {
                loopCooldown--;
            }
            if (loopCooldown <= 0 && client.player != null) {
                if (RUNS.size() < MAX_CONCURRENT_RUNS) {
                    Scene copy = loopScene.copy();
                    copy.clampValues();
                    RUNS.add(new Run(copy, origin(client, copy)));
                }
                loopCooldown = Math.max(10, loopScene.loopInterval);
            }
        }

        for (Iterator<Run> iterator = RUNS.iterator(); iterator.hasNext(); ) {
            Run run = iterator.next();
            run.tick(client);
            if (run.done()) {
                iterator.remove();
            }
        }
    }

    private static void purgeDead() {
        if (TRACKED.isEmpty()) {
            return;
        }
        TRACKED.removeIf(particle -> {
            try {
                return !particle.isAlive();
            } catch (RuntimeException e) {
                return true;
            }
        });
    }

    public static double[] resolveOrigin(Minecraft client, Scene scene) {
        return origin(client, scene);
    }

    private static double[] origin(Minecraft client, Scene scene) {
        switch (scene.originMode) {
            case MANUAL:
                return new double[]{scene.manualX, scene.manualY, scene.manualZ};
            case CROSSHAIR: {
                HitResult hit = client.hitResult;
                if (hit != null) {
                    Vec3 location = hit.getLocation();
                    return new double[]{location.x, location.y, location.z};
                }
                if (client.player != null) {
                    Vec3 eye = client.player.getEyePosition();
                    Vec3 look = client.player.getLookAngle();
                    return new double[]{eye.x + look.x * 4.0, eye.y + look.y * 4.0, eye.z + look.z * 4.0};
                }
                return new double[]{0, 64, 0};
            }
            case FEET:
                if (client.player != null) {
                    return new double[]{client.player.getX(), client.player.getY(), client.player.getZ()};
                }
                return new double[]{0, 64, 0};
            case PLAYER:
            default:
                if (client.player != null) {
                    Vec3 eye = client.player.getEyePosition();
                    Vec3 look = client.player.getLookAngle();
                    double distance = 2.6;
                    return new double[]{eye.x + look.x * distance, eye.y + look.y * distance - 0.2, eye.z + look.z * distance};
                }
                return new double[]{0, 64, 0};
        }
    }

    private static final class Run {
        private final Scene scene;
        private final double[] origin;
        private final List<LayerRun> layers = new ArrayList<>();
        private int age;

        private Run(Scene scene, double[] origin) {
            this.scene = scene;
            this.origin = origin;
            for (Layer layer : scene.layers) {
                if (layer.enabled && layer.count > 0) {
                    this.layers.add(new LayerRun(layer));
                }
            }
        }

        private boolean done() {
            if (this.layers.isEmpty()) {
                return true;
            }
            for (LayerRun layer : this.layers) {
                if (!layer.done) {
                    return false;
                }
            }
            return true;
        }

        private void tick(Minecraft client) {
            this.age++;
            for (LayerRun layerRun : this.layers) {
                layerRun.tick(client, this.origin);
            }
        }
    }

    private static final class LayerRun {
        private final Layer layer;
        private final String expression;
        private List<Seed> seeds;
        private int cursor;
        private int age;
        private boolean done;

        private LayerRun(Layer layer) {
            this.layer = layer;
            this.expression = MotionExpr.build(layer);
        }

        private void tick(Minecraft client, double[] origin) {
            if (this.done) {
                return;
            }
            this.age++;
            if (this.age < this.layer.delay) {
                return;
            }
            if (this.seeds == null) {
                this.seeds = this.layer.customSeeds != null ? this.layer.customSeeds : ShapeGen.generate(this.layer, RANDOM);
            }
            int total = this.seeds.size();
            if (total == 0) {
                this.done = true;
                return;
            }
            int perTick = this.layer.drawTicks > 0 ? Math.max(1, (int) Math.ceil(total / (double) this.layer.drawTicks)) : total;
            perTick = Math.min(perTick, MAX_PER_TICK);
            perTick = Math.min(perTick, spawnBudget);
            if (perTick <= 0) {
                return;
            }
            spawnBudget -= perTick;
            double ox = origin[0] + this.layer.offX;
            double oy = origin[1] + this.layer.offY;
            double oz = origin[2] + this.layer.offZ;
            int budgetLeft = MAX_TRACKED - TRACKED.size();
            int toSpawn = Math.min(perTick, total - this.cursor);
            if (budgetLeft <= 0) {
                this.done = true;
                lastError = "粒子数量已达安全上限 " + MAX_TRACKED;
                return;
            }
            toSpawn = Math.min(toSpawn, budgetLeft);
            for (int i = 0; i < toSpawn; i++) {
                Seed seed = this.seeds.get(this.cursor++);
                int rgb = ((int) (Math.max(0f, Math.min(1f, seed.r())) * 255) << 16)
                        | ((int) (Math.max(0f, Math.min(1f, seed.g())) * 255) << 8)
                        | (int) (Math.max(0f, Math.min(1f, seed.b())) * 255);
                ParticleOptions seedOptions = this.layer.particle().create(rgb, this.layer.size);
                try {
                    Particle particle = ParticleUtil.spawnParticle(
                            seedOptions,
                            ox + seed.x(), oy + seed.y(), oz + seed.z(),
                            ox, oy, oz,
                            seed.r(), seed.g(), seed.b(), seed.a(),
                            0.0, 0.0, 0.0,
                            this.layer.life,
                            this.expression,
                            1.0,
                            null);
                    if (particle != null) {
                        TRACKED.add(particle);
                        lastSpawnCount++;
                    }
                } catch (RuntimeException e) {
                    lastError = "生成失败: " + e.getMessage();
                    this.done = true;
                    return;
                }
            }
            if (this.cursor >= total) {
                this.done = true;
            }
        }
    }
}
