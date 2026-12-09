// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.viewport;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Renders MC 26.1.2 native 3D {@link Gizmos} (axes, planes, parabolic trajectories, markers)
 * whenever an Axiom-style {@link ViewportScreen} is active.
 */
public final class GizmoRenderer {
    private static final int COL_X = 0xFFFF3B30;
    private static final int COL_Y = 0xFF34C759;
    private static final int COL_Z = 0xFF288CFF;
    private static final int COL_HOVER = 0xFFFFEE44;

    private static boolean registered;

    private GizmoRenderer() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            Minecraft client = Minecraft.getInstance();
            if (client == null || client.levelRenderer == null || !(client.screen instanceof ViewportScreen vs)) {
                return;
            }
            try (var ignored = client.levelRenderer.collectPerFrameGizmos()) {
                vs.renderWorldGizmos(client, client.gameRenderer.getMainCamera());
            }
        });
    }

    public static void drawTranslateGizmo(Vec3 anchor, double scale, GizmoHandle hovered, GizmoHandle active, String label) {
        if (anchor == null) {
            return;
        }
        GizmoHandle highlight = active != GizmoHandle.NONE ? active : hovered;

        // Guide line when locked to a single axis during drag
        if (active == GizmoHandle.AXIS_X) {
            Gizmos.line(anchor.add(-64, 0, 0), anchor.add(64, 0, 0), 0xAAFF4433, 2.0f).setAlwaysOnTop();
        } else if (active == GizmoHandle.AXIS_Y) {
            Gizmos.line(anchor.add(0, -64, 0), anchor.add(0, 64, 0), 0xAA44FF66, 2.0f).setAlwaysOnTop();
        } else if (active == GizmoHandle.AXIS_Z) {
            Gizmos.line(anchor.add(0, 0, -64), anchor.add(0, 0, 64), 0xAA3399FF, 2.0f).setAlwaysOnTop();
        }

        // Three axis arrows
        int cx = highlight == GizmoHandle.AXIS_X ? COL_HOVER : COL_X;
        int cy = highlight == GizmoHandle.AXIS_Y ? COL_HOVER : COL_Y;
        int cz = highlight == GizmoHandle.AXIS_Z ? COL_HOVER : COL_Z;
        Gizmos.arrow(anchor, anchor.add(scale, 0, 0), cx, highlight == GizmoHandle.AXIS_X ? 5.0f : 3.5f).setAlwaysOnTop();
        Gizmos.arrow(anchor, anchor.add(0, scale, 0), cy, highlight == GizmoHandle.AXIS_Y ? 5.0f : 3.5f).setAlwaysOnTop();
        Gizmos.arrow(anchor, anchor.add(0, 0, scale), cz, highlight == GizmoHandle.AXIS_Z ? 5.0f : 3.5f).setAlwaysOnTop();

        // Axis labels
        Gizmos.billboardText("X", anchor.add(scale * 1.12, 0, 0), TextGizmo.Style.forColorAndCentered(cx)).setAlwaysOnTop();
        Gizmos.billboardText("Y", anchor.add(0, scale * 1.12, 0), TextGizmo.Style.forColorAndCentered(cy)).setAlwaysOnTop();
        Gizmos.billboardText("Z", anchor.add(0, 0, scale * 1.12), TextGizmo.Style.forColorAndCentered(cz)).setAlwaysOnTop();

        // Plane quads (XY, XZ, YZ)
        double p0 = scale * 0.24;
        double p1 = scale * 0.56;
        drawPlaneHandle(anchor.add(p0, p0, 0), anchor.add(p1, p0, 0), anchor.add(p1, p1, 0), anchor.add(p0, p1, 0),
                highlight == GizmoHandle.PLANE_XY ? COL_HOVER : COL_Z,
                highlight == GizmoHandle.PLANE_XY ? 0x66FFEE44 : 0x38288CFF);
        drawPlaneHandle(anchor.add(p0, 0, p0), anchor.add(p1, 0, p0), anchor.add(p1, 0, p1), anchor.add(p0, 0, p1),
                highlight == GizmoHandle.PLANE_XZ ? COL_HOVER : COL_Y,
                highlight == GizmoHandle.PLANE_XZ ? 0x66FFEE44 : 0x3834C759);
        drawPlaneHandle(anchor.add(0, p0, p0), anchor.add(0, p0, p1), anchor.add(0, p1, p1), anchor.add(0, p1, p0),
                highlight == GizmoHandle.PLANE_YZ ? COL_HOVER : COL_X,
                highlight == GizmoHandle.PLANE_YZ ? 0x66FFEE44 : 0x38FF3B30);

        // Center free-plane handle cube
        double cs = scale * 0.11;
        int centerStroke = highlight == GizmoHandle.CENTER ? COL_HOVER : 0xFFFFFFFF;
        int centerFill = highlight == GizmoHandle.CENTER ? 0xAAFFEE44 : 0x88FFFFFF;
        Gizmos.cuboid(new AABB(anchor.x - cs, anchor.y - cs, anchor.z - cs, anchor.x + cs, anchor.y + cs, anchor.z + cs),
                GizmoStyle.strokeAndFill(centerStroke, 2.0f, centerFill)).setAlwaysOnTop();

        if (label != null && !label.isEmpty()) {
            Gizmos.billboardText(label, anchor.add(0, -scale * 0.25, 0),
                    TextGizmo.Style.forColorAndCentered(0xFFFFFFFF)).setAlwaysOnTop();
        }
    }

    private static void drawPlaneHandle(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int stroke, int fill) {
        Gizmos.rect(a, b, c, d, GizmoStyle.strokeAndFill(stroke, 1.5f, fill)).setAlwaysOnTop();
    }

    public static void drawParabola(double[] from, double[] to, int argb, float width, boolean alwaysOnTop) {
        int segs = 18;
        double[] prev = GizmoMath.evalParabola(from, to, 0.0);
        for (int i = 1; i <= segs; i++) {
            double[] next = GizmoMath.evalParabola(from, to, i / (double) segs);
            GizmoProperties props = Gizmos.line(
                    new Vec3(prev[0], prev[1], prev[2]),
                    new Vec3(next[0], next[1], next[2]),
                    argb, width);
            if (alwaysOnTop) {
                props.setAlwaysOnTop();
            }
            prev = next;
        }
    }

    public static void drawMarker(Vec3 pos, double halfSize, int strokeArgb, int fillArgb, String label, boolean alwaysOnTop) {
        GizmoProperties props = Gizmos.cuboid(
                new AABB(pos.x - halfSize, pos.y - halfSize, pos.z - halfSize,
                        pos.x + halfSize, pos.y + halfSize, pos.z + halfSize),
                GizmoStyle.strokeAndFill(strokeArgb, 2.0f, fillArgb));
        if (alwaysOnTop) {
            props.setAlwaysOnTop();
        }
        if (label != null && !label.isEmpty()) {
            GizmoProperties tp = Gizmos.billboardText(label, pos.add(0, halfSize + 0.45, 0),
                    TextGizmo.Style.forColorAndCentered(strokeArgb));
            if (alwaysOnTop) {
                tp.setAlwaysOnTop();
            }
        }
    }

    public static void drawCircleXZ(Vec3 center, double radius, int argb, float width) {
        if (radius <= 0.05) {
            return;
        }
        int segs = 28;
        double px = center.x + radius;
        double pz = center.z;
        for (int i = 1; i <= segs; i++) {
            double ang = (Math.PI * 2.0 * i) / segs;
            double nx = center.x + Math.cos(ang) * radius;
            double nz = center.z + Math.sin(ang) * radius;
            Gizmos.line(new Vec3(px, center.y, pz), new Vec3(nx, center.y, nz), argb, width).setAlwaysOnTop();
            px = nx;
            pz = nz;
        }
    }
}
