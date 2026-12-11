// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.particlepanel.panel.Layer;
import com.particlepanel.panel.OriginMode;
import com.particlepanel.panel.PresetKind;
import com.particlepanel.panel.Scene;
import com.particlepanel.panel.Show;
import com.particlepanel.viewport.EditorCamera;
import com.particlepanel.viewport.ViewportController;
import com.particlepanel.viewport.ViewportScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Shared in-memory workspace state so the Particle System panel and Fireworks Show panel act as
 * two parallel, equal-tier workspaces that preserve their edits and camera when switching tabs.
 */
public final class WorkspaceState {
    public enum Kind {
        PARTICLE,
        FIREWORK
    }

    private static Kind lastOpened = Kind.PARTICLE;
    private static Scene particleScene;
    private static Show fireworkShow;
    private static ViewportController sharedViewport;
    private static DockLayoutManager sharedLayout;

    private WorkspaceState() {
    }

    public static DockLayoutManager dockLayout() {
        if (sharedLayout == null) {
            sharedLayout = new DockLayoutManager();
        }
        return sharedLayout;
    }

    public static ViewportController viewport(ViewportScreen screen, ViewportController.TargetAdapter adapter) {
        if (sharedViewport == null) {
            sharedViewport = new ViewportController(screen, adapter);
        } else {
            sharedViewport.rebind(screen, adapter);
        }
        return sharedViewport;
    }

    public static Kind lastOpened() {
        return lastOpened;
    }

    public static void setLastOpened(Kind kind) {
        if (kind != null) {
            lastOpened = kind;
        }
    }

    public static Scene particleScene() {
        if (particleScene == null) {
            particleScene = createDefaultScene();
        }
        return particleScene;
    }

    public static void setParticleScene(Scene scene) {
        if (scene != null) {
            particleScene = scene;
        }
    }

    public static Show fireworkShow(Minecraft client) {
        if (fireworkShow == null) {
            fireworkShow = Show.sample();
            initShowOrigin(fireworkShow, client);
        }
        return fireworkShow;
    }

    public static void setFireworkShow(Show show) {
        if (show != null) {
            fireworkShow = show;
        }
    }

    public static void switchTo(Minecraft client, Kind target) {
        if (client == null || target == null) {
            return;
        }
        if ((target == Kind.PARTICLE && client.screen instanceof PanelScreen)
                || (target == Kind.FIREWORK && client.screen instanceof FireworkScreen)) {
            return;
        }
        lastOpened = target;
        EditorCamera.prepareScreenSwitch();
        client.setScreen(target == Kind.PARTICLE ? new PanelScreen() : new FireworkScreen());
    }

    public static Scene createDefaultScene() {
        Scene s = new Scene();
        s.name = "默认组合";
        Layer sphere = new Layer(PresetKind.SPHERE);
        sphere.scale = 2.2;
        sphere.count = 320;
        Layer ring = new Layer(PresetKind.RING);
        ring.scale = 3.0;
        ring.count = 220;
        ring.delay = 8;
        Layer helix = new Layer(PresetKind.HELIX);
        helix.scale = 2.0;
        helix.count = 300;
        helix.delay = 16;
        s.layers.add(sphere);
        s.layers.add(ring);
        s.layers.add(helix);
        return s;
    }

    private static void initShowOrigin(Show show, Minecraft client) {
        if (client != null && client.player != null) {
            Vec3 eye = client.player.getEyePosition();
            Vec3 look = client.player.getLookAngle();
            show.originMode = OriginMode.MANUAL;
            show.manualX = eye.x + look.x * 45.0;
            show.manualY = eye.y + look.y * 45.0 + 18.0;
            show.manualZ = eye.z + look.z * 45.0;
        }
    }
}
