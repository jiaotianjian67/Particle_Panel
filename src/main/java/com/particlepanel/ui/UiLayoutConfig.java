// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Persistent VS Code-style workspace dock layout configuration supporting docked edges,
 * floating panels positioned relative to 9 screen anchor points, custom sizes, and up to
 * 5 user-saved layout presets in {@code config/particlepanel/ui_layout.json}.
 */
public final class UiLayoutConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final int MAX_PRESETS = 5;
    private static UiLayoutConfig instance;

    public enum DockId {
        LIBRARY("素材库"),
        INSPECTOR("参数框"),
        TIMELINE("时间线");

        public final String zh;

        DockId(String zh) {
            this.zh = zh;
        }
    }

    public enum DockZone {
        LEFT("左停靠"),
        RIGHT("右停靠"),
        BOTTOM("下停靠"),
        TOP("上停靠"),
        FLOATING("浮动");

        public final String zh;

        DockZone(String zh) {
            this.zh = zh;
        }
    }

    public enum AnchorPoint {
        TOP_LEFT(0.0, 0.0, "左上"),
        TOP_CENTER(0.5, 0.0, "中上"),
        TOP_RIGHT(1.0, 0.0, "右上"),
        MID_LEFT(0.0, 0.5, "左中"),
        CENTER(0.5, 0.5, "居中"),
        MID_RIGHT(1.0, 0.5, "右中"),
        BOTTOM_LEFT(0.0, 1.0, "左下"),
        BOTTOM_CENTER(0.5, 1.0, "中下"),
        BOTTOM_RIGHT(1.0, 1.0, "右下");

        public final double ax;
        public final double ay;
        public final String zh;

        AnchorPoint(double ax, double ay, String zh) {
            this.ax = ax;
            this.ay = ay;
            this.zh = zh;
        }
    }

    public static final class PanelPlacement {
        public DockZone zone = DockZone.LEFT;
        public AnchorPoint anchor = AnchorPoint.TOP_LEFT;
        public double relOffsetX;
        public double relOffsetY;
        public double widthFrac = 0.16;
        public double heightFrac = 0.22;
        public int order;
        public boolean collapsed;
        public boolean shaded;

        public PanelPlacement copy() {
            PanelPlacement p = new PanelPlacement();
            p.zone = this.zone;
            p.anchor = this.anchor;
            p.relOffsetX = this.relOffsetX;
            p.relOffsetY = this.relOffsetY;
            p.widthFrac = this.widthFrac;
            p.heightFrac = this.heightFrac;
            p.order = this.order;
            p.collapsed = this.collapsed;
            p.shaded = this.shaded;
            return p;
        }

        public void clamp() {
            if (this.zone == null) {
                this.zone = DockZone.LEFT;
            }
            if (this.anchor == null) {
                this.anchor = AnchorPoint.TOP_LEFT;
            }
            this.widthFrac = Math.max(0.10, Math.min(0.85, this.widthFrac));
            this.heightFrac = Math.max(0.10, Math.min(0.85, this.heightFrac));
            this.relOffsetX = Math.max(-1.0, Math.min(1.0, this.relOffsetX));
            this.relOffsetY = Math.max(-1.0, Math.min(1.0, this.relOffsetY));
        }
    }

    public static final class LayoutSnapshot {
        public String name = "默认布局";
        public Map<String, PanelPlacement> panels = new LinkedHashMap<>();

        public LayoutSnapshot copy() {
            LayoutSnapshot s = new LayoutSnapshot();
            s.name = this.name;
            if (this.panels != null) {
                for (Map.Entry<String, PanelPlacement> e : this.panels.entrySet()) {
                    if (e.getValue() != null) {
                        s.panels.put(e.getKey(), e.getValue().copy());
                    }
                }
            }
            return s;
        }

        public PanelPlacement get(DockId id) {
            if (this.panels == null) {
                this.panels = new LinkedHashMap<>();
            }
            PanelPlacement p = this.panels.get(id.name());
            if (p == null) {
                p = defaultPlacement(id);
                this.panels.put(id.name(), p);
            }
            p.clamp();
            return p;
        }
    }

    private static final class PersistModel {
        LayoutSnapshot active = defaultSnapshot();
        LayoutSnapshot[] presets = new LayoutSnapshot[MAX_PRESETS];
        int activePresetIndex = -1;
        boolean snapEnabled = true;
    }

    private PersistModel model = new PersistModel();

    private UiLayoutConfig() {
        load();
    }

    public static UiLayoutConfig get() {
        if (instance == null) {
            instance = new UiLayoutConfig();
        }
        return instance;
    }

    public static PanelPlacement defaultPlacement(DockId id) {
        PanelPlacement p = new PanelPlacement();
        switch (id) {
            case LIBRARY -> {
                p.zone = DockZone.LEFT;
                p.anchor = AnchorPoint.MID_LEFT;
                p.widthFrac = 0.155;
                p.heightFrac = 0.55;
                p.order = 0;
            }
            case INSPECTOR -> {
                p.zone = DockZone.RIGHT;
                p.anchor = AnchorPoint.MID_RIGHT;
                p.widthFrac = 0.185;
                p.heightFrac = 0.55;
                p.order = 1;
            }
            case TIMELINE -> {
                p.zone = DockZone.BOTTOM;
                p.anchor = AnchorPoint.BOTTOM_CENTER;
                p.widthFrac = 0.56;
                p.heightFrac = 0.165;
                p.order = 2;
            }
        }
        return p;
    }

    public static LayoutSnapshot defaultSnapshot() {
        LayoutSnapshot s = new LayoutSnapshot();
        s.name = "默认布局";
        for (DockId id : DockId.values()) {
            s.panels.put(id.name(), defaultPlacement(id));
        }
        return s;
    }

    public LayoutSnapshot active() {
        if (this.model.active == null) {
            this.model.active = defaultSnapshot();
        }
        return this.model.active;
    }

    public PanelPlacement activePlacement(DockId id) {
        return active().get(id);
    }

    public boolean isSnapEnabled() {
        return this.model.snapEnabled;
    }

    public void setSnapEnabled(boolean enabled) {
        this.model.snapEnabled = enabled;
        save();
    }

    public int activePresetIndex() {
        return this.model.activePresetIndex;
    }

    public void markModified() {
        this.model.activePresetIndex = -1;
    }

    public LayoutSnapshot preset(int slot) {
        if (slot < 0 || slot >= MAX_PRESETS || this.model.presets == null) {
            return null;
        }
        return this.model.presets[slot];
    }

    public void savePreset(int slot, String name) {
        if (slot < 0 || slot >= MAX_PRESETS) {
            return;
        }
        if (this.model.presets == null || this.model.presets.length != MAX_PRESETS) {
            this.model.presets = new LayoutSnapshot[MAX_PRESETS];
        }
        LayoutSnapshot copy = active().copy();
        copy.name = (name == null || name.isBlank()) ? ("预设 " + (slot + 1)) : name;
        this.model.presets[slot] = copy;
        this.model.activePresetIndex = slot;
        save();
    }

    public boolean loadPreset(int slot) {
        LayoutSnapshot p = preset(slot);
        if (p == null) {
            return false;
        }
        this.model.active = p.copy();
        this.model.activePresetIndex = slot;
        save();
        return true;
    }

    public void clearPreset(int slot) {
        if (slot < 0 || slot >= MAX_PRESETS || this.model.presets == null) {
            return;
        }
        this.model.presets[slot] = null;
        if (this.model.activePresetIndex == slot) {
            this.model.activePresetIndex = -1;
        }
        save();
    }

    public void resetToDefault() {
        this.model.active = defaultSnapshot();
        this.model.activePresetIndex = -1;
        save();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("particlepanel").resolve("ui_layout.json");
    }

    private void load() {
        try {
            Path path = file();
            if (!Files.exists(path)) {
                return;
            }
            PersistModel loaded = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), PersistModel.class);
            if (loaded != null) {
                if (loaded.active == null) {
                    loaded.active = defaultSnapshot();
                } else {
                    for (DockId id : DockId.values()) {
                        loaded.active.get(id);
                    }
                }
                LayoutSnapshot[] normalized = new LayoutSnapshot[MAX_PRESETS];
                if (loaded.presets != null) {
                    for (int i = 0; i < Math.min(MAX_PRESETS, loaded.presets.length); i++) {
                        if (loaded.presets[i] != null) {
                            for (DockId id : DockId.values()) {
                                loaded.presets[i].get(id);
                            }
                            normalized[i] = loaded.presets[i];
                        }
                    }
                }
                loaded.presets = normalized;
                this.model = loaded;
            }
        } catch (IOException | RuntimeException ignored) {
            this.model = new PersistModel();
        }
    }

    public void save() {
        try {
            Path path = file();
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this.model), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException ignored) {
            // Non-fatal.
        }
    }
}
