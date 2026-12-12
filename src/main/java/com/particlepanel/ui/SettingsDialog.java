// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.ui;

import com.particlepanel.panel.FireworkQuality;
import com.particlepanel.ui.UiThemeDialog.HotSink;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** Owns modal input for both editors. Existing theme and shortcut files stay independent. */
final class SettingsDialog {
    private enum Page {
        APPEARANCE("外观"), KEYS("键位"), PERFORMANCE("性能");

        final String title;
        Page(String title) { this.title = title; }
    }

    private static final FireworkQuality[] LEVELS = FireworkQuality.values();
    private final UiThemeDialog appearance = new UiThemeDialog();
    private Page page;
    private String binding;
    private FireworkQuality preview;
    private boolean dragging;
    private boolean saveFailed;
    private int trackX, trackY, trackWidth;

    boolean isOpen() { return page != null; }
    boolean editing() { return binding != null || appearance.isEditingHex(); }
    void open() { select(Page.APPEARANCE); }
    void openKeys() { select(Page.KEYS); }
    void close() { select(null); }

    private void select(Page next) {
        if (page == next) return;
        mouseReleased();
        if (page == Page.APPEARANCE) appearance.close();
        page = next;
        binding = null;
        trackWidth = 0;
        if (page == Page.APPEARANCE) appearance.open();
        if (page == Page.PERFORMANCE) {
            preview = FireworkQuality.current();
            saveFailed = false;
        }
        UiFrameCache.markDirty();
    }

    void render(GuiGraphicsExtractor g, Font font, int screenW, int screenH, int mx, int my, HotSink hots) {
        UiThemeConfig cfg = Ui.theme();
        int w = Math.min(540, screenW - 14);
        int h = Math.min(324, screenH - 12);
        int x = (screenW - w) / 2;
        int y = (screenH - h) / 2;
        Ui.roundedFill(g, x + 3, y + 4, w, h, cfg.panelRadius(), 0x55000000);
        Ui.roundedFrame(g, x, y, w, h, cfg.panelRadius(), cfg.modalBg(), cfg.accent());
        Ui.text(g, font, "设置", x + 8, y + 5, cfg.text());
        int tabW = Math.min(86, (w - 52) / 3);
        int left = x + w - 3 * tabW - 4;
        for (Page tab : Page.values()) {
            int tx = left + tab.ordinal() * tabW;
            Ui.button(g, font, tx, y + 3, tabW - 2, 13, tab.title,
                    Ui.hover(mx, my, tx, y + 3, tabW - 2, 13), true, page == tab);
            hots.add("theme:page:" + tab.name(), tx, y + 3, tabW - 2, 13);
        }
        if (page == Page.APPEARANCE) {
            appearance.render(g, font, x, y, w, h, mx, my, hots);
            return;
        }
        if (page == Page.KEYS) {
            renderKeys(g, font, x, y, w, h, mx, my, hots);
        } else {
            renderPerformance(g, font, x, y, w, h, mx, my, hots);
        }
        int bottom = y + h - 20;
        Ui.button(g, font, x + w - 64, bottom, 58, 13, "完成",
                Ui.hover(mx, my, x + w - 64, bottom, 58, 13), true, true);
        hots.add("theme:close", x + w - 64, bottom, 58, 13);
    }

    private void renderKeys(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h,
            int mx, int my, HotSink hots) {
        UiThemeConfig cfg = Ui.theme();
        Ui.text(g, font, "烟花秀快捷键", x + 12, y + 28, cfg.text());
        Ui.text(g, font, "选中操作后按新键，可组合 Ctrl。按 Esc 取消改键。", x + 12, y + 44, cfg.textDim());
        int step = Math.min(26, (h - 86) / ShortcutConfig.ACTIONS.length);
        for (int i = 0; i < ShortcutConfig.ACTIONS.length; i++) {
            String action = ShortcutConfig.ACTIONS[i];
            int row = y + 62 + i * step;
            boolean selected = action.equals(binding);
            String key = selected ? "按新键…" : ShortcutConfig.get().display(action);
            Ui.text(g, font, ShortcutConfig.LABELS[i], x + 13, row + 3, cfg.text());
            Ui.button(g, font, x + w - 122, row, 110, step - 3, key,
                    Ui.hover(mx, my, x + 10, row, w - 20, step - 3), true, selected);
            hots.add("theme:bind:" + action, x + 10, row, w - 20, step - 3);
        }
    }

    private void renderPerformance(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h,
            int mx, int my, HotSink hots) {
        UiThemeConfig cfg = Ui.theme();
        int left = x + 16;
        int right = x + w - 16;
        Ui.text(g, font, "烟花细节强度", left, y + 34, cfg.text());
        String name = preview.label + (preview == FireworkQuality.DEFAULT ? " · 默认" : "");
        Ui.text(g, font, name, right - Ui.textWidth(font, name), y + 34, cfg.text());
        trackX = left + 4;
        trackWidth = right - left - 8;
        trackY = y + 67;
        int knob = trackX + trackWidth * preview.ordinal() / (LEVELS.length - 1);
        Ui.roundedFill(g, trackX, trackY, trackWidth, 4, 2, cfg.border());
        Ui.roundedFill(g, trackX, trackY, Math.max(2, knob - trackX), 4, 2, cfg.accent());
        for (int i = 0; i < LEVELS.length; i++) {
            int tx = trackX + trackWidth * i / (LEVELS.length - 1);
            Ui.roundedFill(g, tx - 2, trackY - 1, 5, 6, 2, i <= preview.ordinal() ? cfg.accent() : cfg.textDim());
        }
        Ui.roundedFrame(g, knob - 4, trackY - 5, 9, 14, 3, cfg.text(), cfg.accent());
        Ui.text(g, font, "性能", left, y + 86, cfg.textDim());
        Ui.text(g, font, "效果", right - Ui.textWidth(font, "效果"), y + 86, cfg.textDim());
        for (int i = 1; i < LEVELS.length - 1; i++) {
            int tx = trackX + trackWidth * i / (LEVELS.length - 1);
            String label = LEVELS[i].label;
            Ui.text(g, font, label, tx - Ui.textWidth(font, label) / 2, y + 86,
                    preview == LEVELS[i] ? cfg.text() : cfg.textDim());
        }
        int row = y + Math.min(126, h - 103);
        g.fill(left, row - 9, right, row - 8, cfg.border());
        Ui.text(g, font, "每颗星每刻最多生成 " + preview.trailLimit + " 个尾迹粒子", left, row, cfg.text());
        Ui.text(g, font, "向右调可增加大球体的星点，缩小尾迹间距。", left, row + 18, cfg.textDim());
        Ui.text(g, font, saveFailed ? "保存失败，请检查配置目录权限。" : "仅作用于本机，从下一次爆炸起生效。",
                left, row + 36, saveFailed ? 0xFFFF8877 : cfg.textDim());
        if (h >= 268) {
            int sample = preview.shellCount(100, 1.30);
            Ui.text(g, font, "大球体示例 · 基础 100 颗星，扩散倍率 1.3", left, row + 68, cfg.textDim());
            Ui.text(g, font, "调整后 " + sample + " 颗星", left, row + 86, cfg.text());
            int bar = row + 102;
            g.fill(left, bar, right, bar + 4, cfg.border());
            int unit = (right - left) * 100 / 140;
            g.fill(left, bar, left + unit, bar + 4, cfg.textDim());
            g.fill(left + unit, bar, left + (right - left) * sample / 140, bar + 4, cfg.accent());
        }
        int bottom = y + h - 20;
        Ui.button(g, font, x + 6, bottom, 76, 13, "恢复默认", Ui.hover(mx, my, x + 6, bottom, 76, 13), true);
        hots.add("theme:quality:reset", x + 6, bottom, 76, 13);
        boolean smoke = FireworkQuality.burstSmokeEnabled();
        int sx = x + (w - 102) / 2;
        Ui.button(g, font, sx, bottom, 102, 13, smoke ? "爆炸烟雾 · 开" : "爆炸烟雾 · 关",
                Ui.hover(mx, my, sx, bottom, 102, 13), true, smoke);
        hots.add("theme:quality:smoke", sx, bottom, 102, 13);
    }

    boolean handleAction(String id) {
        if (!id.startsWith("theme:")) return false;
        if (id.equals("theme:close")) close();
        else if (id.startsWith("theme:page:")) select(Page.valueOf(id.substring("theme:page:".length())));
        else if (page == Page.KEYS && id.startsWith("theme:bind:")) binding = id.substring("theme:bind:".length());
        else if (page == Page.PERFORMANCE && id.equals("theme:quality:reset")) save(FireworkQuality.DEFAULT, false);
        else if (page == Page.PERFORMANCE && id.equals("theme:quality:smoke"))
            save(preview, !FireworkQuality.burstSmokeEnabled());
        else if (page == Page.APPEARANCE) appearance.handleAction(id);
        return true;
    }

    private void save(FireworkQuality value) {
        save(value, FireworkQuality.burstSmokeEnabled());
    }

    private void save(FireworkQuality value, boolean smoke) {
        saveFailed = !value.save(smoke);
        preview = FireworkQuality.current();
    }

    boolean mouseClicked(double mx, double my, int button) {
        if (page == Page.APPEARANCE) return appearance.mouseClicked(mx, my, button);
        if (page != Page.PERFORMANCE || trackWidth <= 0 || button != 0
                || mx < trackX - 5 || mx > trackX + trackWidth + 5 || Math.abs(my - trackY - 2) > 10) return false;
        dragging = true;
        return mouseDragged(mx, my);
    }

    boolean mouseDragged(double mx, double my) {
        if (page == Page.APPEARANCE) return appearance.mouseDragged(mx, my);
        if (!dragging) return false;
        double fraction = Math.clamp((mx - trackX) / trackWidth, 0.0, 1.0);
        preview = LEVELS[(int) Math.round(fraction * (LEVELS.length - 1))];
        return true;
    }

    void mouseReleased() {
        if (page == Page.APPEARANCE) appearance.mouseReleased();
        if (dragging) save(preview);
        dragging = false;
    }

    void mouseScrolled(double x, double y, double delta) {
        if (page == Page.APPEARANCE) appearance.mouseScrolled(x, y, delta);
    }

    boolean keyPressed(KeyEvent event) {
        if (!isOpen()) return false;
        if (binding != null) {
            int key = event.key();
            if (key == GLFW.GLFW_KEY_LEFT_CONTROL || key == GLFW.GLFW_KEY_RIGHT_CONTROL) return true;
            if (!event.isEscape()) ShortcutConfig.get().bind(binding, key, (event.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0);
            binding = null;
        } else if (page == Page.APPEARANCE && appearance.keyPressed(event)) {
            if (!appearance.isOpen()) close();
        } else if (event.isEscape()) {
            close();
        } else if (page == Page.PERFORMANCE && !dragging
                && (event.key() == GLFW.GLFW_KEY_LEFT || event.key() == GLFW.GLFW_KEY_RIGHT)) {
            int next = preview.ordinal() + (event.key() == GLFW.GLFW_KEY_LEFT ? -1 : 1);
            save(LEVELS[Math.clamp(next, 0, LEVELS.length - 1)]);
        }
        return true;
    }

    boolean charTyped(CharacterEvent event) {
        if (page == Page.APPEARANCE) appearance.charTyped(event);
        return isOpen();
    }
}
