// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.dev;

import com.particlepanel.ParticlePanelClient;
import com.particlepanel.panel.FireworkFamily;
import com.particlepanel.panel.FireworkQuality;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import com.particlepanel.panel.FireworkPreset;
import com.particlepanel.panel.FireworkRegistry;
import com.particlepanel.panel.Layer;
import com.particlepanel.panel.OriginMode;
import com.particlepanel.panel.PresetKind;
import com.particlepanel.panel.Runner;
import com.particlepanel.panel.Scene;
import com.particlepanel.panel.Seed;
import com.particlepanel.panel.Shot;
import com.particlepanel.panel.Show;
import com.particlepanel.panel.ShowRunner;
import com.particlepanel.panel.ShowStore;
import com.particlepanel.ui.FireworkScreen;
import com.particlepanel.ui.PanelScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.Vec3;

/**
 * Development-only self test, activated with {@code -Dparticlepanel.autotest=gui|fx|both}.
 * It opens the panel, drives a series of UI actions, spawns preset combinations and saves
 * screenshots so the build can be verified without manual interaction.
 * Completely inert unless the system property is set.
 */
public final class DevAutoTest {
    private static final String MODE = System.getProperty("particlepanel.autotest");
    public static final boolean STRESS_EDITOR = "stresseditor".equals(MODE);
    private static int phase;
    private static int ticks;
    private static int step;
    private static boolean done;
    private static boolean validated;
    private static boolean devSetup;
    private static int tourIndex;
    private static int tourTicks;
    private static int tourPhase;

    private static final String[] FW_TOUR = {
            "peony_red", "chrysanthemum_gold", "willow_gold", "palm_gold", "crown_silver",
            "ring_blue", "double_ring_red_blue", "saturn_gold", "heart_red", "star5_gold",
            "star6_cyan", "snowflake_white", "smiley_gold", "butterfly_cyan_pink", "galaxy_purple_cyan",
            "spiral_blue", "comet_blue_white", "fountain_gold", "volcano_orange", "triple_burst_red_gold",
            "ball_in_ball_red_gold", "jellyfish_purple_cyan", "waterfall_blue_white", "peacock_cyan",
            "meteor_gold_purple", "rocket_white", "crackle_gold", "strobe_white", "color_change_red_gold",
            "nebula_purple_cyan", "bees_gold", "dandelion_white", "fan_red_gold", "pinwheel_red",
            "wave_cyan", "tornado_silver", "lotus_pink", "rose_red", "cube_cyan", "x_cross_red",
            "text_love", "text_year", "text_hello", "text_custom"
    };

    private DevAutoTest() {
    }

    public static void tick(Minecraft client) {
        if (done && Boolean.getBoolean("particlepanel.autoclose")) client.stop();
        if (MODE == null || done || client.player == null || client.level == null) {
            return;
        }
        ticks++;
        if (!devSetup && client.getSingleplayerServer() != null && client.player != null) {
            devSetup = true;
            client.options.pauseOnLostFocus = false;
            client.options.hideGui = true;
            com.particlepanel.ui.TutorialState.markSeen();
            com.particlepanel.ui.TutorialState.markGuideSeen();
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var source = server.createCommandSourceStack();
                var commands = server.getCommands();
                commands.performPrefixedCommand(source, "gamemode spectator @a");
                commands.performPrefixedCommand(source, (MODE.startsWith("perf") || (MODE.equals("stress") || STRESS_EDITOR)) ? "tp @a 64 110 24 0 -28" : "tp @a ~ ~12 ~ 0 -28");
                commands.performPrefixedCommand(source, "difficulty peaceful");
                commands.performPrefixedCommand(source, STRESS_EDITOR && Boolean.getBoolean("particlepanel.stressNight")
                        ? "time set midnight" : "time set noon");
                commands.performPrefixedCommand(source, "weather clear");
                commands.performPrefixedCommand(source, "gamerule doMobSpawning false");
                log("setup commands sent");
            });
        }
        if (!validated && ticks == 5) {
            validated = true;
            validate();
        }
        if (MODE.equals("stress") || STRESS_EDITOR) {
            stressTest(client);
            return;
        }
        if (MODE.startsWith("perf")) {
            performanceTest(client);
            return;
        }
        if (MODE.startsWith("presets")) {
            presetTour(client);
            return;
        }
        if (MODE.equals("cmd")) {
            commandTest(client);
            return;
        }
        if (MODE.equals("fwui")) {
            fireworkUiTest(client);
            return;
        }
        if (MODE.equals("fwtour")) {
            fireworkTour(client);
            return;
        }
        if (MODE.equals("fwshow")) {
            fireworkShowTest(client);
            return;
        }
        if (MODE.equals("fwphys")) {
            fireworkPhysicsTest(client);
            return;
        }
        if (MODE.equals("fwcmdtest")) {
            particleCommandTest(client);
            return;
        }
        if (MODE.equals("fwexport")) {
            fireworkExportTest(client);
            return;
        }
        if (MODE.equals("tutorial")) {
            tutorialTest(client);
            return;
        }
        if (MODE.equals("fwnew")) {
            newFamilyTour(client);
            return;
        }
        if (MODE.equals("wheeltest")) {
            wheelTest(client);
            return;
        }
        if (MODE.equals("viewport")) {
            viewportTest(client);
            return;
        }
        switch (phase) {
            case 0 -> {
                if (ticks > 80) {
                    if (!MODE.equals("fx")) {
                        if (client.screen != null) {
                            client.setScreen(null);
                        }
                        ParticlePanelClient.devSimulateKeyPress();
                    }
                    phase = 1;
                    ticks = 0;
                }
            }
            case 1 -> {
                if (ticks > 25) {
                    shot(client, "ppanel_gui.png");
                    log("summary " + summary(client));
                    phase = 2;
                    ticks = 0;
                    step = 0;
                }
            }
            case 2 -> {
                // Drive the UI one action per tick.
                PanelScreen screen = screen(client);
                if (screen == null) {
                    phase = 3;
                    ticks = 0;
                    return;
                }
                if (ticks < 3) {
                    return;
                }
                ticks = 0;
                boolean ok = switch (step) {
                    case 0 -> screen.devClick("preset:1");
                    case 1 -> screen.devClick("preset:13");
                    case 2 -> screen.devClick("f:SCALE:1");
                    case 3 -> screen.devClick("f:SCALE:1");
                    case 4 -> screen.devClick("motion:next");
                    case 5 -> screen.devClick("col:1");
                    case 6 -> screen.devClick("layer:sel:0");
                    case 7 -> screen.devClick("act:save");
                    case 8 -> screen.devClick("act:load");
                    case 9 -> screen.devClick("dlg:close");
                    case 10 -> {
                        screen.devScrollParam(80);
                        yield true;
                    }
                    case 11 -> screen.devClick("act:spawn");
                    default -> false;
                };
                log("step " + step + " -> " + ok + " | " + summary(client));
                step++;
                if (step > 11) {
                    phase = 8;
                    ticks = 0;
                }
            }
            case 8 -> {
                PanelScreen screen = screen(client);
                if (screen != null) {
                    boolean started = screen.devClick("act:loop");
                    log("loop start clicked=" + started + " looping=" + Runner.isLooping());
                }
                phase = 9;
                ticks = 0;
            }
            case 9 -> {
                if (ticks > 60) {
                    log("loop tracked=" + Runner.trackedCount());
                    PanelScreen screen = screen(client);
                    if (screen != null) {
                        screen.devClick("act:stop");
                        log("loop stopped, looping=" + Runner.isLooping());
                        log("typed scale: " + screen.devTypeKeys("SCALE", "1.75"));
                    }
                    shot(client, "ppanel_gui2.png");
                    phase = 10;
                    ticks = 0;
                }
            }
            case 10 -> {
                if (ticks > 10) {
                    PanelScreen screen = screen(client);
                    if (screen != null) {
                        screen.devClick("act:clear");
                        log("cleared, tracked=" + Runner.trackedCount());
                    }
                    phase = 5;
                    ticks = 0;
                }
            }
            case 5 -> {
                if (ticks > 5) {
                    PanelScreen screen = screen(client);
                    if (screen != null) {
                        screen.devClick("act:close");
                    }
                    if (!MODE.equals("gui")) {
                        client.setScreen(null);
                        spawnShowcase(client);
                    }
                    phase = 6;
                    ticks = 0;
                }
            }
            case 6 -> {
                if (ticks > 45) {
                    shot(client, "ppanel_fx.png");
                    phase = 7;
                    ticks = 0;
                }
            }
            case 7 -> {
                if (ticks > 30) {
                    log("finished, tracked=" + Runner.trackedCount());
                    done = true;
                }
            }
            default -> {
            }
        }
    }

    // Identical sampling points across builds. Minecraft reports FPS over the last second.
    private static long burstStart;
    private static int peakTracked;

    private static void performanceTest(Minecraft client) {
        if (ticks == 60) client.setScreen(new PanelScreen());
        if (ticks == 160) client.setScreen(new FireworkScreen());
        if (ticks == 260) {
            if (!MODE.equals("perfeditor")) client.setScreen(null);
            Vec3 pos;
            if (MODE.equals("perfeditor")) {
                var camera = client.gameRenderer.getMainCamera();
                pos = camera.position().add(Vec3.directionFromRotation(camera.xRot(), camera.yRot()).scale(50));
            } else {
                pos = client.player.getEyePosition().add(client.player.getLookAngle().scale(50));
            }
            Show show = new Show();
            show.sounds = false;
            for (int i = 0; i < 3; i++) {
                Shot shell = new Shot("peony_red", i * 6);
                shell.offX = (i - 1) * 10;
                shell.customLaunch = true;
                shell.launchX = shell.offX;
                shell.launchY = -40;
                show.shots.add(shell);
            }
            ShowRunner.playAt(show, client, new double[]{pos.x, pos.y, pos.z});
        }
        if (ticks == 130 || ticks == 230 || ticks == 276 || ticks == 315) {
            shot(client, "perf_" + ticks + ".png");
        }
        if (ticks == 285) burstStart = System.nanoTime();
        if (ticks >= 285) peakTracked = Math.max(peakTracked, Runner.trackedCount());
        if (ticks >= 90 && ticks % 20 == 10) {
            log("perf tick=" + ticks + " fps=" + client.getFps() + " tracked=" + Runner.trackedCount());
        }
        if (ticks == 365) {
            log("perf 80 ticks ms=" + (System.nanoTime() - burstStart) / 1_000_000 + " peak=" + peakTracked);
            if (MODE.equals("perfeditor")) client.setScreen(null);
            done = true;
        }
    }

    private static final long[] STRESS_FRAMES = new long[16384];
    private static final String STRESS_SHOT_NAME = System.getProperty("particlepanel.stressShotName", "stress_45.png");
    private static int stressFrameCount;
    private static long lastStressFrame;
    private static boolean wasDense;
    private static long stressBatchStart;
    private static long windowTrackedSum;
    private static int windowTrackedSamples;
    private static int dense44kFrames;

    /** Samples complete frame intervals across the fixed peak burst plateau (ticks 130..250). */
    public static void sampleStressFrame() {
        if ((!STRESS_EDITOR && !"stress".equals(MODE)) || done || ticks < 60) return;
        int trackedNow = Runner.trackedCount();
        boolean inWindow = ticks >= 130 && ticks <= 250;
        boolean dense44k = trackedNow >= 44000;
        long now = System.nanoTime();
        if (STRESS_EDITOR) DenseFrameProfiler.nextFrame(inWindow);
        if (inWindow && wasDense && stressFrameCount < STRESS_FRAMES.length) {
            STRESS_FRAMES[stressFrameCount++] = now - lastStressFrame;
        }
        if (inWindow) {
            windowTrackedSum += trackedNow;
            windowTrackedSamples++;
            if (dense44k) dense44kFrames++;
        }
        lastStressFrame = now;
        wasDense = inWindow;
    }

    private static void seedStressSimulation() {
        long seed = 734993L;
        for (Class<?> owner : new Class<?>[]{ShowRunner.class, Runner.class,
                com.particlepanel.panel.FireworkPhysicsEngine.class}) {
            try {
                var field = owner.getDeclaredField("RANDOM");
                field.setAccessible(true);
                ((java.util.Random) field.get(null)).setSeed(seed++);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot seed the stress replay", e);
            }
        }
    }

    private static void logDenseFrameTimes() {
        if (stressFrameCount == 0) {
            log("stress FAIL: no dense frame samples");
            return;
        }
        java.util.Arrays.sort(STRESS_FRAMES, 0, stressFrameCount);
        long total = 0;
        for (int i = 0; i < stressFrameCount; i++) total += STRESS_FRAMES[i];
        double fps = 1_000_000_000.0 * stressFrameCount / total;
        double medianMs = STRESS_FRAMES[(stressFrameCount - 1) / 2] / 1_000_000.0;
        double p95Ms = STRESS_FRAMES[(int) Math.ceil(stressFrameCount * 0.95) - 1] / 1_000_000.0;
        long avgTracked = windowTrackedSamples > 0 ? windowTrackedSum / windowTrackedSamples : 0;
        log(String.format(java.util.Locale.ROOT,
                "stress window(130..250) frames=%d dense44k=%d avgTracked=%d peakTracked=%d avgFps=%.1f medianMs=%.2f p95Ms=%.2f batchesQuads=%d",
                stressFrameCount, dense44kFrames, avgTracked, peakTracked, fps, medianMs, p95Ms,
                com.particlepanel.render.ParticleVertexBatch.submitted() - stressBatchStart));
    }

    private static Show stressShow;

    private static void stressTest(Minecraft client) {
        if (ticks == 40 && STRESS_EDITOR) {
            FireworkScreen editor = new FireworkScreen();
            stressShow = editor.devShow();
            populateStressShow(stressShow, client.player.getEyePosition().add(client.player.getLookAngle().scale(60)));
            client.setScreen(editor);
        }
        if (ticks == 60) {
            seedStressSimulation();
            stressBatchStart = com.particlepanel.render.ParticleVertexBatch.submitted();
            log("stress seed=734993 quality=" + FireworkQuality.current() + " mode=" + com.particlepanel.render.ParticleVertexBatch.ENABLED
                    + " optV5A=" + com.particlepanel.panel.FireworkPhysicsEngine.OPT_V5_A
                    + " optV5B=" + com.particlepanel.render.ParticleExtractFast.ENABLED
                    + " vsync=" + client.options.enableVsync().get()
                    + " editor=" + (client.screen instanceof FireworkScreen)
                    + " framebuffer=" + client.getWindow().getWidth() + "x" + client.getWindow().getHeight());
            Vec3 pos = client.player.getEyePosition().add(client.player.getLookAngle().scale(60));
            if (stressShow == null) {
                stressShow = new Show();
                populateStressShow(stressShow, pos);
            }
            ShowRunner.playAt(stressShow, client, new double[]{pos.x, pos.y, pos.z});
        }
        if (ticks < 60) return;
        peakTracked = Math.max(peakTracked, Runner.trackedCount());
        if (ticks % 20 == 0) {
            log("stress tick=" + ticks + " fps=" + client.getFps() + " tracked=" + Runner.trackedCount());
        }
        if (ticks == 165 && (!STRESS_EDITOR || Boolean.getBoolean("particlepanel.stressCapture"))) {
            shot(client, STRESS_SHOT_NAME);
        }
        if (ticks == 300) {
            logDenseFrameTimes();
            if (STRESS_EDITOR) log(DenseFrameProfiler.finish());
            ShowRunner.stop();
            Runner.clearAll();
            boolean ok = peakTracked > 0 && peakTracked <= Runner.MAX_TRACKED
                    && Runner.trackedCount() == 0 && com.particlepanel.panel.FireworkGlowTracker.trackedCount() == 0
                    && com.particlepanel.panel.FireworkPhysicsEngine.activeStarCount() == 0;
            log("stress " + (ok ? "PASSED" : "FAIL") + " peak=" + peakTracked);
            done = true;
        }
    }

    private static void populateStressShow(Show show, Vec3 pos) {
        show.shots.clear();
        show.name = "45 发固定压测";
        show.originMode = OriginMode.MANUAL;
        show.manualX = pos.x;
        show.manualY = pos.y;
        show.manualZ = pos.z;
        show.loop = false;
        show.launchTrails = true;
        show.sounds = false;
        String[] presets = {"peony_red", "willow_gold", "crackle_gold", "strobe_white", "triple_burst_red_gold"};
        for (int i = 0; i < 45; i++) {
            Shot shell = new Shot(presets[i % presets.length], (i / 5) * 12);
            shell.offX = (i % 5 - 2) * 14;
            shell.offY = (i / 5 % 3) * 6;
            shell.customLaunch = true;
            shell.launchX = shell.offX;
            shell.launchY = -40;
            show.shots.add(shell);
        }
    }

    /** Simulates a chat-command open: a ChatScreen is still open when the command requests the panel. */
    private static void commandTest(Minecraft client) {
        tourTicks++;
        switch (tourPhase) {
            case 0 -> {
                if (tourTicks > 80) {
                    client.setScreen(new net.minecraft.client.gui.screens.ChatScreen("", false));
                    ParticlePanelClient.openPanel();
                    log("cmd test: requested panel while ChatScreen is open");
                    tourPhase = 1;
                    tourTicks = 0;
                }
            }
            case 1 -> {
                if (tourTicks > 1) {
                    client.setScreen(null);
                    tourPhase = 2;
                    tourTicks = 0;
                }
            }
            case 2 -> {
                if (tourTicks > 3) {
                    log("cmd test: panel opened after chat closed = " + (client.screen instanceof PanelScreen));
                    shot(client, "ppanel_cmd.png");
                    done = true;
                }
            }
            default -> {
            }
        }
    }

    private static PanelScreen screen(Minecraft client) {
        return client.screen instanceof PanelScreen panel ? panel : null;
    }

    /** Spawns every preset one by one and saves a screenshot for each of them. */
    private static void presetTour(Minecraft client) {
        if (tourPhase == 0) {
            if (tourTicks > 60) {
                client.setScreen(null);
                tourPhase = 1;
                tourTicks = 0;
            }
            tourTicks++;
            return;
        }
        tourTicks++;
        if (tourPhase == 1) {
            if (tourTicks < 2) {
                return;
            }
            tourTicks = 0;
            if (tourIndex >= PresetKind.values().length) {
                log("preset tour finished");
                done = true;
                return;
            }
            PresetKind kind = PresetKind.values()[tourIndex];
            Vec3 eye = client.player.getEyePosition();
            Vec3 look = client.player.getLookAngle();
            Scene scene = new Scene();
            scene.name = "tour";
            scene.originMode = OriginMode.MANUAL;
            scene.manualX = eye.x + look.x * 8.0;
            scene.manualY = eye.y + look.y * 8.0;
            scene.manualZ = eye.z + look.z * 8.0;
            Layer layer = new Layer(kind);
            layer.scale = 2.0;
            layer.count = 300;
            layer.motion = com.particlepanel.panel.MotionKind.NONE;
            layer.life = 200;
            layer.particleType = com.particlepanel.panel.ParticleCatalog.DUST.ordinal();
            layer.size = 0.6;
            scene.layers.add(layer);
            Runner.clearAll();
            Runner.spawnOnce(scene, client);
            log("tour " + kind + " at " + scene.manualX + " " + scene.manualY + " " + scene.manualZ);
            tourPhase = 2;
        } else if (tourPhase == 2) {
            if (tourTicks > 12) {
                shot(client, "preset_" + PresetKind.values()[tourIndex].id + ".png");
                tourIndex++;
                tourPhase = 1;
                tourTicks = 0;
            }
        }
    }

    /** Validates every expression, shape generator and particle option without rendering them. */
    private static void validate() {
        validateFireworks();
        for (com.particlepanel.panel.MotionKind motion : com.particlepanel.panel.MotionKind.values()) {
            Layer layer = new Layer(PresetKind.SPHERE);
            layer.motion = motion;
            layer.motionAmount = 1.0;
            layer.speed = 1.0;
            String expression = com.particlepanel.panel.MotionExpr.build(layer);
            if (expression == null) {
                log("validate motion " + motion + " -> none");
                continue;
            }
            try {
                com.noone.particleex.util.ExpressionUtil.parse(expression);
                log("validate motion " + motion + " -> ok [" + expression + "]");
            } catch (Throwable t) {
                log("validate motion " + motion + " -> FAIL " + t);
            }
        }
        java.util.Random random = new java.util.Random(1234L);
        for (PresetKind kind : PresetKind.values()) {
            Layer layer = new Layer(kind);
            layer.count = 200;
            try {
                java.util.List<com.particlepanel.panel.Seed> seeds = com.particlepanel.panel.ShapeGen.generate(layer, random);
                boolean bad = false;
                for (com.particlepanel.panel.Seed seed : seeds) {
                    if (!Double.isFinite(seed.x()) || !Double.isFinite(seed.y()) || !Double.isFinite(seed.z())) {
                        bad = true;
                    }
                }
                log("validate shape " + kind + " -> n=" + seeds.size() + (bad ? " NaN!" : " ok"));
            } catch (Throwable t) {
                log("validate shape " + kind + " -> FAIL " + t);
            }
        }
        for (com.particlepanel.panel.ParticleCatalog catalog : com.particlepanel.panel.ParticleCatalog.values()) {
            try {
                catalog.create(0xFFFFFF, 1.0);
            } catch (Throwable t) {
                log("validate particle " + catalog.id + " -> FAIL " + t);
                continue;
            }
            log("validate particle " + catalog.id + " -> ok");
        }
        Scene probe = new Scene();
        probe.name = "__selftest";
        probe.layers.add(new Layer(PresetKind.HEART));
        boolean saved = com.particlepanel.panel.SceneStore.save(probe);
        Scene loaded = com.particlepanel.panel.SceneStore.load("__selftest");
        log("validate store -> saved=" + saved + " loaded=" + (loaded != null && loaded.layers.size() == 1));
        try {
            java.nio.file.Files.deleteIfExists(com.particlepanel.panel.SceneStore.dir().resolve("__selftest.json"));
        } catch (java.io.IOException ignored) {
            // best effort cleanup
        }
        Minecraft client = Minecraft.getInstance();
        try {
            boolean hasKey = java.util.Arrays.stream(client.options.keyMappings)
                    .anyMatch(mapping -> mapping.getName().contains("particlepanel"));
            log("validate keybind -> " + hasKey);
        } catch (Throwable t) {
            log("validate keybind -> FAIL " + t);
        }
        try {
            var dispatcher = net.fabricmc.fabric.api.client.command.v2.ClientCommands.getActiveDispatcher();
            boolean hasCommand = dispatcher != null && dispatcher.getRoot().getChild("ppanel") != null;
            boolean hasFireworks = dispatcher != null && dispatcher.getRoot().getChild("fireworks") != null;
            log("validate command ppanel -> " + hasCommand + ", fireworks -> " + hasFireworks);
        } catch (Throwable t) {
            log("validate command ppanel -> FAIL " + t);
        }
    }

    private static String summary(Minecraft client) {
        PanelScreen screen = screen(client);
        return screen == null ? "no-screen" : screen.devSummary();
    }

    private static void spawnShowcase(Minecraft client) {
        Vec3 eye = client.player.getEyePosition();
        Vec3 look = client.player.getLookAngle();
        Scene scene = new Scene();
        scene.name = "autotest";
        scene.originMode = OriginMode.MANUAL;
        scene.manualX = eye.x + look.x * 7.0;
        scene.manualY = eye.y + look.y * 7.0 + 1.0;
        scene.manualZ = eye.z + look.z * 7.0;
        Layer sphere = new Layer(PresetKind.SPHERE);
        sphere.scale = 2.0;
        sphere.count = 300;
        Layer ring = new Layer(PresetKind.RING);
        ring.scale = 3.0;
        ring.count = 200;
        ring.offY = 0.2;
        Layer star = new Layer(PresetKind.STAR);
        star.scale = 1.6;
        star.count = 160;
        star.offY = 2.6;
        Layer helix = new Layer(PresetKind.HELIX);
        helix.scale = 1.4;
        helix.count = 160;
        helix.offX = 2.4;
        scene.layers.add(sphere);
        scene.layers.add(ring);
        scene.layers.add(star);
        scene.layers.add(helix);
        Runner.spawnOnce(scene, client);
        log("spawned showcase at " + scene.manualX + " " + scene.manualY + " " + scene.manualZ);
    }

    private static void shot(Minecraft client, String name) {
        Screenshot.grab(client.gameDirectory, name, client.getMainRenderTarget(), 1,
                component -> ParticlePanelClient.LOGGER.info("[AUTOTEST] screenshot {}", component.getString()));
    }

    private static void log(String message) {
        ParticlePanelClient.LOGGER.info("[AUTOTEST] {}", message);
    }

    /** Validates every firework preset (scene, seeds, expressions) and the show JSON round trip. */
    private static void validateFireworks() {
        int ok = 0;
        int bad = 0;
        for (FireworkPreset preset : FireworkRegistry.all()) {
            try {
                Scene scene = preset.buildScene(1.0, 0.0);
                if (scene.layers.isEmpty()) {
                    throw new RuntimeException("no layers");
                }
                Scene extended = preset.buildScene(1.25, 35.0, "测试Text",
                        java.util.List.of(new com.particlepanel.panel.ColorFrame(0f, 0xFF3355),
                                new com.particlepanel.panel.ColorFrame(0.6f, 0x33FFCC)), 1.35);
                for (Scene candidate : java.util.List.of(scene, extended)) {
                    for (Layer layer : candidate.layers) {
                        if (layer.customSeeds == null || layer.customSeeds.isEmpty()) {
                            throw new RuntimeException("no seeds");
                        }
                        for (Seed seed : layer.customSeeds) {
                            if (!Double.isFinite(seed.x()) || !Double.isFinite(seed.y()) || !Double.isFinite(seed.z())) {
                                throw new RuntimeException("NaN seed");
                            }
                        }
                        if (layer.customExpr == null || layer.customExpr.isBlank()) {
                            throw new RuntimeException("no expression");
                        }
                        com.noone.particleex.util.ExpressionUtil.parse(layer.customExpr);
                    }
                }
                ok++;
            } catch (Throwable t) {
                bad++;
                log("fw validate FAIL " + preset.id + " : " + t);
            }
        }
        log("fw validate -> ok=" + ok + " bad=" + bad + " total=" + FireworkRegistry.count());
        Show probe = Show.sample();
        probe.name = "__fwtest";
        if (!probe.shots.isEmpty()) {
            Shot probeShot = probe.shots.get(0);
            probeShot.duration = 160;
            probeShot.spreadX = 3;
            probeShot.spreadY = 2;
            probeShot.text = "HELLO";
            probeShot.colorFrames.add(new com.particlepanel.panel.ColorFrame(0f, 0xFF3355));
            probeShot.colorFrames.add(new com.particlepanel.panel.ColorFrame(0.8f, 0xFFD700));
        }
        boolean saved = ShowStore.save(probe);
        Show loaded = ShowStore.load("__fwtest");
        log("fw show store -> saved=" + saved + " loaded=" + (loaded != null && loaded.shots.size() == probe.shots.size()));
        try {
            java.nio.file.Files.deleteIfExists(ShowStore.dir().resolve("__fwtest.json"));
        } catch (java.io.IOException ignored) {
            // best effort
        }
    }

    private static int fwStep;

    private static void fireworkUiTest(Minecraft client) {
        switch (phase) {
            case 0 -> {
                if (ticks > 60) {
                    client.setScreen(new PanelScreen());
                    phase = 6;
                    ticks = 0;
                }
            }
            case 6 -> {
                if (ticks > 5) {
                    PanelScreen panel = client.screen instanceof PanelScreen p ? p : null;
                    boolean clicked = panel != null && panel.devClick("act:fireworks");
                    log("fw open from panel -> clicked=" + clicked + " screen=" + client.screen.getClass().getSimpleName());
                    phase = 1;
                    ticks = 0;
                }
            }
            case 1 -> {
                if (ticks > 25) {
                    shot(client, "fw_gui.png");
                    FireworkScreen screen = fireworkScreen(client);
                    log("fw ui summary " + (screen == null ? "no-screen" : screen.devSummary()));
                    if (screen != null) {
                        screen.devAddPreset("peony_red");
                        screen.devAddPreset("heart_red");
                    }
                    phase = 2;
                    ticks = 0;
                    fwStep = 0;
                }
            }
            case 2 -> {
                if (ticks < 3) {
                    return;
                }
                ticks = 0;
                FireworkScreen screen = fireworkScreen(client);
                if (screen == null) {
                    phase = 3;
                    return;
                }
                boolean ok = switch (fwStep) {
                    case 0 -> screen.devClick("shot:dup");
                    case 1 -> screen.devClick("shot:del");
                    case 2 -> {
                        int before = screen.devEditorScroll();
                        screen.mouseScrolled(300, 150, 0, -3);
                        log("fw wheel editor " + before + " -> " + screen.devEditorScroll());
                        screen.devScrollEditor(200);
                        yield true;
                    }
                    case 3 -> screen.devClick("tgl:color");
                    case 4 -> screen.devClick("cp:open:0");
                    case 5 -> {
                        shot(client, "fw_picker.png");
                        yield true;
                    }
                    case 6 -> screen.devClick("cp:pal:4");
                    case 7 -> screen.devClick("cp:pal:8");
                    case 8 -> {
                        boolean ok2 = screen.devClick("cp:ok");
                        shot(client, "fw_gui2.png");
                        yield ok2;
                    }
                    case 9 -> {
                        screen.devDragClip(0, 200);
                        yield true;
                    }
                    case 10 -> screen.devClick("f:DURATION:1");
                    case 11 -> screen.devAddPreset("text_love");
                    case 12 -> {
                        log("fw text type -> " + screen.devTypeKeys("TEXT", "你好"));
                        yield true;
                    }
                    case 13 -> {
                        screen.devScrollEditor(-400);
                        yield true;
                    }
                    case 14 -> {
                        boolean cycled = screen.devClick("act:textcycle");
                        log("fw text cycle -> " + cycled);
                        yield cycled;
                    }
                    case 15 -> {
                        screen.devScrollEditor(400);
                        yield true;
                    }
                    case 16 -> screen.devClick("f:GRAV:1");
                    case 17 -> screen.devClick("f:DEBRIS:1");
                    case 18 -> screen.devClick("act:stash");
                    case 19 -> screen.devClick("act:stashload");
                    case 20 -> screen.devClick("act:export");
                    case 21 -> {
                        shot(client, "fw_export_choice.png");
                        yield true;
                    }
                    case 22 -> screen.devClick("exp:fmt:vanilla");
                    case 23 -> {
                        shot(client, "fw_export_dialog.png");
                        yield true;
                    }
                    case 24 -> screen.devClick("exp:close");
                    case 25 -> screen.devClick("act:ai");
                    case 26 -> {
                        shot(client, "fw_ai_dialog.png");
                        yield true;
                    }
                    case 27 -> screen.devClick("ai:generate");
                    case 28 -> {
                        shot(client, "fw_ai_result.png");
                        log("fw ai -> " + screen.devSummary());
                        yield true;
                    }
                    case 29 -> screen.devOpenFestival();
                    case 30 -> {
                        shot(client, "fw_festival.png");
                        yield true;
                    }
                    case 31 -> screen.devClick("fest:next");
                    case 32 -> {
                        shot(client, "fw_festival2.png");
                        yield true;
                    }
                    case 33 -> screen.devClick("act:tutorial");
                    case 34 -> {
                        shot(client, "fw_guide.png");
                        yield true;
                    }
                    case 35 -> screen.devClick("guide:next");
                    case 36 -> screen.devClick("guide:next");
                    case 37 -> screen.devClick("guide:next");
                    case 38 -> screen.devClick("guide:next");
                    case 39 -> {
                        shot(client, "fw_guide2.png");
                        yield true;
                    }
                    case 40 -> screen.devClick("guide:exit");
                    default -> false;
                };
                log("fw step " + fwStep + " -> " + ok + " | " + screen.devSummary());
                fwStep++;
                if (fwStep > 41) {
                    phase = 3;
                }
            }

            case 3 -> {
                if (ticks > 10) {
                    FireworkScreen screen = fireworkScreen(client);
                    if (screen != null) {
                        log("fw save -> " + screen.devClick("act:save"));
                        log("fw play -> " + screen.devClick("act:play"));
                    }
                    phase = 4;
                    ticks = 0;
                }
            }
            case 4 -> {
                if (ticks > 20) {
                    log("fw playing=" + ShowRunner.isPlaying() + " age=" + ShowRunner.age());
                    client.setScreen(null);
                    phase = 5;
                    ticks = 0;
                }
            }
            case 5 -> {
                if (ticks > 30) {
                    shot(client, "fw_show1.png");
                    phase = 7;
                    ticks = 0;
                }
            }
            case 7 -> {
                if (ticks > 50) {
                    shot(client, "fw_show2.png");
                    log("fw show tracked=" + Runner.trackedCount() + " playing=" + ShowRunner.isPlaying());
                    done = true;
                }
            }
            default -> {
            }
        }
    }

    private static void fireworkShowTest(Minecraft client) {
        switch (phase) {
            case 0 -> {
                if (ticks > 60) {
                    Show show = Show.sample();
                    Vec3 eye = client.player.getEyePosition();
                    Vec3 look = client.player.getLookAngle();
                    show.originMode = OriginMode.MANUAL;
                    show.manualX = eye.x + look.x * 45.0;
                    show.manualY = eye.y + look.y * 45.0 + 18.0;
                    show.manualZ = eye.z + look.z * 45.0;
                    ShowRunner.play(show, client);
                    log("fw show play -> " + show.shots.size() + " shots, duration=" + show.durationTicks());
                    phase = 1;
                    ticks = 0;
                }
            }
            case 1 -> {
                if (ticks > 30) {
                    shot(client, "fw_play1.png");
                    phase = 2;
                    ticks = 0;
                }
            }
            case 2 -> {
                if (ticks > 40) {
                    shot(client, "fw_play2.png");
                    phase = 3;
                    ticks = 0;
                }
            }
            case 3 -> {
                if (ticks > 60) {
                    shot(client, "fw_play3.png");
                    log("fw show tracked=" + Runner.trackedCount() + " playing=" + ShowRunner.isPlaying()
                            + " age=" + ShowRunner.age());
                    done = true;
                }
            }
            default -> {
            }
        }
    }

    private static void fireworkTour(Minecraft client) {
        if (tourPhase == 0) {
            if (tourTicks > 50) {
                client.setScreen(null);
                tourPhase = 1;
                tourTicks = 0;
            }
            tourTicks++;
            return;
        }
        tourTicks++;
        if (tourPhase == 1) {
            if (tourTicks < 2) {
                return;
            }
            tourTicks = 0;
            if (tourIndex >= FW_TOUR.length) {
                log("fw tour finished");
                done = true;
                return;
            }
            FireworkPreset preset = FireworkRegistry.byId(FW_TOUR[tourIndex]);
            if (preset == null) {
                log("fw tour missing " + FW_TOUR[tourIndex]);
                tourIndex++;
                return;
            }
            Vec3 eye = client.player.getEyePosition();
            Vec3 look = client.player.getLookAngle();
            double[] pos = {eye.x + look.x * 22.0, eye.y + look.y * 22.0, eye.z + look.z * 22.0};
            Runner.clearAll();
            Scene scene = preset.buildScene(1.0, client.player.getYRot());
            Runner.spawnSceneAt(scene, pos, client);
            log("fw tour " + preset.zh + " layers=" + scene.layers.size());
            tourPhase = 2;
        } else if (tourPhase == 2) {
            if (tourTicks > 22) {
                shot(client, "fw_" + FW_TOUR[tourIndex] + ".png");
                tourIndex++;
                tourPhase = 1;
                tourTicks = 0;
            }
        }
    }

    private static FireworkScreen fireworkScreen(Minecraft client) {
        return client.screen instanceof FireworkScreen screen ? screen : null;
    }


    private static double[] physOrigin;
    private static int physTicks;
    private static boolean physLogged;

    /** Diagnostic: spawns a bare shell and logs how far its particles travel over time. */
    private static void fireworkPhysicsTest(Minecraft client) {
        switch (phase) {
            case 0 -> {
                if (ticks > 60) {
                    Vec3 eye = client.player.getEyePosition();
                    Vec3 look = client.player.getLookAngle();
                    physOrigin = new double[]{eye.x + look.x * 10.0, eye.y + look.y * 10.0, eye.z + look.z * 10.0};
                    Scene scene = com.particlepanel.panel.FireworkRegistry.byId("text_love").buildScene(1.0, client.player.getYRot(), null, null, 1.0);
                    Runner.spawnSceneAt(scene, physOrigin, client);
                    log("phys spawned text yaw=" + client.player.getYRot() + " layers=" + scene.layers.size());
                    phase = 1;
                    ticks = 0;
                    physTicks = 0;
                }
            }
            case 1 -> {
                physTicks++;
                if (physTicks % 5 == 0) {
                    double min = Double.MAX_VALUE;
                    double max = 0;
                    double mnx = 9, mxx = -9, mny = 9, mxy = -9, mnz = 9, mxz = -9;
                    int n = 0;
                    for (net.minecraft.client.particle.Particle particle : Runner.devTracked()) {
                        double dx = ((com.noone.particleex.mixin.IParticleMixin) particle).getX() - physOrigin[0];
                        double dy = ((com.noone.particleex.mixin.IParticleMixin) particle).getY() - physOrigin[1];
                        double dz = ((com.noone.particleex.mixin.IParticleMixin) particle).getZ() - physOrigin[2];
                        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        min = Math.min(min, dist);
                        max = Math.max(max, dist);
                        mnx = Math.min(mnx, dx); mxx = Math.max(mxx, dx);
                        mny = Math.min(mny, dy); mxy = Math.max(mxy, dy);
                        mnz = Math.min(mnz, dz); mxz = Math.max(mxz, dz);
                        n++;
                    }
                    log("phys axes x[" + String.format(java.util.Locale.ROOT, "%.1f", mnx) + "," + String.format(java.util.Locale.ROOT, "%.1f", mxx)
                            + "] y[" + String.format(java.util.Locale.ROOT, "%.1f", mny) + "," + String.format(java.util.Locale.ROOT, "%.1f", mxy)
                            + "] z[" + String.format(java.util.Locale.ROOT, "%.1f", mnz) + "," + String.format(java.util.Locale.ROOT, "%.1f", mxz) + "]");
                    log("phys t=" + physTicks + " n=" + n + " min=" + String.format(java.util.Locale.ROOT, "%.2f", min)
                            + " max=" + String.format(java.util.Locale.ROOT, "%.2f", max));
                }
                if (physTicks == 20) {
                    shot(client, "fw_text_phys.png");
                }
                if (physTicks > 40) {
                    done = true;
                }
            }
            default -> {
            }
        }
    }


    private static boolean cmdTestDone;

    /** Diagnostic: check which particle argument forms the ParticleEx command accepts. */
    private static void particleCommandTest(Minecraft client) {
        if (cmdTestDone || ticks < 60 || client.getSingleplayerServer() == null || client.player == null) {
            return;
        }
        cmdTestDone = true;
        var server = client.getSingleplayerServer();
        server.execute(() -> {
            var source = server.createCommandSourceStack().withSuppressedOutput();
            String[] commands = {
                    "particleex normal minecraft:flame 100 100 100 1 0.5 0.5 1 0.0 0.0 0.0 0.4 0.4 0.4 30 40 \"vx=x*0.1;vy=0.05;vz=z*0.1\" 1.0 null",
                    "particleex normal minecraft:dust 100 100 100 1.0 0.2 0.2 1.0 0.0 0.0 0.0 0.4 0.4 0.4 30 40 \"vx=x*0.1;vy=0.05;vz=z*0.1\" 1.0 null",
                    "particleex normal minecraft:dust{color:[1.0,0.2,0.2],scale:1.0} 100 100 100 1.0 0.2 0.2 1.0 0.0 0.0 0.0 0.4 0.4 0.4 30 40 \"vx=x*0.1;vy=0.05;vz=z*0.1\" 1.0 null",
                    "particleex normal minecraft:end_rod 100 100 100 1 0.2 0.2 1 0.0 0.0 0.0 0.4 0.4 0.4 30 40 \"vx=x*0.1;vy=0.05;vz=z*0.1\" 1.0 null"
            };
            for (String command : commands) {
                try {
                    int result = server.getCommands().getDispatcher().execute(command, source);
                    log("cmd test [" + command.substring(0, Math.min(60, command.length())) + "] result=" + result);
                } catch (Exception e) {
                    log("cmd test exception: " + e.getMessage());
                }
            }
        });
    }


    private static com.particlepanel.panel.CommandExport.Result exportResult;
    private static int exportPhase;
    private static int exportTicks;

    /** End-to-end test: export, replay via /ppanelplay, place the structure and press its button. */
    private static void fireworkExportTest(Minecraft client) {
        if (client.player == null || client.getSingleplayerServer() == null) {
            return;
        }
        var server = client.getSingleplayerServer();
        exportTicks++;
        switch (exportPhase) {
            case 0 -> {
                if (exportTicks > 70) {
                    exportResult = com.particlepanel.panel.CommandExport.export(
                            com.particlepanel.panel.Show.sample(), client);
                    var lite = com.particlepanel.panel.CommandExport.export(
                            com.particlepanel.panel.Show.sample(), client,
                            com.particlepanel.panel.CommandExport.Format.LITEMATIC);
                    log("litematic export ok=" + lite.ok() + " path=" + lite.nbtPath());
                    try {
                        String clip = client.keyboardHandler.getClipboard();
                        log("clipboard len=" + clip.length() + " head=" + clip.substring(0, Math.min(40, clip.length())));
                    } catch (RuntimeException e) {
                        log("clipboard check failed: " + e);
                    }
                    log("export result ok=" + exportResult.ok() + " msg=" + exportResult.message()
                            + " name=" + exportResult.name() + " cmdLen=" + exportResult.command().length()
                            + " nbt=" + exportResult.nbtPath());
                    for (String line : exportResult.lines()) {
                        log("export line: " + line);
                    }
                    exportPhase = 1;
                    exportTicks = 0;
                }
            }
            case 1 -> {
                if (exportTicks == 2) {
                    Vec3 eye = client.player.getEyePosition();
                    Vec3 spot = eye.add(0, -22, 0);
                    int bx = (int) Math.floor(spot.x);
                    int by = (int) Math.floor(spot.y);
                    int bz = (int) Math.floor(spot.z);
                    exportOrigin = new double[]{bx + 0.5, by + 1.0, bz + 0.5};
                    server.execute(() -> {
                        var source = server.createCommandSourceStack().withSuppressedOutput();
                        try {
                            server.getCommands().getDispatcher().execute("reload", source);
                            log("export datapack reloaded");
                        } catch (Exception e) {
                            log("export reload exception: " + e);
                        }
                    });
                }
                if (exportTicks == 30) {
                    server.execute(() -> {
                        var source = server.createCommandSourceStack()
                                .withPosition(new Vec3(exportOrigin[0], exportOrigin[1], exportOrigin[2] - 1.0))
                                .withSuppressedOutput();
                        try {
                            int result = server.getCommands().getDispatcher().execute(
                                    exportResult.command(), source);
                            log("export direct command result=" + result + " cmd=" + exportResult.command());
                        } catch (Exception e) {
                            log("export direct command exception: " + e);
                        }
                    });
                }
                if (exportTicks > 42) {
                    log("export direct tracked=" + com.particlepanel.panel.Runner.trackedCount());
                    shot(client, "fw_export_1.png");
                    com.particlepanel.panel.ShowRunner.stop();
                    com.particlepanel.panel.Runner.clearAll();
                    exportPhase = 2;
                    exportTicks = 0;
                }
            }
            case 2 -> {
                if (exportTicks == 2) {
                    int bx = (int) Math.floor(exportOrigin[0]);
                    int by = (int) Math.floor(exportOrigin[1]);
                    int bz = (int) Math.floor(exportOrigin[2]);
                    server.execute(() -> {
                        try {
                            server.getStructureManager().onResourceManagerReload(server.getResourceManager());
                        } catch (Throwable t) {
                            log("export structure reload failed: " + t);
                        }
                        var source = server.createCommandSourceStack().withSuppressedOutput();
                        String place = "place template minecraft:" + exportResult.name() + " "
                                + bx + " " + by + " " + bz;
                        try {
                            int result = server.getCommands().getDispatcher().execute(place, source);
                            log("export place result=" + result + " (" + place + ")");
                        } catch (Exception e) {
                            log("export place exception: " + e);
                        }
                        var state = server.overworld().getBlockState(new net.minecraft.core.BlockPos(bx, by + 1, bz));
                        log("export command block state=" + state);
                    });
                }
                if (exportTicks > 12) {
                    exportPhase = 3;
                    exportTicks = 0;
                }
            }
            case 3 -> {
                if (exportTicks == 2) {
                    int bx = (int) Math.floor(exportOrigin[0]);
                    int by = (int) Math.floor(exportOrigin[1]);
                    int bz = (int) Math.floor(exportOrigin[2]);
                    server.execute(() -> {
                        var buttonPos = new net.minecraft.core.BlockPos(bx, by + 1, bz + 1);
                        var buttonState = server.overworld().getBlockState(buttonPos);
                        log("export button state=" + buttonState);
                        if (buttonState.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED)) {
                            server.overworld().setBlockAndUpdate(buttonPos,
                                    buttonState.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED, true));
                            log("export button powered=true");
                        } else {
                            var source = server.createCommandSourceStack().withSuppressedOutput();
                            try {
                                int result = server.getCommands().getDispatcher().execute(
                                        "setblock " + bx + " " + (by + 1) + " " + (bz - 1) + " minecraft:redstone_block", source);
                                log("export power result=" + result);
                            } catch (Exception e) {
                                log("export power exception: " + e);
                            }
                        }
                    });
                }
                if (exportTicks > 12) {
                    log("export structure tracked=" + com.particlepanel.panel.Runner.trackedCount());
                    shot(client, "fw_export_2.png");
                    done = true;
                }
            }
            default -> {
            }
        }
    }

    private static double[] exportOrigin;


    private static void tutorialTest(Minecraft client) {
        if (ticks > 70 && client.screen == null) {
            client.setScreen(new com.particlepanel.ui.TutorialScreen());
            phase = 1;
            ticks = 0;
            return;
        }
        if (phase == 1 && ticks > 20) {
            shot(client, "fw_tutorial.png");
            done = true;
        }
    }


    private static final String[] NEW_FAMILIES = {
            "crossette_red_gold", "fish_cyan", "horsetail_gold", "diamond_white",
            "triangle_red", "note_purple_cyan", "ghost_white", "parachute_white",
            "serpent_silver", "mine_orange", "multi_break_red_gold", "glitter_gold",
            "tilt_ring_red_blue", "swarm_gold"
    };
    private static int newTourIndex;
    private static int newTourTicks;

    /** Visual check of the 14 new shell families added in 1.4. */
    private static void newFamilyTour(Minecraft client) {
        if (client.player == null) {
            return;
        }
        if (newTourIndex >= NEW_FAMILIES.length) {
            done = true;
            return;
        }
        if (newTourTicks == 0) {
            String id = NEW_FAMILIES[newTourIndex];
            FireworkPreset preset = FireworkRegistry.byId(id);
            if (preset != null) {
                Vec3 eye = client.player.getEyePosition();
                Vec3 look = client.player.getLookAngle();
                double[] pos = {eye.x + look.x * 22.0, eye.y + look.y * 22.0, eye.z + look.z * 22.0};
                Runner.clearAll();
                Runner.spawnSceneAt(preset.buildScene(1.0, client.player.getYRot()), pos, client);
            }
            newTourTicks = 1;
            return;
        }
        newTourTicks++;
        if (newTourTicks > 24) {
            shot(client, "fwnew_" + NEW_FAMILIES[newTourIndex] + ".png");
            newTourIndex++;
            newTourTicks = 0;
        }
    }


    private static void wheelTest(Minecraft client) {
        if (ticks > 60 && client.screen == null) {
            client.setScreen(new com.particlepanel.ui.FireworkScreen());
            phase = 1;
            ticks = 0;
            return;
        }
        if (phase == 1 && ticks > 20 && client.screen instanceof com.particlepanel.ui.FireworkScreen screen) {
            int before = screen.devEditorScroll();
            screen.mouseScrolled(300, 150, 0, -3);
            log("wheel test editor " + before + " -> " + screen.devEditorScroll()
                    + " timelineOffset=" + screen.devSummary());
            int before2 = screen.devEditorScroll();
            screen.mouseScrolled(420, 220, 0, -3);
            log("wheel test editor2 " + before2 + " -> " + screen.devEditorScroll());
            done = true;
        }
    }

    private static void viewportTest(Minecraft client) {
        switch (phase) {
            case 0 -> {
                if (ticks > 70 && client.screen == null) {
                    client.options.hideGui = false;
                    client.setScreen(new com.particlepanel.ui.FireworkScreen());
                    phase = 1;
                    ticks = 0;
                }
            }
            case 1 -> {
                if (ticks > 20 && client.screen instanceof com.particlepanel.ui.FireworkScreen fw) {
                    boolean camActive = com.particlepanel.viewport.EditorCamera.isActive();
                    int[] vp = fw.devViewportRect();
                    double eyeDist = com.particlepanel.viewport.EditorCamera.position().distanceTo(client.player.getEyePosition());
                    log("viewport firework open camActive=" + camActive + " eyeDist=" + String.format(java.util.Locale.ROOT, "%.2f", eyeDist)
                            + " vp=" + vp[0] + "," + vp[1] + "," + vp[2] + "x" + vp[3]);
                    if (!camActive || eyeDist > 0.5 || vp[2] <= 100 || vp[3] <= 100) {
                        log("viewport FAIL: invalid firework viewport, inactive camera, or unexpected camera jump");
                        done = true;
                        return;
                    }
                    shot(client, "viewport_firework.png");
                    int[] leftDock = com.particlepanel.ui.WorkspaceState.dockLayout().rect(
                            com.particlepanel.ui.UiLayoutConfig.DockId.LIBRARY);
                    int[] statusRect = fw.devStatusBarRect();
                    boolean statusAlignedOk = leftDock[3] > 0 && statusRect[3] > 0
                            && (statusRect[1] + statusRect[3]) == (leftDock[1] + leftDock[3])
                            && statusRect[0] == vp[0] && statusRect[2] == vp[2];
                    int[] tbTick = com.particlepanel.ui.Ui.scrollThumbBounds(0, 480, 150, 300, 400);
                    boolean thumbBoundsOk = tbTick[0] == 180 && tbTick[1] == 120;
                    boolean timelineUxOk = fw.devTimelineTest();
                    int[] grid3a = com.particlepanel.ui.ModalWindowFrame.galleryGrid(420, 854, 5);
                    int[] grid3b = com.particlepanel.ui.ModalWindowFrame.galleryGrid(540, 854, 5);
                    int[] grid4 = com.particlepanel.ui.ModalWindowFrame.galleryGrid(546, 854, 5);
                    int[] gridWide = com.particlepanel.ui.ModalWindowFrame.galleryGrid(1800, 1920, 5);
                    boolean galleryStretchOk = grid3a[0] == 3
                            && grid3b[0] == 3 && grid3b[2] > grid3a[2] + 30 && grid3b[3] == grid3a[3]
                            && grid4[0] == 4 && grid4[3] == grid3a[3]
                            && gridWide[0] > 6 && gridWide[3] == grid4[3];
                    com.particlepanel.ui.GalleryLayoutAnimator anim = new com.particlepanel.ui.GalleryLayoutAnimator();
                    int[] aOut = new int[4];
                    anim.beginFrame(3, 110, 0.05f);
                    anim.step("c3", 0, 110, 170, 105, aOut);
                    anim.endFrame();
                    boolean animMidOk = false;
                    boolean animNoOvershoot = aOut[0] == 0 && aOut[1] == 110 && aOut[2] == 170 && aOut[3] == 105;
                    int prevX = aOut[0];
                    int step1DeltaX = 0;
                    int step2DeltaX = 0;
                    for (int s = 1; s <= 16; s++) {
                        anim.beginFrame(4, 110, 0.05f);
                        anim.step("c3", 399, 0, 128, 105, aOut);
                        anim.endFrame();
                        if (s == 1) {
                            step1DeltaX = aOut[0] - prevX;
                            animMidOk = aOut[0] > 0 && aOut[0] < 399
                                    && aOut[1] < 110 && aOut[1] > 0
                                    && aOut[2] < 170 && aOut[2] > 128;
                        } else if (s == 2) {
                            step2DeltaX = aOut[0] - prevX;
                        }
                        if (aOut[0] < 0 || aOut[0] > 399 || aOut[1] < 0 || aOut[1] > 110
                                || aOut[2] < 128 || aOut[2] > 170 || aOut[3] != 105) {
                            animNoOvershoot = false;
                        }
                        prevX = aOut[0];
                    }
                    boolean animConverged = Math.abs(aOut[0] - 399) <= 1 && Math.abs(aOut[1]) <= 1
                            && Math.abs(aOut[2] - 128) <= 1 && aOut[3] == 105;
                    boolean galleryAnimOk = animMidOk && step2DeltaX > step1DeltaX && animNoOvershoot && animConverged;
                    log("viewport ux statusAligned=" + statusAlignedOk + " thumbBounds=" + thumbBoundsOk
                            + " timelineUx=" + timelineUxOk + " galleryStretch=" + galleryStretchOk
                            + " galleryAnim=" + galleryAnimOk + " galleryCols=" + grid4[0] + "->" + gridWide[0]);
                    if (!statusAlignedOk || !thumbBoundsOk || !timelineUxOk || !galleryStretchOk || !galleryAnimOk) {
                        log("viewport FAIL: status bar alignment, thumb sync, timeline UX, or gallery stretch/anim check failed");
                        done = true;
                        return;
                    }
                    if (!fw.devClick("act:shortcuts")) {
                        log("viewport FAIL: shortcut entry");
                        done = true;
                        return;
                    }
                    phase = 101;
                    ticks = 0;
                }
            }
            case 101 -> {
                if (ticks > 3 && client.screen instanceof com.particlepanel.ui.FireworkScreen fw) {
                    if (!fw.devClick("theme:bind:play")) {
                        log("viewport FAIL: shortcut settings");
                        done = true;
                        return;
                    }
                    fw.keyPressed(new net.minecraft.client.input.KeyEvent(256, 0, 0));
                    fw.devClick("theme:close");
                    phase = 102;
                    ticks = 0;
                }
            }
            case 102 -> {
                if (ticks > 3 && client.screen instanceof com.particlepanel.ui.FireworkScreen fw) {
                    boolean fwGalOpened = fw.devClick("fwgal:open");
                    log("viewport fwGalleryOpened=" + fwGalOpened);
                    phase = 11;
                    ticks = 0;
                }
            }
            case 11 -> {
                if (ticks > 6 && client.screen instanceof com.particlepanel.ui.FireworkScreen fw) {
                    shot(client, "viewport_fw_gallery.png");
                    boolean fwGalClosed = fw.devClick("fwgal:close");
                    log("viewport fwGalleryClosed=" + fwGalClosed);
                    fw.devClick("vp:tab");
                    phase = 10;
                    ticks = 0;
                }
            }
            case 10 -> {
                if (ticks > 3 && client.screen instanceof com.particlepanel.ui.FireworkScreen fw) {
                    shot(client, "viewport_hidden_ui.png");
                    fw.devClick("vp:tab");

                    Shot sel = fw.devShow().shots.get(0);
                    double origBurstX = sel.offX;
                    double origBurstY = sel.offY;
                    double origBurstZ = sel.offZ;
                    fw.devViewportGizmoDrag(4.3, 2.2, -1.7, false, false);
                    boolean wholeOk = Math.abs((sel.offX - origBurstX) - 4.3) < 1e-6
                            && Math.abs((sel.offY - origBurstY) - 2.2) < 1e-6
                            && Math.abs((sel.offZ - origBurstZ) - (-1.7)) < 1e-6
                            && sel.customLaunch;
                    double afterWholeBurstX = sel.offX;
                    double afterWholeLaunchX = sel.launchX;

                    fw.devSelectPoint(true);
                    fw.devViewportGizmoDrag(5.23, 0.0, 3.78, true, true);
                    double snapCheckX = Math.abs(sel.launchX * 2.0 - Math.round(sel.launchX * 2.0));
                    double snapCheckZ = Math.abs(sel.launchZ * 2.0 - Math.round(sel.launchZ * 2.0));
                    boolean soloSnapOk = sel.customLaunch
                            && Math.abs(sel.offX - afterWholeBurstX) < 1e-6
                            && Math.abs(sel.launchX - afterWholeLaunchX) > 1.0
                            && snapCheckX < 1e-6 && snapCheckZ < 1e-6;

                    double[] lPt = {sel.launchX, sel.launchY, sel.launchZ};
                    double[] bPt = {sel.offX, sel.offY, sel.offZ};
                    double[] mid = com.particlepanel.viewport.GizmoMath.evalParabola(lPt, bPt, 0.5);
                    boolean parabolaOk = mid[1] > (lPt[1] + bPt[1]) * 0.5 + 0.1;

                    log("viewport drag wholeOk=" + wholeOk + " soloSnapOk=" + soloSnapOk + " parabolaOk=" + parabolaOk);
                    if (!wholeOk || !soloSnapOk || !parabolaOk) {
                        log("viewport FAIL: gizmo drag or parabola assertion failed");
                        done = true;
                        return;
                    }
                    fw.devClick("act:play");
                    phase = 2;
                    ticks = 0;
                }
            }
            case 2 -> {
                if (ticks > 32) {
                    shot(client, "viewport_parabola.png");
                    if (client.screen instanceof com.particlepanel.ui.FireworkScreen fw) {
                        fw.devClick("act:stop");
                        com.particlepanel.panel.Runner.clearAll();
                        // Verify v1.8 EffectParams JSON backward-compat + round-trip + physics profile ordering
                        com.particlepanel.panel.Show legacyShow = com.particlepanel.panel.ShowCodec.fromJson(
                                "{\"shots\":[{\"presetId\":\"peony_red\",\"time\":0,\"effects\":{\"gravity\":1.2}}]}");
                        boolean legacyCompatOk = legacyShow != null && legacyShow.shots.size() == 1
                                && Math.abs(legacyShow.shots.get(0).effects.gravity - 1.2) < 1e-6
                                && Math.abs(legacyShow.shots.get(0).effects.burstPower - 1.0) < 1e-6
                                && Math.abs(legacyShow.shots.get(0).effects.drag - 1.0) < 1e-6
                                && Math.abs(legacyShow.shots.get(0).effects.brightness - 1.0) < 1e-6
                                && Math.abs(legacyShow.shots.get(0).effects.density - 1.0) < 1e-6;
                        com.particlepanel.panel.Show customShow = new com.particlepanel.panel.Show();
                        com.particlepanel.panel.Shot cs = new com.particlepanel.panel.Shot("crossette_red", 0);
                        cs.scale = 4.2;
                        cs.effects.burstPower = 1.6;
                        cs.effects.drag = 0.8;
                        cs.effects.brightness = 1.5;
                        cs.effects.density = 1.2;
                        customShow.shots.add(cs);
                        com.particlepanel.panel.Show roundTripShow = com.particlepanel.panel.ShowCodec.fromJson(
                                com.particlepanel.panel.ShowCodec.compact(customShow));
                        boolean roundTripOk = roundTripShow != null && !roundTripShow.shots.isEmpty()
                                && Math.abs(roundTripShow.shots.get(0).scale - 4.2) < 1e-6
                                && Math.abs(roundTripShow.shots.get(0).effects.burstPower - 1.6) < 1e-6
                                && Math.abs(roundTripShow.shots.get(0).effects.drag - 0.8) < 1e-6
                                && Math.abs(roundTripShow.shots.get(0).effects.brightness - 1.5) < 1e-6
                                && Math.abs(roundTripShow.shots.get(0).effects.density - 1.2) < 1e-6;
                        boolean paramsCompatOk = legacyCompatOk && roundTripOk;

                        boolean physicsOrderOk = com.particlepanel.panel.FireworkPhysicsProfile.of(
                                com.particlepanel.panel.FireworkFamily.WILLOW).terminalVelocity()
                                > com.particlepanel.panel.FireworkPhysicsProfile.of(
                                        com.particlepanel.panel.FireworkFamily.PEONY).terminalVelocity();

                        if (client.player != null && client.player.connection != null) {
                            client.player.connection.sendCommand("time set midnight");
                        }
                        double yawRad = Math.toRadians(com.particlepanel.viewport.EditorCamera.yaw());
                        double pitchRad = Math.toRadians(com.particlepanel.viewport.EditorCamera.pitch());
                        double fxDirX = -Math.sin(yawRad) * Math.cos(pitchRad);
                        double fxDirY = -Math.sin(pitchRad);
                        double fxDirZ = Math.cos(yawRad) * Math.cos(pitchRad);
                        double cx = com.particlepanel.viewport.EditorCamera.x() + fxDirX * 28.0;
                        double cy = com.particlepanel.viewport.EditorCamera.y() + fxDirY * 28.0 + 4.0;
                        double cz = com.particlepanel.viewport.EditorCamera.z() + fxDirZ * 28.0;

                        com.particlepanel.panel.EffectParams boostFx = new com.particlepanel.panel.EffectParams();
                        boostFx.brightness = 1.4;
                        com.particlepanel.panel.FireworkPreset chry = com.particlepanel.panel.FireworkRegistry.byId("chrysanthemum_gold");
                        com.particlepanel.panel.FireworkPreset willow = com.particlepanel.panel.FireworkRegistry.byId("willow_gold");
                        com.particlepanel.panel.FireworkPreset cross = com.particlepanel.panel.FireworkRegistry.byId("crossette_red");
                        com.particlepanel.panel.FireworkPhysicsEngine.spawnShell(chry, new double[]{cx, cy, cz},
                                3.4, com.particlepanel.viewport.EditorCamera.yaw(), "", null, 1.0, boostFx, false, client);
                        com.particlepanel.panel.FireworkPhysicsEngine.spawnShell(willow, new double[]{cx - 10.0, cy + 2.0, cz},
                                3.2, com.particlepanel.viewport.EditorCamera.yaw(), "", null, 1.0, boostFx, false, client);
                        com.particlepanel.panel.FireworkPhysicsEngine.spawnShell(cross, new double[]{cx + 10.0, cy + 1.0, cz},
                                3.2, com.particlepanel.viewport.EditorCamera.yaw(), "", null, 1.0, boostFx, false, client);
                        log("viewport v18 setup paramsCompatOk=" + paramsCompatOk + " physicsOrderOk=" + physicsOrderOk);
                        if (!paramsCompatOk || !physicsOrderOk) {
                            log("viewport FAIL: v18 EffectParams compat or physics ordering check failed");
                            done = true;
                            return;
                        }
                    }
                    phase = 40;
                    ticks = 0;
                }
            }
            case 40 -> {
                if (ticks > 16 && client.screen instanceof com.particlepanel.ui.FireworkScreen fw) {
                    int fbCount = com.particlepanel.panel.FireworkGlowTracker.trackedCount();
                    int trkCount = com.particlepanel.panel.Runner.trackedCount();
                    int activeStars = com.particlepanel.panel.FireworkPhysicsEngine.activeStarCount();
                    boolean fullbrightOk = fbCount > 0 && trkCount > 80 && activeStars > 0;
                    shot(client, "viewport_v18_firework_burst.png");
                    log("viewport v18 fullbrightOk=" + fullbrightOk + " fullbright=" + fbCount
                            + " tracked=" + trkCount + " activeStars=" + activeStars);
                    if (!fullbrightOk) {
                        log("viewport FAIL: v18 fullbright or active star tracking failed");
                        done = true;
                        return;
                    }
                    if (client.player != null && client.player.connection != null) {
                        client.player.connection.sendCommand("time set noon");
                    }
                    com.particlepanel.panel.Runner.clearAll();
                    fw.devClick("ws:particle");
                    phase = 3;
                    ticks = 0;
                }
            }
            case 3 -> {
                if (ticks > 20 && client.screen instanceof com.particlepanel.ui.PanelScreen ps) {
                    boolean camActive = com.particlepanel.viewport.EditorCamera.isActive();
                    boolean hideGuiWhileOpen = client.options.hideGui;
                    int[] vp = ps.viewportRect();
                    double panelEyeDist = com.particlepanel.viewport.EditorCamera.position().distanceTo(client.player.getEyePosition());
                    boolean layerMoved = ps.devViewportGizmoDrag(2.34, 1.12, -0.78, false, true);

                    log("viewport panel camActive=" + camActive + " hideGui=" + hideGuiWhileOpen
                            + " eyeDist=" + String.format(java.util.Locale.ROOT, "%.2f", panelEyeDist)
                            + " vp=" + vp[0] + "," + vp[1] + "," + vp[2] + "x" + vp[3] + " layerMoved=" + layerMoved);
                    if (!camActive || !hideGuiWhileOpen || panelEyeDist > 0.5 || !layerMoved) {
                        log("viewport FAIL: panel camera or hideGui check failed");
                        done = true;
                        return;
                    }
                    shot(client, "viewport_panel.png");
                    boolean galOpened = ps.devClick("pcat:gallery");
                    log("viewport galleryOpened=" + galOpened);
                    phase = 30;
                    ticks = 0;
                }
            }
            case 30 -> {
                if (ticks > 6 && client.screen instanceof com.particlepanel.ui.PanelScreen ps) {
                    shot(client, "viewport_gallery.png");
                    boolean galClosed = ps.devClick("pgal:close");
                    boolean themeOpened = ps.devClick("vp:theme");
                    log("viewport galleryClosed=" + galClosed + " themeOpened=" + themeOpened);
                    phase = 310;
                    ticks = 0;
                }
            }
            case 310 -> {
                if (ticks > 3 && client.screen instanceof PanelScreen ps) {
                    if (!ps.devClick("theme:page:PERFORMANCE")) {
                        log("viewport FAIL: missing settings tabs");
                        done = true;
                        return;
                    }
                    phase = 311;
                    ticks = 0;
                }
            }
            case 311 -> {
                if (ticks > 3 && client.screen instanceof PanelScreen ps) {
                    var button = new MouseButtonInfo(0, 0);
                    int y = (ps.height - Math.min(324, ps.height - 12)) / 2 + 69;
                    var center = new MouseButtonEvent(ps.width / 2, y, button);
                    var right = new MouseButtonEvent(ps.width, y, button);
                    FireworkQuality previous = FireworkQuality.current();
                    boolean previousSmoke = FireworkQuality.burstSmokeEnabled();
                    ps.mouseClicked(center, false);
                    ps.mouseDragged(right, ps.width / 2, 0);
                    ps.mouseReleased(right);
                    boolean ok = FireworkQuality.current() == FireworkQuality.FULL
                            && ps.devClick("theme:quality:smoke")
                            && FireworkQuality.burstSmokeEnabled() != previousSmoke
                            && ps.devClick("theme:quality:reset") && FireworkQuality.current() == FireworkQuality.DEFAULT
                            && !FireworkQuality.burstSmokeEnabled();
                    if (!previous.save(previousSmoke) || !ok) {
                        log("viewport FAIL: quality drag, burst smoke or reset");
                        done = true;
                        return;
                    }
                    shot(client, "settings_performance.png");
                    ps.devClick("theme:page:KEYS");
                    phase = 312;
                    ticks = 0;
                }
            }
            case 312 -> {
                if (ticks > 3 && client.screen instanceof PanelScreen ps) {
                    shot(client, "settings_keys.png");
                    if (!ps.devClick("theme:bind:play")) {
                        log("viewport FAIL: shortcut page");
                        done = true;
                        return;
                    }
                    ps.keyPressed(new net.minecraft.client.input.KeyEvent(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE, 0, 0));
                    ps.devClick("theme:page:APPEARANCE");
                    phase = 31;
                    ticks = 0;
                }
            }
            case 31 -> {
                if (ticks > 3 && client.screen instanceof com.particlepanel.ui.PanelScreen ps) {
                    com.particlepanel.ui.UiThemeConfig cfg = com.particlepanel.ui.UiThemeConfig.get();
                    int resetsBefore = com.particlepanel.ui.SystemFontRenderer.devAtlasResetCount();
                    int savedPri = cfg.current().primaryRgb;
                    for (int i = 0; i < 60; i++) {
                        int rgb = com.particlepanel.panel.ColorUtil.hsv((i * 6.0) % 360.0, 0.85, 0.92);
                        cfg.current().primaryRgb = rgb;
                        com.particlepanel.ui.SystemFontRenderer.width(client.font,
                                "RGB " + ((rgb >> 16) & 0xFF) + "," + ((rgb >> 8) & 0xFF) + "," + (rgb & 0xFF));
                        com.particlepanel.ui.SystemFontRenderer.width(client.font,
                                String.format(java.util.Locale.ROOT, "#%06X", rgb & 0xFFFFFF));
                    }
                    cfg.current().primaryRgb = savedPri;
                    int resetsAfter = com.particlepanel.ui.SystemFontRenderer.devAtlasResetCount();
                    boolean zeroFlicker = resetsAfter == resetsBefore;

                    cfg.setFontSizePct(75);
                    int lhSmall = com.particlepanel.ui.SystemFontRenderer.lineHeight(client.font);
                    cfg.setFontSizePct(135);
                    int lhLarge = com.particlepanel.ui.SystemFontRenderer.lineHeight(client.font);
                    cfg.setFontSizePct(100);
                    boolean fontSizeOk = lhLarge > lhSmall;

                    boolean drawerOpened = ps.devClick("theme:font:toggle");
                    log("viewport zeroFlicker=" + zeroFlicker + " resets=" + resetsBefore + "->" + resetsAfter
                            + " fontSizeOk=" + fontSizeOk + " (" + lhSmall + "->" + lhLarge + ") drawerOpened=" + drawerOpened);
                    if (!zeroFlicker || !fontSizeOk || !drawerOpened) {
                        log("viewport FAIL: font flicker or font size check failed");
                        done = true;
                        return;
                    }
                    phase = 32;
                    ticks = 0;
                }
            }
            case 32 -> {
                if (ticks > 2 && client.screen instanceof com.particlepanel.ui.PanelScreen ps) {
                    shot(client, "viewport_theme_font_drawer.png");
                    boolean pickAlt = ps.devClick("theme:font:pick:1");
                    boolean reopen = ps.devClick("theme:font:toggle");
                    boolean pickSys = ps.devClick("theme:font:pick:0");
                    boolean vsOk = ps.devClick("theme:preset:VS");
                    boolean vscOk = ps.devClick("theme:preset:VSCODE");
                    boolean gOk = ps.devClick("theme:preset:GOOGLE");
                    boolean winOk = ps.devClick("theme:preset:WINDOWS_TILE");
                    boolean axOk = ps.devClick("theme:preset:AXIOM");
                    log("viewport themeSwitch vs=" + vsOk + " vsc=" + vscOk + " google=" + gOk
                            + " tile=" + winOk + " axiom=" + axOk + " fontDrawer=" + (pickAlt && reopen && pickSys));
                    phase = 33;
                    ticks = 0;
                }
            }
            case 33 -> {
                if (ticks > 3 && client.screen instanceof com.particlepanel.ui.PanelScreen ps) {
                    shot(client, "viewport_theme.png");
                    ps.devClick("theme:preset:GOOGLE");
                    phase = 34;
                    ticks = 0;
                }
            }
            case 34 -> {
                if (ticks > 2 && client.screen instanceof com.particlepanel.ui.PanelScreen ps) {
                    shot(client, "viewport_theme_google.png");
                    ps.devClick("theme:preset:AXIOM");
                    com.particlepanel.ui.UiThemeConfig.get().current().cornerRadius = 6;
                    phase = 35;
                    ticks = 0;
                }
            }
            case 35 -> {
                if (ticks > 2 && client.screen instanceof com.particlepanel.ui.PanelScreen ps) {
                    com.particlepanel.ui.UiThemeConfig tcfg = com.particlepanel.ui.UiThemeConfig.get();
                    int panelR = tcfg.panelRadius();
                    int topHeaderR = tcfg.topHeaderRadius();
                    int cardR = tcfg.cardRadius();
                    int btnR = tcfg.buttonRadius(12);
                    int microR = tcfg.microRadius(8);
                    boolean radiiOk = panelR == 6 && topHeaderR == 5 && cardR == 4 && btnR == 4 && microR == 2;
                    log("viewport concentricRadiiOk=" + radiiOk + " panel=" + panelR + " header=" + topHeaderR
                            + " card=" + cardR + " btn=" + btnR + " micro=" + microR);
                    if (!radiiOk) {
                        log("viewport FAIL: concentric radius check failed");
                        done = true;
                        return;
                    }
                    shot(client, "viewport_theme_radius6.png");
                    tcfg.current().cornerRadius = 0;
                    ps.keyPressed(new net.minecraft.client.input.KeyEvent(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE, 0, 0));

                    com.particlepanel.ui.UiLayoutConfig lcfg = com.particlepanel.ui.UiLayoutConfig.get();
                    com.particlepanel.ui.UiLayoutConfig.PanelPlacement ins =
                            lcfg.activePlacement(com.particlepanel.ui.UiLayoutConfig.DockId.INSPECTOR);
                    ins.zone = com.particlepanel.ui.UiLayoutConfig.DockZone.FLOATING;
                    ins.anchor = com.particlepanel.ui.UiLayoutConfig.AnchorPoint.TOP_RIGHT;
                    ins.relOffsetX = -0.04;
                    ins.relOffsetY = 0.05;
                    ins.widthFrac = 0.22;
                    ins.heightFrac = 0.45;
                    ins.collapsed = false;
                    phase = 36;
                    ticks = 0;
                }
            }
            case 36 -> {
                if (ticks > 12 && client.screen instanceof com.particlepanel.ui.PanelScreen ps) {
                    shot(client, "viewport_v172_custom_float.png");
                    boolean layOpen = ps.devClick("vp:layout");
                    log("viewport layoutDialogOpened=" + layOpen);
                    if (!layOpen) {
                        log("viewport FAIL: layout dialog open failed");
                        done = true;
                        return;
                    }
                    phase = 37;
                    ticks = 0;
                }
            }
            case 37 -> {
                if (ticks > 5 && client.screen instanceof com.particlepanel.ui.PanelScreen ps) {
                    ps.devClick("layout:save:0");
                    phase = 38;
                    ticks = 0;
                }
            }
            case 38 -> {
                if (ticks > 4 && client.screen instanceof com.particlepanel.ui.PanelScreen ps) {
                    shot(client, "viewport_v172_layout_dialog.png");
                    com.particlepanel.ui.UiLayoutConfig lcfg = com.particlepanel.ui.UiLayoutConfig.get();
                    ps.devClick("layout:reset");
                    boolean resetOk = lcfg.activePlacement(com.particlepanel.ui.UiLayoutConfig.DockId.INSPECTOR).zone
                            == com.particlepanel.ui.UiLayoutConfig.DockZone.RIGHT;
                    ps.devClick("layout:load:0");
                    com.particlepanel.ui.UiLayoutConfig.PanelPlacement loadedIns =
                            lcfg.activePlacement(com.particlepanel.ui.UiLayoutConfig.DockId.INSPECTOR);
                    boolean loadOk = loadedIns.zone == com.particlepanel.ui.UiLayoutConfig.DockZone.FLOATING
                            && loadedIns.anchor == com.particlepanel.ui.UiLayoutConfig.AnchorPoint.TOP_RIGHT
                            && Math.abs(loadedIns.widthFrac - 0.22) < 0.01;
                    ps.devClick("layout:clear:0");
                    ps.devClick("layout:reset");
                    boolean layoutPresetsOk = resetOk && loadOk;
                    log("viewport layoutPresetsOk=" + layoutPresetsOk + " resetOk=" + resetOk + " loadOk=" + loadOk);
                    if (!layoutPresetsOk) {
                        log("viewport FAIL: layout preset round-trip failed");
                        done = true;
                        return;
                    }
                    // Verify v1.7.2-beta.2 features: camera speed control, modal opacity, dock shade & section collapse
                    double defSpeed = com.particlepanel.viewport.EditorCamera.moveSpeed();
                    com.particlepanel.viewport.EditorCamera.setMoveSpeed(42.5);
                    double setSpeed = com.particlepanel.viewport.EditorCamera.moveSpeed();
                    com.particlepanel.viewport.EditorCamera.setMoveSpeed(0.01);
                    double minSpeed = com.particlepanel.viewport.EditorCamera.moveSpeed();
                    com.particlepanel.viewport.EditorCamera.setMoveSpeed(999.0);
                    double maxSpeed = com.particlepanel.viewport.EditorCamera.moveSpeed();
                    com.particlepanel.viewport.EditorCamera.setMoveSpeed(defSpeed);
                    double roundTrip = com.particlepanel.viewport.ViewportController.normToSpeed(
                            com.particlepanel.viewport.ViewportController.speedToNorm(12.5));
                    boolean speedOk = Math.abs(defSpeed - 1.0) < 1e-6 && Math.abs(setSpeed - 42.5) < 1e-6
                            && Math.abs(minSpeed - 0.1) < 1e-6 && Math.abs(maxSpeed - 100.0) < 1e-6
                            && Math.abs(roundTrip - 12.5) < 0.05;

                    com.particlepanel.ui.UiThemeConfig tcfg = com.particlepanel.ui.UiThemeConfig.get();
                    int defModalOp = tcfg.current().modalOpacity;
                    tcfg.current().modalOpacity = 10;
                    tcfg.current().clamp();
                    int clampedModalOp = tcfg.current().modalOpacity;
                    tcfg.current().modalOpacity = defModalOp;
                    boolean modalOpacityOk = defModalOp == 96 && clampedModalOp == 50;

                    com.particlepanel.ui.DockLayoutManager dlm = com.particlepanel.ui.WorkspaceState.dockLayout();
                    ps.devClick("layout:close");
                    ps.devClick("sec:geom");
                    ps.devClick("sec:timepos.offset");
                    dlm.toggleShaded(com.particlepanel.ui.UiLayoutConfig.DockId.LIBRARY);
                    phase = 39;
                    ticks = 0;
                    log("viewport speedOk=" + speedOk + " modalOpacityOk=" + modalOpacityOk);
                    if (!speedOk || !modalOpacityOk) {
                        log("viewport FAIL: camera speed or modal opacity check failed");
                        done = true;
                        return;
                    }
                }
            }
            case 39 -> {
                if (ticks > 8 && client.screen instanceof com.particlepanel.ui.PanelScreen ps) {
                    com.particlepanel.ui.DockLayoutManager dlm = com.particlepanel.ui.WorkspaceState.dockLayout();
                    int[] libRect = dlm.rect(com.particlepanel.ui.UiLayoutConfig.DockId.LIBRARY);
                    boolean shadedOk = libRect[3] > 0 && libRect[3] <= 16;
                    shot(client, "viewport_v172b2_collapsed.png");
                    dlm.toggleShaded(com.particlepanel.ui.UiLayoutConfig.DockId.LIBRARY);
                    ps.devClick("sec:geom");
                    ps.devClick("sec:timepos.offset");
                    log("viewport shadedOk=" + shadedOk + " shadedH=" + libRect[3]);
                    if (!shadedOk) {
                        log("viewport FAIL: level-1 dock shade height check failed");
                        done = true;
                        return;
                    }
                    // Multi-layer P toggle close check from open workspace
                    ps.devClick("vp:layout");
                    ps.keyPressed(new net.minecraft.client.input.KeyEvent(org.lwjgl.glfw.GLFW.GLFW_KEY_P, 0, 0));
                    phase = 4;
                    ticks = 0;
                }
            }
            case 4 -> {
                if (ticks > 6) {
                    boolean camOff = !com.particlepanel.viewport.EditorCamera.isActive();
                    boolean hideGuiRestored = !client.options.hideGui;
                    boolean closed = client.screen == null;
                    log("viewport close closed=" + closed + " camOff=" + camOff + " hideGuiRestored=" + hideGuiRestored);
                    if (closed && camOff && hideGuiRestored) {
                        log("viewport test PASSED");
                    } else {
                        log("viewport FAIL: close toggle or hideGui restoration failed");
                    }
                    done = true;
                }
            }
            default -> {
            }
        }
    }

}
