// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.viewport;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Detached Axiom / Blender style editor camera used while {@link ViewportScreen} is open.
 */
public final class EditorCamera {
    private static boolean active;
    private static double x;
    private static double y;
    private static double z;
    private static float yaw;
    private static float pitch;
    private static double focusX;
    private static double focusY;
    private static double focusZ;
    private static double orbitDist = 36.0;

    private static boolean flyHeld;
    private static boolean keyW;
    private static boolean keyS;
    private static boolean keyA;
    private static boolean keyD;
    private static boolean keyUp;
    private static boolean keyDown;

    private EditorCamera() {
    }

    public static boolean isActive() {
        return active;
    }

    public static double x() {
        return x;
    }

    public static double y() {
        return y;
    }

    public static double z() {
        return z;
    }

    public static float yaw() {
        return yaw;
    }

    public static float pitch() {
        return pitch;
    }

    public static Vec3 position() {
        return new Vec3(x, y, z);
    }

    public static Vec3 focus() {
        return new Vec3(focusX, focusY, focusZ);
    }

    public static void activate(Minecraft client, Vec3 initialFocus) {
        clearKeys();
        if (client == null || client.player == null) {
            active = false;
            return;
        }
        Vec3 eye = client.player.getEyePosition();
        x = eye.x;
        y = eye.y;
        z = eye.z;
        yaw = client.player.getYRot();
        pitch = clampPitch(client.player.getXRot());
        if (initialFocus != null) {
            focusX = initialFocus.x;
            focusY = initialFocus.y;
            focusZ = initialFocus.z;
            double dx = focusX - x;
            double dy = focusY - y;
            double dz = focusZ - z;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist >= 1.5) {
                orbitDist = Math.min(220.0, dist);
                lookAt(focusX, focusY, focusZ);
            } else {
                orbitDist = 24.0;
                Vec3 fwd = forward();
                focusX = x + fwd.x * orbitDist;
                focusY = y + fwd.y * orbitDist;
                focusZ = z + fwd.z * orbitDist;
            }
        } else {
            orbitDist = 30.0;
            Vec3 fwd = forward();
            focusX = x + fwd.x * orbitDist;
            focusY = y + fwd.y * orbitDist;
            focusZ = z + fwd.z * orbitDist;
        }
        active = true;
    }

    public static void deactivate() {
        active = false;
        clearKeys();
    }

    public static void clearKeys() {
        flyHeld = false;
        keyW = false;
        keyS = false;
        keyA = false;
        keyD = false;
        keyUp = false;
        keyDown = false;
    }

    public static void setFlyHeld(boolean held) {
        flyHeld = held;
        if (!held) {
            keyW = false;
            keyS = false;
            keyA = false;
            keyD = false;
            keyUp = false;
            keyDown = false;
        }
    }

    public static boolean isFlyHeld() {
        return flyHeld;
    }

    public static void handleFlyKey(int key, boolean down) {
        switch (key) {
            case GLFW.GLFW_KEY_W -> keyW = down;
            case GLFW.GLFW_KEY_S -> keyS = down;
            case GLFW.GLFW_KEY_A -> keyA = down;
            case GLFW.GLFW_KEY_D -> keyD = down;
            case GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_E -> keyUp = down;
            case GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_Q -> keyDown = down;
            default -> {
            }
        }
    }

    /** Orbits around the current focus point (middle mouse drag). */
    public static void orbit(double dx, double dy) {
        if (!active) {
            return;
        }
        yaw = wrapYaw(yaw + (float) (dx * 0.35));
        pitch = clampPitch(pitch + (float) (dy * 0.35));
        applyOrbitPosition();
    }

    /** Pans both camera and focus point in the view plane (Shift + middle mouse drag). */
    public static void pan(double dx, double dy) {
        if (!active) {
            return;
        }
        Vec3 fwd = forward();
        Vec3 rgt = right();
        Vec3 up = rgt.cross(fwd).normalize();
        double speed = Math.max(0.025, orbitDist * 0.0022);
        Vec3 delta = rgt.scale(-dx * speed).add(up.scale(dy * speed));
        x += delta.x;
        y += delta.y;
        z += delta.z;
        focusX += delta.x;
        focusY += delta.y;
        focusZ += delta.z;
    }

    /** Zooms toward/away from focus point (mouse wheel in viewport). */
    public static void zoom(double scrollY) {
        if (!active || Math.abs(scrollY) < 1e-6) {
            return;
        }
        orbitDist = GizmoMath.clamp(orbitDist * Math.pow(0.86, scrollY), 2.5, 220.0);
        applyOrbitPosition();
    }

    /** Rotates camera in place (right mouse drag). */
    public static void look(double dx, double dy) {
        if (!active) {
            return;
        }
        yaw = wrapYaw(yaw + (float) (dx * 0.25));
        pitch = clampPitch(pitch + (float) (dy * 0.25));
        Vec3 fwd = forward();
        focusX = x + fwd.x * orbitDist;
        focusY = y + fwd.y * orbitDist;
        focusZ = z + fwd.z * orbitDist;
    }

    /** Moves focus smoothly onto {@code target} while preserving viewing angle. */
    public static void focusOn(Vec3 target) {
        if (!active || target == null) {
            return;
        }
        focusX = target.x;
        focusY = target.y;
        focusZ = target.z;
        orbitDist = GizmoMath.clamp(orbitDist, 8.0, 42.0);
        applyOrbitPosition();
    }

    public static void tick(Minecraft client) {
        if (!active) {
            return;
        }
        if (client == null || client.level == null || !(client.screen instanceof ViewportScreen)) {
            deactivate();
            return;
        }
        if (!flyHeld) {
            return;
        }
        double speed = 0.65;
        Vec3 fwd = forward();
        Vec3 rgt = right();
        double mx = 0;
        double my = 0;
        double mz = 0;
        if (keyW) {
            mx += fwd.x * speed;
            my += fwd.y * speed;
            mz += fwd.z * speed;
        }
        if (keyS) {
            mx -= fwd.x * speed;
            my -= fwd.y * speed;
            mz -= fwd.z * speed;
        }
        if (keyD) {
            mx += rgt.x * speed;
            mz += rgt.z * speed;
        }
        if (keyA) {
            mx -= rgt.x * speed;
            mz -= rgt.z * speed;
        }
        if (keyUp) {
            my += speed;
        }
        if (keyDown) {
            my -= speed;
        }
        if (mx != 0 || my != 0 || mz != 0) {
            x += mx;
            y += my;
            z += mz;
            focusX = x + fwd.x * orbitDist;
            focusY = y + fwd.y * orbitDist;
            focusZ = z + fwd.z * orbitDist;
        }
    }

    public static Vec3 forward() {
        double yr = Math.toRadians(yaw);
        double pr = Math.toRadians(pitch);
        double cp = Math.cos(pr);
        return new Vec3(-Math.sin(yr) * cp, -Math.sin(pr), Math.cos(yr) * cp).normalize();
    }

    public static Vec3 right() {
        double yr = Math.toRadians(yaw);
        return new Vec3(-Math.cos(yr), 0.0, -Math.sin(yr)).normalize();
    }

    private static void lookAt(double tx, double ty, double tz) {
        double dx = tx - x;
        double dy = ty - y;
        double dz = tz - z;
        double horiz = Math.hypot(dx, dz);
        yaw = wrapYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
        pitch = clampPitch((float) Math.toDegrees(-Math.atan2(dy, Math.max(1e-6, horiz))));
    }

    private static void applyOrbitPosition() {
        Vec3 fwd = forward();
        x = focusX - fwd.x * orbitDist;
        y = focusY - fwd.y * orbitDist;
        z = focusZ - fwd.z * orbitDist;
    }

    private static float clampPitch(float p) {
        return Math.max(-89.5f, Math.min(89.5f, p));
    }

    private static float wrapYaw(float yRot) {
        float r = yRot % 360.0f;
        return r > 180.0f ? r - 360.0f : (r < -180.0f ? r + 360.0f : r);
    }
}
