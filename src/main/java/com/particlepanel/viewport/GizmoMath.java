// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.viewport;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * 3D projection, ray picking, snapping, and parabolic trajectory math shared by the
 * Axiom-style viewport gizmo controller and {@link com.particlepanel.panel.ShowRunner}.
 */
public final class GizmoMath {
    private GizmoMath() {
    }

    public record Ray(Vec3 origin, Vec3 dir) {
    }

    /**
     * Evaluates a subtle parabolic arc between {@code from} (launch) and {@code to} (burst).
     * Uses a quadratic Bezier curve with a small upward control offset proportional to horizontal distance.
     */
    public static double[] evalParabola(double[] from, double[] to, double t) {
        double u = Math.max(0.0, Math.min(1.0, t));
        double dx = to[0] - from[0];
        double dz = to[2] - from[2];
        double horiz = Math.hypot(dx, dz);
        double arc = clamp(horiz * 0.08, 0.35, 3.5);
        double midX = (from[0] + to[0]) * 0.5;
        double midY = (from[1] + to[1]) * 0.5 + arc;
        double midZ = (from[2] + to[2]) * 0.5;
        double inv = 1.0 - u;
        double w0 = inv * inv;
        double w1 = 2.0 * inv * u;
        double w2 = u * u;
        return new double[]{
                w0 * from[0] + w1 * midX + w2 * to[0],
                w0 * from[1] + w1 * midY + w2 * to[1],
                w0 * from[2] + w1 * midZ + w2 * to[2]
        };
    }

    /** Adaptive world-space gizmo arm length based on distance from the camera. */
    public static double gizmoScale(Camera camera, Vec3 anchor) {
        if (camera == null || anchor == null) {
            return 2.5;
        }
        double dist = camera.position().distanceTo(anchor);
        return clamp(dist * 0.14, 0.9, 14.0);
    }

    /** Snaps {@code value} to the nearest {@code step} increment. */
    public static double snap(double value, double step) {
        if (step <= 0.0) {
            return value;
        }
        return Math.round(value / step) * step;
    }

    /**
     * Projects a world coordinate into GUI screen coordinates {@code {sx, sy, ndcZ}},
     * or returns {@code null} if behind the camera.
     */
    public static double[] project(Camera camera, Vec3 worldPos, int guiW, int guiH) {
        if (camera == null || worldPos == null || guiW <= 0 || guiH <= 0) {
            return null;
        }
        Vec3 camPos = camera.position();
        Matrix4f vp = camera.getViewRotationProjectionMatrix(new Matrix4f());
        Vector4f clip = new Vector4f(
                (float) (worldPos.x - camPos.x),
                (float) (worldPos.y - camPos.y),
                (float) (worldPos.z - camPos.z),
                1.0f);
        vp.transform(clip);
        if (clip.w <= 0.001f) {
            return null;
        }
        float invW = 1.0f / clip.w;
        float ndcX = clip.x * invW;
        float ndcY = clip.y * invW;
        float ndcZ = clip.z * invW;
        double sx = (ndcX * 0.5 + 0.5) * guiW;
        double sy = (0.5 - ndcY * 0.5) * guiH;
        return new double[]{sx, sy, ndcZ};
    }

    /** Unprojects a GUI screen point into a world-space ray starting at the camera position. */
    public static Ray screenRay(Camera camera, double mx, double my, int guiW, int guiH) {
        if (camera == null || guiW <= 0 || guiH <= 0) {
            return null;
        }
        Matrix4f vp = camera.getViewRotationProjectionMatrix(new Matrix4f());
        Matrix4f inv = new Matrix4f();
        try {
            vp.invert(inv);
        } catch (RuntimeException e) {
            return null;
        }
        float ndcX = (float) ((mx / guiW) * 2.0 - 1.0);
        float ndcY = (float) (1.0 - (my / guiH) * 2.0);
        Vector4f p0 = new Vector4f(ndcX, ndcY, 0.1f, 1.0f);
        Vector4f p1 = new Vector4f(ndcX, ndcY, 0.9f, 1.0f);
        inv.transform(p0);
        inv.transform(p1);
        if (Math.abs(p0.w) < 1e-6f || Math.abs(p1.w) < 1e-6f) {
            return null;
        }
        Vec3 v0 = new Vec3(p0.x / p0.w, p0.y / p0.w, p0.z / p0.w);
        Vec3 v1 = new Vec3(p1.x / p1.w, p1.y / p1.w, p1.z / p1.w);
        Vec3 dir = v1.subtract(v0);
        if (dir.lengthSqr() < 1e-12) {
            return null;
        }
        dir = dir.normalize();
        var fwd = camera.forwardVector();
        if (dir.x * fwd.x() + dir.y * fwd.y() + dir.z * fwd.z() < 0.0) {
            dir = dir.scale(-1.0);
        }
        return new Ray(camera.position(), dir);
    }

    /**
     * Returns parameter {@code t} along {@code axisOrigin + t * axisDir} closest to {@code ray},
     * or {@code Double.NaN} if the ray is nearly parallel to the axis.
     */
    public static double closestAxisParam(Ray ray, Vec3 axisOrigin, Vec3 axisDir) {
        if (ray == null) {
            return Double.NaN;
        }
        Vec3 u = ray.dir();
        Vec3 v = axisDir.normalize();
        Vec3 w0 = ray.origin().subtract(axisOrigin);
        double a = u.dot(u);
        double b = u.dot(v);
        double c = v.dot(v);
        double d = u.dot(w0);
        double e = v.dot(w0);
        double denom = a * c - b * b;
        if (denom < 1e-5) {
            return Double.NaN;
        }
        return (a * e - b * d) / denom;
    }

    /** Intersects {@code ray} with a plane, or returns {@code null} if parallel or behind. */
    public static Vec3 intersectPlane(Ray ray, Vec3 planeOrigin, Vec3 planeNormal) {
        if (ray == null) {
            return null;
        }
        double denom = ray.dir().dot(planeNormal);
        if (Math.abs(denom) < 1e-5) {
            return null;
        }
        double t = planeOrigin.subtract(ray.origin()).dot(planeNormal) / denom;
        if (t < 0.0) {
            return null;
        }
        return ray.origin().add(ray.dir().scale(t));
    }

    /** Picks which handle of the translate gizmo is under screen coordinates {@code (mx, my)}. */
    public static GizmoHandle pickGizmoHandle(Camera camera, Vec3 anchor, double scale,
            double mx, double my, int guiW, int guiH) {
        double[] center = project(camera, anchor, guiW, guiH);
        if (center == null) {
            return GizmoHandle.NONE;
        }
        if (Math.hypot(mx - center[0], my - center[1]) <= 9.0) {
            return GizmoHandle.CENTER;
        }
        double pMin = scale * 0.24;
        double pMax = scale * 0.56;
        if (hitPlaneQuad(camera, mx, my, guiW, guiH,
                anchor.add(pMin, pMin, 0), anchor.add(pMax, pMin, 0),
                anchor.add(pMax, pMax, 0), anchor.add(pMin, pMax, 0))) {
            return GizmoHandle.PLANE_XY;
        }
        if (hitPlaneQuad(camera, mx, my, guiW, guiH,
                anchor.add(pMin, 0, pMin), anchor.add(pMax, 0, pMin),
                anchor.add(pMax, 0, pMax), anchor.add(pMin, 0, pMax))) {
            return GizmoHandle.PLANE_XZ;
        }
        if (hitPlaneQuad(camera, mx, my, guiW, guiH,
                anchor.add(0, pMin, pMin), anchor.add(0, pMin, pMax),
                anchor.add(0, pMax, pMax), anchor.add(0, pMax, pMin))) {
            return GizmoHandle.PLANE_YZ;
        }

        double[] px = project(camera, anchor.add(scale, 0, 0), guiW, guiH);
        double[] py = project(camera, anchor.add(0, scale, 0), guiW, guiH);
        double[] pz = project(camera, anchor.add(0, 0, scale), guiW, guiH);

        double bestDist = 10.0;
        GizmoHandle best = GizmoHandle.NONE;
        if (px != null) {
            double d = distPointToSegment2D(mx, my, center[0], center[1], px[0], px[1]);
            if (d < bestDist) {
                bestDist = d;
                best = GizmoHandle.AXIS_X;
            }
        }
        if (py != null) {
            double d = distPointToSegment2D(mx, my, center[0], center[1], py[0], py[1]);
            if (d < bestDist) {
                bestDist = d;
                best = GizmoHandle.AXIS_Y;
            }
        }
        if (pz != null) {
            double d = distPointToSegment2D(mx, my, center[0], center[1], pz[0], pz[1]);
            if (d < bestDist) {
                best = GizmoHandle.AXIS_Z;
            }
        }
        return best;
    }

    private static boolean hitPlaneQuad(Camera camera, double mx, double my, int guiW, int guiH,
            Vec3 w0, Vec3 w1, Vec3 w2, Vec3 w3) {
        double[] p0 = project(camera, w0, guiW, guiH);
        double[] p1 = project(camera, w1, guiW, guiH);
        double[] p2 = project(camera, w2, guiW, guiH);
        double[] p3 = project(camera, w3, guiW, guiH);
        if (p0 == null || p1 == null || p2 == null || p3 == null) {
            return false;
        }
        return pointInTriangle2D(mx, my, p0[0], p0[1], p1[0], p1[1], p2[0], p2[1])
                || pointInTriangle2D(mx, my, p0[0], p0[1], p2[0], p2[1], p3[0], p3[1]);
    }

    private static boolean pointInTriangle2D(double px, double py,
            double x1, double y1, double x2, double y2, double x3, double y3) {
        double d1 = cross2D(px - x1, py - y1, x2 - x1, y2 - y1);
        double d2 = cross2D(px - x2, py - y2, x3 - x2, y3 - y2);
        double d3 = cross2D(px - x3, py - y3, x1 - x3, y1 - y3);
        boolean hasNeg = (d1 < 0) || (d2 < 0) || (d3 < 0);
        boolean hasPos = (d1 > 0) || (d2 > 0) || (d3 > 0);
        return !(hasNeg && hasPos);
    }

    private static double cross2D(double ax, double ay, double bx, double by) {
        return ax * by - ay * bx;
    }

    public static double distPointToSegment2D(double px, double py,
            double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double lenSq = dx * dx + dy * dy;
        if (lenSq < 1e-6) {
            return Math.hypot(px - x1, py - y1);
        }
        double t = clamp(((px - x1) * dx + (py - y1) * dy) / lenSq, 0.0, 1.0);
        return Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
    }

    public static double clamp(double value, double min, double max) {
        return value < min ? min : (value > max ? max : value);
    }
}
