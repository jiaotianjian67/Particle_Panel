// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.viewport;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Detached Axiom / Blender style editor camera used while {@link ViewportScreen} is open.
 * Uses frame-rate independent smoothing for 60-144+ FPS motion and safe initial offset
 * away from the player's head.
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
    private static double targetFocusX;
    private static double targetFocusY;
    private static double targetFocusZ;
    private static boolean focusSmoothing;
    private static double orbitDist = 36.0;
    private static double targetOrbitDist = 36.0;

    private static double velX;
    private static double velY;
    private static double velZ;
    private static long lastFrameNanos;

    private static boolean flyHeld;
    private static boolean keyW;
    private static boolean keyS;
    private static boolean keyA;
    private static boolean keyD;
    private static boolean keyUp;
    private static boolean keyDown;

    private static boolean savedHideGui;
    private static boolean hasSavedHideGui;
    private static boolean switchingScreens;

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

    public static void prepareScreenSwitch() {
        if (active) {
            switchingScreens = true;
        }
    }

    public static void activate(Minecraft client, Vec3 initialFocus) {
        if (switchingScreens && active) {
            switchingScreens = false;
            lastFrameNanos = System.nanoTime();
            if (client != null && client.options != null) {
                client.options.hideGui = true;
            }
            return;
        }
        switchingScreens = false;
        clearKeys();
        velX = 0;
        velY = 0;
        velZ = 0;
        focusSmoothing = false;
        lastFrameNanos = System.nanoTime();
        if (client == null || client.player == null) {
            active = false;
            return;
        }
        if (!hasSavedHideGui && client.options != null) {
            savedHideGui = client.options.hideGui;
            hasSavedHideGui = true;
        }
        Vec3 eye = client.player.getEyePosition();
        Vec3 lookDir = client.player.getLookAngle().normalize();
        Vec3 focusTarget;
        Vec3 dir;
        if (initialFocus != null && initialFocus.distanceTo(eye) >= 0.5) {
            focusTarget = initialFocus;
            dir = focusTarget.subtract(eye).normalize();
        } else {
            dir = lookDir;
            focusTarget = eye.add(dir.scale(24.0));
        }

        focusX = focusTarget.x;
        focusY = focusTarget.y;
        focusZ = focusTarget.z;
        targetFocusX = focusX;
        targetFocusY = focusY;
        targetFocusZ = focusZ;

        // Place camera safely behind and slightly above the player's eye so it never clips the player's head.
        double eyeToFocus = eye.distanceTo(focusTarget);
        Vec3 camPos = eyeToFocus < 10.0
                ? focusTarget.subtract(dir.scale(8.5)).add(0.0, 2.2, 0.0)
                : eye.subtract(dir.scale(5.0)).add(0.0, 2.2, 0.0);
        if (camPos.distanceTo(eye) < 4.0) {
            camPos = eye.subtract(dir.scale(5.0)).add(0.0, 2.2, 0.0);
        }

        x = camPos.x;
        y = camPos.y;
        z = camPos.z;
        lookAt(focusX, focusY, focusZ);
        orbitDist = Math.max(2.5, Math.min(220.0, camPos.distanceTo(focusTarget)));
        targetOrbitDist = orbitDist;
        active = true;
        if (client.options != null) {
            client.options.hideGui = true;
        }
    }

    public static void deactivate() {
        if (switchingScreens) {
            return;
        }
        active = false;
        focusSmoothing = false;
        velX = 0;
        velY = 0;
        velZ = 0;
        clearKeys();
        Minecraft client = Minecraft.getInstance();
        if (hasSavedHideGui && client != null && client.options != null) {
            client.options.hideGui = savedHideGui;
            hasSavedHideGui = false;
        }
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
        focusSmoothing = false;
        orbitDist = targetOrbitDist;
        yaw = wrapYaw(yaw + (float) (dx * 0.35));
        pitch = clampPitch(pitch + (float) (dy * 0.35));
        applyOrbitPosition();
    }

    /** Pans both camera and focus point in the view plane (Shift + middle mouse drag). */
    public static void pan(double dx, double dy) {
        if (!active) {
            return;
        }
        focusSmoothing = false;
        orbitDist = targetOrbitDist;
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
        targetFocusX = focusX;
        targetFocusY = focusY;
        targetFocusZ = focusZ;
    }

    /** Smoothly zooms toward/away from focus point (mouse wheel in viewport). */
    public static void zoom(double scrollY) {
        if (!active || Math.abs(scrollY) < 1e-6) {
            return;
        }
        targetOrbitDist = GizmoMath.clamp(targetOrbitDist * Math.pow(0.84, scrollY), 2.5, 220.0);
    }

    /** Rotates camera in place (right mouse drag). */
    public static void look(double dx, double dy) {
        if (!active) {
            return;
        }
        focusSmoothing = false;
        yaw = wrapYaw(yaw + (float) (dx * 0.25));
        pitch = clampPitch(pitch + (float) (dy * 0.25));
        Vec3 fwd = forward();
        focusX = x + fwd.x * orbitDist;
        focusY = y + fwd.y * orbitDist;
        focusZ = z + fwd.z * orbitDist;
        targetFocusX = focusX;
        targetFocusY = focusY;
        targetFocusZ = focusZ;
    }

    /** Smoothly glides focus onto {@code target} while preserving viewing angle. */
    public static void focusOn(Vec3 target) {
        if (!active || target == null) {
            return;
        }
        targetFocusX = target.x;
        targetFocusY = target.y;
        targetFocusZ = target.z;
        targetOrbitDist = GizmoMath.clamp(targetOrbitDist, 8.0, 42.0);
        focusSmoothing = true;
    }

    /** Per-render-frame smooth camera integration (60-144+ FPS fluid motion). */
    public static void updateRenderFrame(Minecraft client) {
        if (!active) {
            return;
        }
        long now = System.nanoTime();
        double dt = lastFrameNanos == 0L ? (1.0 / 60.0) : Math.max(0.0, Math.min(0.05, (now - lastFrameNanos) / 1_000_000_000.0));
        lastFrameNanos = now;

        long window = (client != null && client.getWindow() != null) ? client.getWindow().handle() : 0L;
        if (flyHeld && window != 0L && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) != GLFW.GLFW_PRESS) {
            setFlyHeld(false);
        }

        Vec3 fwd = forward();
        Vec3 rgt = right();
        double targetVx = 0.0;
        double targetVy = 0.0;
        double targetVz = 0.0;

        if (flyHeld) {
            boolean w = keyW || (window != 0L && GLFW.glfwGetKey(window, GLFW.GLFW_KEY_W) == GLFW.GLFW_PRESS);
            boolean s = keyS || (window != 0L && GLFW.glfwGetKey(window, GLFW.GLFW_KEY_S) == GLFW.GLFW_PRESS);
            boolean a = keyA || (window != 0L && GLFW.glfwGetKey(window, GLFW.GLFW_KEY_A) == GLFW.GLFW_PRESS);
            boolean d = keyD || (window != 0L && GLFW.glfwGetKey(window, GLFW.GLFW_KEY_D) == GLFW.GLFW_PRESS);
            boolean up = keyUp || (window != 0L && (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_SPACE) == GLFW.GLFW_PRESS
                    || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_E) == GLFW.GLFW_PRESS));
            boolean dn = keyDown || (window != 0L && (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                    || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_Q) == GLFW.GLFW_PRESS));
            boolean boost = window != 0L && GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS;
            double speed = boost ? 32.0 : 16.0;
            if (w) {
                targetVx += fwd.x * speed;
                targetVy += fwd.y * speed;
                targetVz += fwd.z * speed;
            }
            if (s) {
                targetVx -= fwd.x * speed;
                targetVy -= fwd.y * speed;
                targetVz -= fwd.z * speed;
            }
            if (d) {
                targetVx += rgt.x * speed;
                targetVz += rgt.z * speed;
            }
            if (a) {
                targetVx -= rgt.x * speed;
                targetVz -= rgt.z * speed;
            }
            if (up) {
                targetVy += speed;
            }
            if (dn) {
                targetVy -= speed;
            }
        }

        double velAlpha = 1.0 - Math.exp(-18.0 * dt);
        velX += (targetVx - velX) * velAlpha;
        velY += (targetVy - velY) * velAlpha;
        velZ += (targetVz - velZ) * velAlpha;

        if (Math.abs(velX) > 1e-4 || Math.abs(velY) > 1e-4 || Math.abs(velZ) > 1e-4) {
            focusSmoothing = false;
            x += velX * dt;
            y += velY * dt;
            z += velZ * dt;
            focusX = x + fwd.x * orbitDist;
            focusY = y + fwd.y * orbitDist;
            focusZ = z + fwd.z * orbitDist;
            targetFocusX = focusX;
            targetFocusY = focusY;
            targetFocusZ = focusZ;
            return;
        }

        double smoothAlpha = 1.0 - Math.exp(-16.0 * dt);
        boolean changed = false;
        if (Math.abs(targetOrbitDist - orbitDist) > 1e-3) {
            orbitDist += (targetOrbitDist - orbitDist) * smoothAlpha;
            changed = true;
        } else if (orbitDist != targetOrbitDist) {
            orbitDist = targetOrbitDist;
            changed = true;
        }

        if (focusSmoothing) {
            double dfx = targetFocusX - focusX;
            double dfy = targetFocusY - focusY;
            double dfz = targetFocusZ - focusZ;
            if (dfx * dfx + dfy * dfy + dfz * dfz > 1e-4) {
                focusX += dfx * smoothAlpha;
                focusY += dfy * smoothAlpha;
                focusZ += dfz * smoothAlpha;
                changed = true;
            } else {
                focusX = targetFocusX;
                focusY = targetFocusY;
                focusZ = targetFocusZ;
                focusSmoothing = false;
                changed = true;
            }
        }

        if (changed) {
            applyOrbitPosition();
        }
    }

    public static void tick(Minecraft client) {
        if (!active) {
            return;
        }
        if (client == null || client.level == null || (!(client.screen instanceof ViewportScreen) && !switchingScreens)) {
            deactivate();
            return;
        }
        if (client.options != null && !client.options.hideGui) {
            client.options.hideGui = true;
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
