// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import com.noone.particleex.util.IParticle;
import com.noone.particleex.util.ParticleUtil;
import com.particlepanel.render.ParticleExtractFast;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.DustParticleOptions;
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
    private static final Int2ObjectOpenHashMap<DustParticleOptions> DUST_POOL = new Int2ObjectOpenHashMap<>(256);

    private static final int FIREWORK_DUST_CACHE_SIZE = 2048;
    private static final long[] FIREWORK_DUST_KEYS = new long[FIREWORK_DUST_CACHE_SIZE];
    private static final DustParticleOptions[] FIREWORK_DUST = new DustParticleOptions[FIREWORK_DUST_CACHE_SIZE];

    static DustParticleOptions fireworkDust(int rgb, double size) {
        float scale = (float) Math.max(0.1, size);
        int bits = Float.floatToRawIntBits(scale);
        long key = ((long) (rgb & 0xFFFFFF) << 32) | Integer.toUnsignedLong(bits);
        int hash = (bits ^ Integer.rotateLeft(rgb, 15)) * 0x9E3779B9;
        int slot = (hash ^ (hash >>> 16)) & (FIREWORK_DUST_CACHE_SIZE - 1);
        DustParticleOptions dust = FIREWORK_DUST[slot];
        if (dust == null || FIREWORK_DUST_KEYS[slot] != key) {
            dust = new DustParticleOptions(rgb & 0xFFFFFF, scale);
            FIREWORK_DUST[slot] = dust;
            FIREWORK_DUST_KEYS[slot] = key;
        }
        return dust;
    }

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

    static void freezeFireworks() {
        for (Particle particle:TRACKED) {
            if (particle instanceof FireworkParticleAccess f && (f.particlepanel$isNativeTick() || f.particlepanel$isFullbright()))
                f.particlepanel$freezePosition();
        }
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

    /** Returns a cached quantized {@link DustParticleOptions} to avoid per-spark allocations. */
    private static DustParticleOptions cachedDust(float r, float g, float b, float size) {
        int r5 = Math.max(0, Math.min(31, Math.round(r * 31.0f)));
        int g5 = Math.max(0, Math.min(31, Math.round(g * 31.0f)));
        int b5 = Math.max(0, Math.min(31, Math.round(b * 31.0f)));
        int s5 = Math.max(0, Math.min(31, Math.round((size - 0.3f) * 8.0f)));
        int key = (((r5 << 10) | (g5 << 5) | b5) << 5) | s5;
        DustParticleOptions cached = DUST_POOL.get(key);
        if (cached != null) {
            return cached;
        }
        if (DUST_POOL.size() >= 2048) {
            DUST_POOL.clear();
        }
        int rgb = (Math.round(r5 * (255.0f / 31.0f)) << 16)
                | (Math.round(g5 * (255.0f / 31.0f)) << 8)
                | Math.round(b5 * (255.0f / 31.0f));
        DustParticleOptions opt = new DustParticleOptions(rgb, 0.3f + s5 / 8f);
        DUST_POOL.put(key, opt);
        return opt;
    }

    /** Spawns one tracked particle directly from the firework physics engine (optionally fullbright). */
    static boolean spawnTracked(ParticleOptions options, double x, double y, double z,
            double cx, double cy, double cz, float r, float g, float b, float a,
            double vx, double vy, double vz, int life, SparkMotion.Kind kind, double gravity, boolean fullbright) {
        if (ShowRunner.restoring()) return false;
        if (options == null || TRACKED.size() >= MAX_TRACKED) {
            return false;
        }
        try {
            boolean shaders = fullbright && FireworkShaderState.active();
            boolean starHead = kind == SparkMotion.Kind.HEAD;
            float brightness = 1.0f;
            float opacity = shaders ? (starHead ? 0.96f : 0.86f) : 1.0f;
            Particle particle = ParticleUtil.spawnParticle(
                    options, x, y, z, cx, cy, cz,
                    r * brightness, g * brightness, b * brightness, a * opacity, vx, vy, vz,
                    Math.max(1, life), null, 1.0, null);
            if (particle != null) {
                TRACKED.add(particle);
                if (ParticleExtractFast.ENABLED && kind != null && particle instanceof FireworkParticleAccess access) {
                    access.particlepanel$configureSparkMotion(
                            kind, vx, vy, vz, x - cx, y - cy, z - cz, gravity, a, Math.max(1, life), opacity);
                    access.particlepanel$setFullbright(fullbright);
                } else {
                    if (particle instanceof IParticle ip && kind != null) {
                        ip.setExe(new SparkMotion(kind, vx, vy, vz, gravity, a, life, opacity));
                        ip.setStep(1.0);
                        ip.setCustomMove(true);
                    }
                    if (particle instanceof FireworkParticleAccess access) {
                        access.particlepanel$enableAirCollisionFastPath();
                        access.particlepanel$setFullbright(fullbright);
                    }
                }
                return true;
            }
        } catch (RuntimeException ignored) {
            // Do not abort simulation on transient particle errors.
        }
        return false;
    }

    /**
     * Spawns a zero-codegen ballistic dust particle driven purely by primitive Mixin fields
     * (no ParticleEx runtime compilation, no reflection, and no block voxel collision checks).
     */
    public static boolean spawnBallisticDust(double x, double y, double z,
            float r, float g, float b, float a,
            double vx, double vy, double vz, int life,
            float sizeStart, float sizeEnd,
            float drag, float gravity, float windX, float windZ,
            float rCool, float gCool, float bCool,
            float rFloor, float gFloor, float bFloor,
            boolean fullbright) {
        if (ShowRunner.restoring()) return false;
        if (TRACKED.size() >= MAX_TRACKED) {
            return false;
        }
        try {
            int safeLife = Math.max(1, life);
            Particle particle = ParticleUtil.spawnParticle(
                    cachedDust(r, g, b, sizeStart), x, y, z, x, y, z,
                    r, g, b, a, vx, vy, vz,
                    safeLife, null, 1.0, null);
            if (particle == null) {
                return false;
            }
            TRACKED.add(particle);
            if (particle instanceof FireworkParticleAccess access) {
                access.particlepanel$setFullbright(fullbright);
                access.particlepanel$configureBallisticMotion(drag, gravity, windX, windZ);
            } else if (fullbright) {
                FireworkGlowTracker.markFullbright(particle);
            }
            if (particle instanceof FireworkQuadAccess quad) {
                quad.particlepanel$configureBallisticVisual(
                        rCool, gCool, bCool, rFloor, gFloor, bFloor,
                        a / (float) safeLife, sizeStart, sizeEnd);
            }
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    /** Spawns a zero-codegen ballistic special particle (e.g. {@code FIREWORK}, {@code GLOW}, {@code WHITE_SMOKE}). */
    public static boolean spawnBallisticOption(ParticleOptions options, double x, double y, double z,
            float r, float g, float b, float a,
            double vx, double vy, double vz, int life,
            float drag, float gravity, float windX, float windZ,
            boolean fadeAlpha, boolean fullbright) {
        if (ShowRunner.restoring()) return false;
        if (options == null || TRACKED.size() >= MAX_TRACKED) {
            return false;
        }
        try {
            int safeLife = Math.max(1, life);
            Particle particle = ParticleUtil.spawnParticle(
                    options, x, y, z, x, y, z,
                    r, g, b, a, vx, vy, vz,
                    safeLife, null, 1.0, null);
            if (particle == null) {
                return false;
            }
            TRACKED.add(particle);
            if (particle instanceof FireworkParticleAccess access) {
                access.particlepanel$setFullbright(fullbright);
                access.particlepanel$configureBallisticMotion(drag, gravity, windX, windZ);
            } else if (fullbright) {
                FireworkGlowTracker.markFullbright(particle);
            }
            if (fadeAlpha && particle instanceof FireworkQuadAccess quad) {
                quad.particlepanel$configureBallisticVisual(1.0f, 1.0f, 1.0f, 0.0f, 0.0f, 0.0f, a / (float) safeLife, -1.0f, -1.0f);
            }
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    /** Spawns one persistent fullbright star or rocket head updated in-place each tick without re-spawning. */
    public static Particle spawnPersistentHead(double x, double y, double z,
            float r, float g, float b, float a, float size, int life) {
        if (ShowRunner.restoring()) return null;
        if (TRACKED.size() >= MAX_TRACKED) {
            return null;
        }
        try {
            Particle particle = ParticleUtil.spawnParticle(
                    cachedDust(r, g, b, size), x, y, z, x, y, z,
                    r, g, b, a, 0.0, 0.0, 0.0,
                    Math.max(4, life), null, 1.0, null);
            if (particle == null) {
                return null;
            }
            TRACKED.add(particle);
            if (particle instanceof FireworkParticleAccess access) {
                access.particlepanel$setFullbright(true);
                access.particlepanel$configureHeadMotion();
            } else {
                FireworkGlowTracker.markFullbright(particle);
            }
            if (particle instanceof FireworkQuadAccess quad) {
                quad.particlepanel$setVisuals(r, g, b, a, size);
            }
            return particle;
        } catch (RuntimeException ignored) {
            return null;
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
            FireworkShaderState.refresh();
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
        int n = TRACKED.size();
        if (n == 0) {
            return;
        }
        for (int i = n - 1; i >= 0; i--) {
            Particle particle = TRACKED.get(i);
            boolean alive;
            try {
                alive = particle != null && particle.isAlive();
            } catch (RuntimeException e) {
                alive = false;
            }
            if (!alive) {
                int last = TRACKED.size() - 1;
                if (i != last) {
                    TRACKED.set(i, TRACKED.get(last));
                }
                TRACKED.remove(last);
            }
        }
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
