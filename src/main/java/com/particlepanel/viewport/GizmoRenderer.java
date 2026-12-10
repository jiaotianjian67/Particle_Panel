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
    // Refined Axiom / Blender matte desaturated palette
    private static final int COL_X = 0xFFC85C5C;
    private static final int COL_Y = 0xFF63AD6E;
    private static final int COL_Z = 0xFF5A86C2;
    private static final int COL_X_HOVER = 0xFFE68A8A;
    private static final int COL_Y_HOVER = 0xFF8CD195;
    private static final int COL_Z_HOVER = 0xFF83ADE6;
    private static final int COL_HOVER_PLANE = 0xFFCBD9ED;
    private static final int COL_PIVOT = 0xCCCFD8E6;
    private static final int COL_PIVOT_HOVER = 0xFFEAF0FA;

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

        // Subtle guide line when locked to a single axis during drag
        if (active == GizmoHandle.AXIS_X) {
            Gizmos.line(anchor.add(-64, 0, 0), anchor.add(64, 0, 0), 0x66C85C5C, 1.2f).setAlwaysOnTop();
        } else if (active == GizmoHandle.AXIS_Y) {
            Gizmos.line(anchor.add(0, -64, 0), anchor.add(0, 64, 0), 0x6663AD6E, 1.2f).setAlwaysOnTop();
        } else if (active == GizmoHandle.AXIS_Z) {
            Gizmos.line(anchor.add(0, 0, -64), anchor.add(0, 0, 64), 0x665A86C2, 1.2f).setAlwaysOnTop();
        }

        // Slender axis arrows
        int cx = highlight == GizmoHandle.AXIS_X ? COL_X_HOVER : COL_X;
        int cy = highlight == GizmoHandle.AXIS_Y ? COL_Y_HOVER : COL_Y;
        int cz = highlight == GizmoHandle.AXIS_Z ? COL_Z_HOVER : COL_Z;
        Gizmos.arrow(anchor, anchor.add(scale, 0, 0), cx, highlight == GizmoHandle.AXIS_X ? 3.2f : 2.2f).setAlwaysOnTop();
        Gizmos.arrow(anchor, anchor.add(0, scale, 0), cy, highlight == GizmoHandle.AXIS_Y ? 3.2f : 2.2f).setAlwaysOnTop();
        Gizmos.arrow(anchor, anchor.add(0, 0, scale), cz, highlight == GizmoHandle.AXIS_Z ? 3.2f : 2.2f).setAlwaysOnTop();

        // Axis labels
        Gizmos.billboardText("X", anchor.add(scale * 1.10, 0, 0), TextGizmo.Style.forColorAndCentered(cx)).setAlwaysOnTop();
        Gizmos.billboardText("Y", anchor.add(0, scale * 1.10, 0), TextGizmo.Style.forColorAndCentered(cy)).setAlwaysOnTop();
        Gizmos.billboardText("Z", anchor.add(0, 0, scale * 1.10), TextGizmo.Style.forColorAndCentered(cz)).setAlwaysOnTop();

        // Subtle plane quads (XY, XZ, YZ)
        double p0 = scale * 0.22;
        double p1 = scale * 0.46;
        drawPlaneHandle(anchor.add(p0, p0, 0), anchor.add(p1, p0, 0), anchor.add(p1, p1, 0), anchor.add(p0, p1, 0),
                highlight == GizmoHandle.PLANE_XY ? COL_Z_HOVER : (0x99 << 24) | (COL_Z & 0xFFFFFF),
                highlight == GizmoHandle.PLANE_XY ? 0x4A83ADE6 : 0x245A86C2);
        drawPlaneHandle(anchor.add(p0, 0, p0), anchor.add(p1, 0, p0), anchor.add(p1, 0, p1), anchor.add(p0, 0, p1),
                highlight == GizmoHandle.PLANE_XZ ? COL_Y_HOVER : (0x99 << 24) | (COL_Y & 0xFFFFFF),
                highlight == GizmoHandle.PLANE_XZ ? 0x4A8CD195 : 0x2463AD6E);
        drawPlaneHandle(anchor.add(0, p0, p0), anchor.add(0, p0, p1), anchor.add(0, p1, p1), anchor.add(0, p1, p0),
                highlight == GizmoHandle.PLANE_YZ ? COL_X_HOVER : (0x99 << 24) | (COL_X & 0xFFFFFF),
                highlight == GizmoHandle.PLANE_YZ ? 0x4AE68A8A : 0x24C85C5C);

        // Compact center free-plane pivot cube
        double cs = scale * 0.085;
        int centerStroke = highlight == GizmoHandle.CENTER ? COL_PIVOT_HOVER : COL_PIVOT;
        int centerFill = highlight == GizmoHandle.CENTER ? 0x88E8EEF7 : 0x48CFD8E6;
        Gizmos.cuboid(new AABB(anchor.x - cs, anchor.y - cs, anchor.z - cs, anchor.x + cs, anchor.y + cs, anchor.z + cs),
                GizmoStyle.strokeAndFill(centerStroke, 1.3f, centerFill)).setAlwaysOnTop();

        if (label != null && !label.isEmpty()) {
            Gizmos.billboardText(label, anchor.add(0, -scale * 0.22, 0),
                    TextGizmo.Style.forColorAndCentered(COL_HOVER_PLANE)).setAlwaysOnTop();
        }
    }

    private static void drawPlaneHandle(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int stroke, int fill) {
        Gizmos.rect(a, b, c, d, GizmoStyle.strokeAndFill(stroke, 1.0f, fill)).setAlwaysOnTop();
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
