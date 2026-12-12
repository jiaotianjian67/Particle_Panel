// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.viewport;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmo;
import net.minecraft.gizmos.GizmoPrimitives;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.util.ARGB;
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

    public static void drawTranslateGizmo(Camera camera, Vec3 anchor, double scale, GizmoHandle hovered, GizmoHandle active, String label) {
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

        // Slender axis shafts + compact solid 3D cone arrowheads
        int cx = highlight == GizmoHandle.AXIS_X ? COL_X_HOVER : COL_X;
        int cy = highlight == GizmoHandle.AXIS_Y ? COL_Y_HOVER : COL_Y;
        int cz = highlight == GizmoHandle.AXIS_Z ? COL_Z_HOVER : COL_Z;
        drawAxisArrow(anchor, new Vec3(1, 0, 0), scale, cx, highlight == GizmoHandle.AXIS_X);
        drawAxisArrow(anchor, new Vec3(0, 1, 0), scale, cy, highlight == GizmoHandle.AXIS_Y);
        drawAxisArrow(anchor, new Vec3(0, 0, 1), scale, cz, highlight == GizmoHandle.AXIS_Z);

        // Axis labels with screen-constant scale across zoom levels
        Vec3 pxPos = anchor.add(scale * 1.12, 0, 0);
        Vec3 pyPos = anchor.add(0, scale * 1.12, 0);
        Vec3 pzPos = anchor.add(0, 0, scale * 1.12);
        Gizmos.billboardText("X", pxPos,
                TextGizmo.Style.forColorAndCentered(cx).withScale(screenConstantTextScale(camera, pxPos, 0.045f, 0.14f, 4.5f))).setAlwaysOnTop();
        Gizmos.billboardText("Y", pyPos,
                TextGizmo.Style.forColorAndCentered(cy).withScale(screenConstantTextScale(camera, pyPos, 0.045f, 0.14f, 4.5f))).setAlwaysOnTop();
        Gizmos.billboardText("Z", pzPos,
                TextGizmo.Style.forColorAndCentered(cz).withScale(screenConstantTextScale(camera, pzPos, 0.045f, 0.14f, 4.5f))).setAlwaysOnTop();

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
            Vec3 lblPos = anchor.add(0, -scale * 0.24, 0);
            Gizmos.billboardText(label, lblPos,
                    TextGizmo.Style.forColorAndCentered(COL_HOVER_PLANE).withScale(screenConstantTextScale(camera, lblPos, 0.036f, 0.12f, 3.8f))).setAlwaysOnTop();
        }
    }

    private static void drawAxisArrow(Vec3 anchor, Vec3 dir, double len, int color, boolean highlighted) {
        double headStartFrac = 0.83;
        Vec3 shaftEnd = anchor.add(dir.scale(len * (headStartFrac + 0.015)));
        Gizmos.line(anchor, shaftEnd, color, highlighted ? 3.0f : 2.1f).setAlwaysOnTop();

        Vec3 base = anchor.add(dir.scale(len * headStartFrac));
        Vec3 tip = anchor.add(dir.scale(len));
        double radius = len * (highlighted ? 0.052 : 0.040);
        Vec3 ref = Math.abs(dir.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = dir.cross(ref).normalize();
        Vec3 v = dir.cross(u).normalize();

        final int sides = 10;
        Vec3[] sideVerts = new Vec3[sides + 2];
        Vec3[] sideRev = new Vec3[sides + 2];
        Vec3[] capVerts = new Vec3[sides + 2];
        Vec3[] capRev = new Vec3[sides + 2];
        sideVerts[0] = tip;
        sideRev[0] = tip;
        capVerts[0] = base;
        capRev[0] = base;
        for (int i = 0; i <= sides; i++) {
            double ang = (Math.PI * 2.0 * i) / sides;
            Vec3 ringPt = base.add(u.scale(Math.cos(ang) * radius)).add(v.scale(Math.sin(ang) * radius));
            sideVerts[i + 1] = ringPt;
            sideRev[sides + 1 - i] = ringPt;
            capVerts[i + 1] = ringPt;
            capRev[sides + 1 - i] = ringPt;
        }
        int baseColor = multiplyRgb(color, 0.78);
        Gizmos.addGizmo((primitives, alpha) -> {
            int coneArgb = scaleAlpha(color, alpha);
            int capArgb = scaleAlpha(baseColor, alpha);
            primitives.addTriangleFan(sideVerts, coneArgb);
            primitives.addTriangleFan(sideRev, coneArgb);
            primitives.addTriangleFan(capVerts, capArgb);
            primitives.addTriangleFan(capRev, capArgb);
        }).setAlwaysOnTop();
    }

    private static float screenConstantTextScale(Camera camera, Vec3 pos, float factor, float minScale, float maxScale) {
        double dist = camera == null ? 14.0 : Math.max(1.2, camera.position().distanceTo(pos));
        return (float) GizmoMath.clamp(dist * factor, minScale, maxScale);
    }

    private static int scaleAlpha(int argb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(((argb >>> 24) & 0xFF) * alpha)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    private static int multiplyRgb(int argb, double factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = (int) Math.round(((argb >> 16) & 0xFF) * factor);
        int g = (int) Math.round(((argb >> 8) & 0xFF) * factor);
        int b = (int) Math.round((argb & 0xFF) * factor);
        return (a << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    private static void drawPlaneHandle(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int stroke, int fill) {
        Gizmos.rect(a, b, c, d, GizmoStyle.strokeAndFill(stroke, 1.0f, fill)).setAlwaysOnTop();
    }

    /** Reuse world-space vertices while the camera moves. Either endpoint can change independently. */
    public static final class Trajectory {
        private static final int SEGMENTS = 18;
        private TrajectoryGizmo geometry;

        public void draw(double[] from, double[] to, int argb, float width) {
            Vec3[] points = geometry == null ? null : geometry.points();
            if (points == null || !matches(points[0], from) || !matches(points[SEGMENTS], to)) {
                points = new Vec3[SEGMENTS + 1];
                for (int i = 0; i <= SEGMENTS; i++) {
                    double[] p = GizmoMath.evalParabola(from, to, i / (double) SEGMENTS);
                    points[i] = new Vec3(p[0], p[1], p[2]);
                }
                geometry = new TrajectoryGizmo(points, argb, width);
            } else if (geometry.argb() != argb || geometry.width() != width) {
                geometry = new TrajectoryGizmo(points, argb, width);
            }
            Gizmos.addGizmo(geometry).setAlwaysOnTop();
        }

        private record TrajectoryGizmo(Vec3[] points, int argb, float width) implements Gizmo {
            @Override
            public void emit(GizmoPrimitives primitives, float alpha) {
                int fadedColor = ARGB.multiplyAlpha(argb, alpha);
                for (int i = 1; i < points.length; i++) {
                    primitives.addLine(points[i - 1], points[i], fadedColor, width);
                }
            }
        }

        private static boolean matches(Vec3 v, double[] point) {
            return v != null && v.x == point[0] && v.y == point[1] && v.z == point[2];
        }
    }

    public static void drawMarker(Camera camera, Vec3 pos, double halfSize, int strokeArgb, int fillArgb, String label, boolean alwaysOnTop) {
        GizmoProperties props = Gizmos.cuboid(
                new AABB(pos.x - halfSize, pos.y - halfSize, pos.z - halfSize,
                        pos.x + halfSize, pos.y + halfSize, pos.z + halfSize),
                GizmoStyle.strokeAndFill(strokeArgb, 2.0f, fillArgb));
        if (alwaysOnTop) {
            props.setAlwaysOnTop();
        }
        if (label != null && !label.isEmpty()) {
            double dist = camera == null ? 14.0 : Math.max(1.2, camera.position().distanceTo(pos));
            Vec3 lblPos = pos.add(0, halfSize + Math.max(0.28, dist * 0.032), 0);
            GizmoProperties tp = Gizmos.billboardText(label, lblPos,
                    TextGizmo.Style.forColorAndCentered(strokeArgb).withScale(screenConstantTextScale(camera, lblPos, 0.036f, 0.12f, 3.8f)));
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
