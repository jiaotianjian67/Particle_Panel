// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.viewport;

import com.particlepanel.ui.Ui;
import com.particlepanel.ui.UiThemeConfig;
import com.particlepanel.ui.UiThemePreset;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Unified Axiom / Blender style viewport interaction controller shared by {@code FireworkScreen}
 * and {@code PanelScreen}. Handles gizmo hover/drag, modal {@code G} grab + axis locking,
 * camera Orbit / Pan / Zoom / Fly, {@code F} focus and {@code Tab} panel collapse.
 */
public final class ViewportController {
    public interface TargetAdapter {
        Vec3 gizmoAnchor();

        void beginDrag(boolean altHeld);

        void applyDragDelta(double dx, double dy, double dz, boolean altHeld, boolean snap);

        void cancelDrag();

        void endDrag();

        boolean pickWorldObject(Camera camera, double mx, double my, int guiW, int guiH);

        Vec3 focusTarget();
    }

    private ViewportScreen screen;
    private TargetAdapter adapter;

    private GizmoHandle hovered = GizmoHandle.NONE;
    private GizmoHandle activeHandle = GizmoHandle.NONE;
    private boolean draggingGizmo;
    private boolean modalGrab;
    private boolean draggingCamOrbit;
    private boolean draggingCamPan;
    private boolean draggingCamLook;

    private Vec3 dragAnchorStart = Vec3.ZERO;
    private double dragAxisStartParam;
    private Vec3 dragPlaneStartHit;
    private Vec3 dragPlaneNormal;
    private double lastDx;
    private double lastDy;
    private double lastDz;
    private double lastMouseX;
    private double lastMouseY;
    private int lastGuiW;
    private int lastGuiH;

    private boolean panelsHidden;

    public ViewportController(ViewportScreen screen, TargetAdapter adapter) {
        this.screen = screen;
        this.adapter = adapter;
    }

    /** Rebinds this single shared viewport controller to another parallel workspace screen cleanly. */
    public void rebind(ViewportScreen screen, TargetAdapter adapter) {
        this.screen = screen;
        this.adapter = adapter;
        this.hovered = GizmoHandle.NONE;
        this.activeHandle = GizmoHandle.NONE;
        this.draggingGizmo = false;
        this.modalGrab = false;
        this.draggingCamOrbit = false;
        this.draggingCamPan = false;
        this.draggingCamLook = false;
    }

    public boolean panelsHidden() {
        return this.panelsHidden;
    }

    public void setPanelsHidden(boolean hidden) {
        this.panelsHidden = hidden;
    }

    public void togglePanelsHidden() {
        this.panelsHidden = !this.panelsHidden;
    }

    public GizmoHandle hoveredHandle() {
        return this.hovered;
    }

    public GizmoHandle activeHandle() {
        return this.activeHandle;
    }

    public boolean isInteracting() {
        return this.draggingGizmo || this.modalGrab || this.draggingCamOrbit || this.draggingCamPan || this.draggingCamLook;
    }

    public boolean inViewport(double mx, double my) {
        int[] r = this.screen.viewportRect();
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    public void updateFrame(Minecraft client, double mx, double my, int guiW, int guiH) {
        this.lastMouseX = mx;
        this.lastMouseY = my;
        this.lastGuiW = guiW;
        this.lastGuiH = guiH;
        if (this.modalGrab && client != null && client.gameRenderer != null) {
            updateDrag(client.gameRenderer.getMainCamera(), mx, my, guiW, guiH, isAltDown(client), isCtrlDown(client));
            return;
        }
        if (this.draggingGizmo || this.screen.hasModalDialog() || !inViewport(mx, my)) {
            if (!this.draggingGizmo) {
                this.hovered = GizmoHandle.NONE;
            }
            return;
        }
        Vec3 anchor = this.adapter.gizmoAnchor();
        if (anchor == null || client == null || client.gameRenderer == null) {
            this.hovered = GizmoHandle.NONE;
            return;
        }
        Camera cam = client.gameRenderer.getMainCamera();
        double scale = GizmoMath.gizmoScale(cam, anchor);
        this.hovered = GizmoMath.pickGizmoHandle(cam, anchor, scale, mx, my, guiW, guiH);
    }

    public boolean mouseClicked(Minecraft client, MouseButtonEvent event, int guiW, int guiH) {
        if (this.screen.hasModalDialog()) {
            return false;
        }
        double mx = event.x();
        double my = event.y();
        int btn = event.button();
        if (this.modalGrab) {
            if (btn == 0) {
                finishModalGrab(true);
                return true;
            }
            if (btn == 1) {
                finishModalGrab(false);
                return true;
            }
        }
        if (!inViewport(mx, my)) {
            return false;
        }
        if (btn == 2) {
            if (isShiftDown(client)) {
                this.draggingCamPan = true;
            } else {
                this.draggingCamOrbit = true;
            }
            return true;
        }
        if (btn == 1) {
            this.draggingCamLook = true;
            EditorCamera.setFlyHeld(true);
            return true;
        }
        if (btn == 0) {
            Camera cam = client.gameRenderer.getMainCamera();
            Vec3 anchor = this.adapter.gizmoAnchor();
            if (anchor != null) {
                double scale = GizmoMath.gizmoScale(cam, anchor);
                GizmoHandle hit = GizmoMath.pickGizmoHandle(cam, anchor, scale, mx, my, guiW, guiH);
                if (hit != GizmoHandle.NONE) {
                    beginGizmoDrag(cam, anchor, hit, mx, my, guiW, guiH, isAltDown(client));
                    return true;
                }
            }
            this.adapter.pickWorldObject(cam, mx, my, guiW, guiH);
            return true;
        }
        return false;
    }

    public boolean mouseDragged(Minecraft client, MouseButtonEvent event, double dx, double dy, int guiW, int guiH) {
        if (this.draggingCamOrbit) {
            EditorCamera.orbit(dx, dy);
            return true;
        }
        if (this.draggingCamPan) {
            EditorCamera.pan(dx, dy);
            return true;
        }
        if (this.draggingCamLook) {
            EditorCamera.look(dx, dy);
            return true;
        }
        if (this.draggingGizmo && event.button() == 0) {
            Camera cam = client.gameRenderer.getMainCamera();
            updateDrag(cam, event.x(), event.y(), guiW, guiH, isAltDown(client), isCtrlDown(client));
            return true;
        }
        return false;
    }

    public boolean mouseReleased(MouseButtonEvent event) {
        int btn = event.button();
        if (btn == 2 && (this.draggingCamOrbit || this.draggingCamPan)) {
            this.draggingCamOrbit = false;
            this.draggingCamPan = false;
            return true;
        }
        if (btn == 1 && this.draggingCamLook) {
            this.draggingCamLook = false;
            EditorCamera.setFlyHeld(false);
            return true;
        }
        if (btn == 0 && this.draggingGizmo) {
            this.draggingGizmo = false;
            this.activeHandle = GizmoHandle.NONE;
            this.adapter.endDrag();
            return true;
        }
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double scrollY) {
        if (this.screen.hasModalDialog() || !inViewport(mx, my)) {
            return false;
        }
        EditorCamera.zoom(scrollY);
        return true;
    }

    public boolean keyPressed(Minecraft client, KeyEvent event, int guiW, int guiH) {
        if (this.screen.hasModalDialog() || this.screen.isTextEditing()) {
            return false;
        }
        int key = event.key();
        if (this.draggingCamLook) {
            EditorCamera.handleFlyKey(key, true);
            if (key == GLFW.GLFW_KEY_W || key == GLFW.GLFW_KEY_S || key == GLFW.GLFW_KEY_A
                    || key == GLFW.GLFW_KEY_D || key == GLFW.GLFW_KEY_SPACE
                    || key == GLFW.GLFW_KEY_LEFT_SHIFT || key == GLFW.GLFW_KEY_E || key == GLFW.GLFW_KEY_Q) {
                return true;
            }
        }
        if (this.modalGrab) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                finishModalGrab(false);
                return true;
            }
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                finishModalGrab(true);
                return true;
            }
            boolean shift = (event.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
            GizmoHandle newHandle = switch (key) {
                case GLFW.GLFW_KEY_X -> shift ? GizmoHandle.PLANE_YZ : GizmoHandle.AXIS_X;
                case GLFW.GLFW_KEY_Y -> shift ? GizmoHandle.PLANE_XZ : GizmoHandle.AXIS_Y;
                case GLFW.GLFW_KEY_Z -> shift ? GizmoHandle.PLANE_XY : GizmoHandle.AXIS_Z;
                default -> null;
            };
            if (newHandle != null) {
                Camera cam = client.gameRenderer.getMainCamera();
                switchModalHandle(cam, newHandle);
                return true;
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_TAB) {
            togglePanelsHidden();
            return true;
        }
        if (key == GLFW.GLFW_KEY_F && (event.modifiers() & GLFW.GLFW_MOD_CONTROL) == 0) {
            Vec3 target = this.adapter.focusTarget();
            if (target != null) {
                EditorCamera.focusOn(target);
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_G && (event.modifiers() & GLFW.GLFW_MOD_CONTROL) == 0) {
            Vec3 anchor = this.adapter.gizmoAnchor();
            if (anchor != null && client != null && client.gameRenderer != null) {
                beginModalGrab(client.gameRenderer.getMainCamera(), anchor, guiW, guiH, isAltDown(client));
                return true;
            }
        }
        return false;
    }

    public boolean keyReleased(KeyEvent event) {
        if (this.draggingCamLook) {
            EditorCamera.handleFlyKey(event.key(), false);
        }
        return false;
    }

    private void beginModalGrab(Camera cam, Vec3 anchor, int guiW, int guiH, boolean altHeld) {
        this.modalGrab = true;
        beginGizmoDrag(cam, anchor, GizmoHandle.CENTER, this.lastMouseX, this.lastMouseY, guiW, guiH, altHeld);
        this.draggingGizmo = false;
    }

    private void finishModalGrab(boolean commit) {
        this.modalGrab = false;
        this.activeHandle = GizmoHandle.NONE;
        if (commit) {
            this.adapter.endDrag();
        } else {
            this.adapter.cancelDrag();
        }
        this.lastDx = 0;
        this.lastDy = 0;
        this.lastDz = 0;
    }

    private void switchModalHandle(Camera cam, GizmoHandle newHandle) {
        this.adapter.cancelDrag();
        Vec3 anchor = this.adapter.gizmoAnchor();
        if (anchor == null) {
            return;
        }
        this.activeHandle = newHandle;
        this.dragAnchorStart = anchor;
        this.lastDx = 0;
        this.lastDy = 0;
        this.lastDz = 0;
        initHandleStart(cam, anchor, newHandle, this.lastMouseX, this.lastMouseY, this.lastGuiW, this.lastGuiH);
    }

    private void beginGizmoDrag(Camera cam, Vec3 anchor, GizmoHandle handle,
            double mx, double my, int guiW, int guiH, boolean altHeld) {
        this.draggingGizmo = true;
        this.activeHandle = handle;
        this.dragAnchorStart = anchor;
        this.lastDx = 0;
        this.lastDy = 0;
        this.lastDz = 0;
        this.adapter.beginDrag(altHeld);
        initHandleStart(cam, anchor, handle, mx, my, guiW, guiH);
    }

    private void initHandleStart(Camera cam, Vec3 anchor, GizmoHandle handle,
            double mx, double my, int guiW, int guiH) {
        GizmoMath.Ray ray = GizmoMath.screenRay(cam, mx, my, guiW, guiH);
        switch (handle) {
            case AXIS_X, AXIS_Y, AXIS_Z -> {
                Vec3 dir = axisDir(handle);
                double p = GizmoMath.closestAxisParam(ray, anchor, dir);
                this.dragAxisStartParam = Double.isFinite(p) ? p : 0.0;
                this.dragPlaneNormal = null;
                this.dragPlaneStartHit = null;
            }
            case PLANE_XY, PLANE_XZ, PLANE_YZ, CENTER -> {
                Vec3 n = planeNormal(cam, handle);
                this.dragPlaneNormal = n;
                this.dragPlaneStartHit = GizmoMath.intersectPlane(ray, anchor, n);
                if (this.dragPlaneStartHit == null) {
                    this.dragPlaneStartHit = anchor;
                }
            }
            default -> {
            }
        }
    }

    private void updateDrag(Camera cam, double mx, double my, int guiW, int guiH, boolean altHeld, boolean snap) {
        GizmoMath.Ray ray = GizmoMath.screenRay(cam, mx, my, guiW, guiH);
        if (ray == null) {
            return;
        }
        double dx = 0;
        double dy = 0;
        double dz = 0;
        switch (this.activeHandle) {
            case AXIS_X, AXIS_Y, AXIS_Z -> {
                Vec3 dir = axisDir(this.activeHandle);
                double p = GizmoMath.closestAxisParam(ray, this.dragAnchorStart, dir);
                if (!Double.isFinite(p)) {
                    return;
                }
                double delta = p - this.dragAxisStartParam;
                dx = dir.x * delta;
                dy = dir.y * delta;
                dz = dir.z * delta;
            }
            case PLANE_XY, PLANE_XZ, PLANE_YZ, CENTER -> {
                if (this.dragPlaneNormal == null || this.dragPlaneStartHit == null) {
                    return;
                }
                Vec3 hit = GizmoMath.intersectPlane(ray, this.dragAnchorStart, this.dragPlaneNormal);
                if (hit == null) {
                    return;
                }
                Vec3 diff = hit.subtract(this.dragPlaneStartHit);
                dx = diff.x;
                dy = diff.y;
                dz = diff.z;
            }
            default -> {
                return;
            }
        }
        if (snap) {
            dx = GizmoMath.snap(dx, 0.5);
            dy = GizmoMath.snap(dy, 0.5);
            dz = GizmoMath.snap(dz, 0.5);
        }
        this.lastDx = dx;
        this.lastDy = dy;
        this.lastDz = dz;
        this.adapter.applyDragDelta(dx, dy, dz, altHeld, snap);
    }

    private static Vec3 axisDir(GizmoHandle h) {
        return switch (h) {
            case AXIS_X -> new Vec3(1, 0, 0);
            case AXIS_Y -> new Vec3(0, 1, 0);
            case AXIS_Z -> new Vec3(0, 0, 1);
            default -> new Vec3(0, 1, 0);
        };
    }

    private static Vec3 planeNormal(Camera cam, GizmoHandle h) {
        return switch (h) {
            case PLANE_XY -> new Vec3(0, 0, 1);
            case PLANE_XZ -> new Vec3(0, 1, 0);
            case PLANE_YZ -> new Vec3(1, 0, 0);
            case CENTER -> {
                var fwd = cam.forwardVector();
                yield new Vec3(fwd.x(), fwd.y(), fwd.z()).normalize();
            }
            default -> new Vec3(0, 1, 0);
        };
    }

    public void drawOverlayHud(GuiGraphicsExtractor g, Font font, Minecraft client, String targetModeLabel) {
        int[] vp = this.screen.viewportRect();
        if (vp[2] < 80 || vp[3] < 40) {
            return;
        }
        UiThemeConfig cfg = UiThemeConfig.get();
        if (this.draggingGizmo || this.modalGrab) {
            String axisTag = switch (this.activeHandle) {
                case AXIS_X -> "X";
                case AXIS_Y -> "Y";
                case AXIS_Z -> "Z";
                case PLANE_XY -> "XY";
                case PLANE_XZ -> "XZ";
                case PLANE_YZ -> "YZ";
                default -> "自由平面";
            };
            String snapTag = isCtrlDown(client) ? " [吸附0.5]" : "";
            String altTag = isAltDown(client) ? " [Alt单点]" : "";
            String txt = (this.modalGrab ? "抓起 " : "拖拽 ") + axisTag + snapTag + altTag
                    + "  Δ(" + Ui.fmt(this.lastDx, 2) + ", " + Ui.fmt(this.lastDy, 2) + ", " + Ui.fmt(this.lastDz, 2) + ")";
            int tw = Ui.textWidth(font, txt) + 10;
            int tx = vp[0] + (vp[2] - tw) / 2;
            int ty = vp[1] + 5;
            Ui.roundedFrame(g, tx, ty, tw, 13, Math.min(3, cfg.radius()), cfg.panelBgElevated(), cfg.accent());
            Ui.text(g, font, txt, tx + 5, ty + 2, 0xFFFFFFFF);
        }
        boolean showStatus = cfg.active() != UiThemePreset.AXIOM || cfg.current().axiomStatusBar;
        if (!showStatus) {
            return;
        }
        String hint = targetModeLabel + "  |  中键旋转 · Shift+中键平移 · 滚轮缩放 · 右键+WASD飞 · G抓起 · F聚焦 · Tab隐UI";
        String fitted = Ui.fit(font, hint, Math.max(40, vp[2] - 10));
        int sy = vp[1] + vp[3] - 12;
        g.fill(vp[0], sy, vp[0] + vp[2], sy + 12, cfg.statusBarBg());
        g.fill(vp[0], sy, vp[0] + vp[2], sy + 1, cfg.border());
        int textColor = (cfg.active() == UiThemePreset.VSCODE && cfg.current().vscodeTintedStatusBar)
                || cfg.active() == UiThemePreset.VS
                ? 0xFFF2F6FF : cfg.textDim();
        Ui.text(g, font, fitted, vp[0] + 6, sy + 2, textColor);
    }

    public static boolean isAltDown(Minecraft client) {
        if (client == null || client.getWindow() == null) {
            return false;
        }
        long handle = client.getWindow().handle();
        return GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_LEFT_ALT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_ALT) == GLFW.GLFW_PRESS;
    }

    public static boolean isCtrlDown(Minecraft client) {
        if (client == null || client.getWindow() == null) {
            return false;
        }
        long handle = client.getWindow().handle();
        return GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
    }

    public static boolean isShiftDown(Minecraft client) {
        if (client == null || client.getWindow() == null) {
            return false;
        }
        long handle = client.getWindow().handle();
        return GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }
}
