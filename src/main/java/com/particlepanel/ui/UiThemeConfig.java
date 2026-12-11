// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Persistent UI style configuration storing the selected {@link UiThemePreset} and per-style
 * customization parameters (opacity, corner radius, primary/secondary colors, density, and
 * preset-exclusive visual flags).
 */
public final class UiThemeConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static UiThemeConfig instance;

    public static final class StyleSettings {
        public int opacity;
        public int modalOpacity = 96;
        public int cornerRadius;
        public int primaryRgb;
        public int secondaryRgb;
        public int density; // 0 = 紧凑, 1 = 标准, 2 = 宽裕

        // Axiom exclusive
        public boolean axiomBlueHeaders = true;
        public boolean axiomDisclosureArrows = true;
        public int axiomGridLines = 1; // 0 = 弱, 1 = 中, 2 = 强
        public boolean axiomStatusBar = true;

        // Visual Studio exclusive
        public boolean vsDebugPurple = false;
        public boolean vsTabTopBar = true;
        public boolean vsBevelDivider = true;

        // VS Code exclusive
        public boolean vscodeActivityStripe = true;
        public boolean vscodeTintedStatusBar = true;
        public boolean vscodeFocusRing = true;

        // Google Material exclusive
        public boolean googlePillButtons = true;
        public boolean googleBorderlessTonal = true;
        public int googleElevation = 1; // 0 = 低, 1 = 中, 2 = 高

        // Windows Tile exclusive
        public boolean tileAccentStripe = true;
        public int tileGap = 1; // 0 = 紧, 1 = 中, 2 = 宽
        public boolean tileRevealBorder = true;

        public static StyleSettings defaultsFor(UiThemePreset preset) {
            StyleSettings s = new StyleSettings();
            s.opacity = preset.defaultOpacity;
            s.modalOpacity = 96;
            s.cornerRadius = preset.defaultRadius;
            s.primaryRgb = preset.defaultPrimaryRgb;
            s.secondaryRgb = preset.defaultSecondaryRgb;
            s.density = preset.defaultDensity;
            return s;
        }

        public void clamp() {
            this.opacity = Math.max(35, Math.min(100, this.opacity));
            if (this.modalOpacity <= 0) {
                this.modalOpacity = 96;
            }
            this.modalOpacity = Math.max(50, Math.min(100, this.modalOpacity));
            this.cornerRadius = Math.max(0, Math.min(8, this.cornerRadius));
            this.primaryRgb &= 0xFFFFFF;
            this.secondaryRgb &= 0xFFFFFF;
            this.density = Math.max(0, Math.min(2, this.density));
            this.axiomGridLines = Math.max(0, Math.min(2, this.axiomGridLines));
            this.googleElevation = Math.max(0, Math.min(2, this.googleElevation));
            this.tileGap = Math.max(0, Math.min(2, this.tileGap));
        }
    }

    private static final class PersistModel {
        String activePreset = UiThemePreset.AXIOM.name();
        String fontFamily = "SYSTEM";
        int fontSizePct = 100;
        int fontScaleVersion = 0; // Missing in v1 configs -> 0, triggers 85->100 baseline migration
        Map<String, StyleSettings> presets = new LinkedHashMap<>();
    }

    private UiThemePreset activePreset = UiThemePreset.AXIOM;
    private String fontFamily = "SYSTEM";
    private int fontSizePct = 100;
    private final Map<UiThemePreset, StyleSettings> settings = new LinkedHashMap<>();
    private static List<String> cachedAvailableFonts;

    private UiThemeConfig() {
        for (UiThemePreset p : UiThemePreset.values()) {
            this.settings.put(p, StyleSettings.defaultsFor(p));
        }
        load();
    }

    public static UiThemeConfig get() {
        if (instance == null) {
            instance = new UiThemeConfig();
        }
        return instance;
    }

    public UiThemePreset active() {
        return this.activePreset;
    }

    public String fontFamily() {
        return this.fontFamily == null || this.fontFamily.isBlank() ? "SYSTEM" : this.fontFamily;
    }

    public void setFontFamily(String family) {
        this.fontFamily = (family == null || family.isBlank()) ? "SYSTEM" : family;
        save();
    }

    public int fontSizePct() {
        return Math.max(75, Math.min(150, this.fontSizePct));
    }

    public void setFontSizePct(int pct) {
        this.fontSizePct = Math.max(75, Math.min(150, pct));
    }

    public void setFontSizePctAndSave(int pct) {
        setFontSizePct(pct);
        save();
    }

    public float fontSizeLogical() {
        return 7.25f * fontSizePct() / 100.0f;
    }

    public static List<String> availableFonts() {
        if (cachedAvailableFonts != null) {
            return cachedAvailableFonts;
        }
        List<String> list = new ArrayList<>();
        list.add("SYSTEM");
        try {
            String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            Set<String> installed = new HashSet<>();
            for (String n : names) {
                installed.add(n);
            }
            String[] preferred = {
                    "Microsoft YaHei UI", "Microsoft YaHei", "DengXian", "SimHei", "SimSun",
                    "KaiTi", "FangSong", "Segoe UI", "Consolas", "Cascadia Code", "JetBrains Mono", "Arial",
                    "Noto Sans CJK SC", "Source Han Sans SC", "PingFang SC"
            };
            for (String p : preferred) {
                if (installed.contains(p) && !list.contains(p)) {
                    list.add(p);
                }
            }
            for (String n : names) {
                if (list.size() >= 36) {
                    break;
                }
                if (!n.startsWith("@") && !n.contains("Emoji") && !n.contains("Symbol") && !list.contains(n)) {
                    list.add(n);
                }
            }
        } catch (Throwable ignored) {
            // Headless / restricted fallback.
        }
        list.add("MINECRAFT");
        cachedAvailableFonts = List.copyOf(list);
        return cachedAvailableFonts;
    }

    public static String displayFontName(String family) {
        if (family == null || family.isBlank() || "SYSTEM".equals(family)) {
            return "系统默认";
        }
        if ("MINECRAFT".equals(family)) {
            return "MC 原版";
        }
        return family;
    }

    public StyleSettings current() {
        StyleSettings s = this.settings.get(this.activePreset);
        if (s == null) {
            s = StyleSettings.defaultsFor(this.activePreset);
            this.settings.put(this.activePreset, s);
        }
        s.clamp();
        return s;
    }

    public void select(UiThemePreset preset) {
        if (preset == null) {
            return;
        }
        this.activePreset = preset;
        save();
    }

    public void resetCurrent() {
        this.settings.put(this.activePreset, StyleSettings.defaultsFor(this.activePreset));
        this.fontFamily = "SYSTEM";
        this.fontSizePct = 100;
        save();
    }

    // ---- Computed visual tokens ----

    public int alphaByte() {
        return Math.max(85, Math.min(255, Math.round(current().opacity * 2.55f)));
    }

    public int modalAlphaByte() {
        return Math.max(128, Math.min(255, Math.round(current().modalOpacity * 2.55f)));
    }

    public int modalBg() {
        int a = modalAlphaByte();
        int rgb = this.activePreset.elevatedSurfaceRgb;
        if (this.activePreset == UiThemePreset.GOOGLE) {
            double amt = switch (current().googleElevation) {
                case 0 -> 0.0;
                case 2 -> 0.08;
                default -> 0.04;
            };
            rgb = mixRgb(rgb, current().primaryRgb, amt);
        }
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public int panelBg() {
        int rgb = this.activePreset.baseSurfaceRgb;
        if (this.activePreset == UiThemePreset.GOOGLE && current().googleElevation > 0) {
            rgb = mixRgb(rgb, 0xFFFFFF, current().googleElevation == 2 ? 0.04 : 0.02);
        }
        return (alphaByte() << 24) | (rgb & 0xFFFFFF);
    }

    public int panelBgElevated() {
        int a = Math.min(255, alphaByte() + 8);
        int rgb = this.activePreset.elevatedSurfaceRgb;
        if (this.activePreset == UiThemePreset.GOOGLE) {
            double amt = switch (current().googleElevation) {
                case 0 -> 0.0;
                case 2 -> 0.08;
                default -> 0.04;
            };
            rgb = mixRgb(rgb, current().primaryRgb, amt);
        }
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public int topBarBg() {
        int a = Math.min(255, alphaByte() + 14);
        int rgb = mixRgb(this.activePreset.baseSurfaceRgb, 0x000000, 0.14);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public int statusBarBg() {
        StyleSettings s = current();
        if (this.activePreset == UiThemePreset.VS) {
            int col = s.vsDebugPurple ? s.secondaryRgb : s.primaryRgb;
            return (Math.min(255, alphaByte() + 14) << 24) | col;
        }
        if (this.activePreset == UiThemePreset.VSCODE && s.vscodeTintedStatusBar) {
            return (Math.min(255, alphaByte() + 14) << 24) | s.primaryRgb;
        }
        return panelBg();
    }

    public int headerBg(boolean active) {
        StyleSettings s = current();
        int basePrimary = (this.activePreset == UiThemePreset.VS && s.vsDebugPurple) ? s.secondaryRgb : s.primaryRgb;
        if (this.activePreset == UiThemePreset.AXIOM) {
            int rgb = s.axiomBlueHeaders
                    ? (active ? basePrimary : mixRgb(this.activePreset.elevatedSurfaceRgb, basePrimary, 0.45))
                    : mixRgb(this.activePreset.elevatedSurfaceRgb, 0xFFFFFF, 0.05);
            return (Math.min(255, alphaByte() + 12) << 24) | rgb;
        }
        if (active) {
            return (Math.min(255, alphaByte() + 16) << 24) | basePrimary;
        }
        int rgb = mixRgb(this.activePreset.elevatedSurfaceRgb, basePrimary, 0.25);
        return (Math.min(255, alphaByte() + 10) << 24) | rgb;
    }

    public int accent() {
        return 0xFF000000 | (current().primaryRgb & 0xFFFFFF);
    }

    public int accent2() {
        return 0xFF000000 | (current().secondaryRgb & 0xFFFFFF);
    }

    public int border() {
        StyleSettings s = current();
        if (this.activePreset == UiThemePreset.GOOGLE && s.googleBorderlessTonal) {
            return (Math.max(40, alphaByte() / 3) << 24) | mixRgb(this.activePreset.borderRgb, s.primaryRgb, 0.25);
        }
        int rgb = this.activePreset.borderRgb;
        if (this.activePreset == UiThemePreset.AXIOM) {
            rgb = switch (s.axiomGridLines) {
                case 0 -> mixRgb(this.activePreset.baseSurfaceRgb, rgb, 0.45);
                case 2 -> mixRgb(rgb, 0xFFFFFF, 0.18);
                default -> rgb;
            };
        }
        return (Math.min(255, alphaByte() + 18) << 24) | rgb;
    }

    public int borderHover() {
        StyleSettings s = current();
        int tint = this.activePreset == UiThemePreset.VSCODE || this.activePreset == UiThemePreset.WINDOWS_TILE
                ? s.primaryRgb
                : s.secondaryRgb;
        return 0xFF000000 | mixRgb(this.activePreset.borderRgb, tint, 0.65);
    }

    public int btnFill(boolean hovered, boolean enabled) {
        StyleSettings s = current();
        if (!enabled) {
            int rgb = mixRgb(this.activePreset.baseSurfaceRgb, 0x000000, 0.15);
            return (Math.max(95, alphaByte() - 25) << 24) | rgb;
        }
        int base = mixRgb(this.activePreset.elevatedSurfaceRgb, s.primaryRgb, hovered ? 0.42 : 0.16);
        return (Math.min(255, alphaByte() + 14) << 24) | base;
    }

    public int btnActiveFill() {
        StyleSettings s = current();
        int col = (this.activePreset == UiThemePreset.VS && s.vsDebugPurple) ? s.secondaryRgb : s.primaryRgb;
        int rgb = mixRgb(this.activePreset.elevatedSurfaceRgb, col, 0.65);
        return (Math.min(255, alphaByte() + 18) << 24) | rgb;
    }

    public int inputBg(boolean editing) {
        StyleSettings s = current();
        int rgb = editing ? mixRgb(this.activePreset.inputSurfaceRgb, s.primaryRgb, 0.25) : this.activePreset.inputSurfaceRgb;
        return (Math.min(255, alphaByte() + 18) << 24) | rgb;
    }

    public int rowHoverFill() {
        return 0x55000000 | (current().secondaryRgb & 0xFFFFFF);
    }

    public int rowSelectedFill() {
        return 0x77000000 | (current().primaryRgb & 0xFFFFFF);
    }

    public int text() {
        return 0xFF000000 | (this.activePreset.textRgb & 0xFFFFFF);
    }

    public int textDim() {
        return 0xFF000000 | (this.activePreset.textDimRgb & 0xFFFFFF);
    }

    public int ok() {
        return 0xFF000000 | (this.activePreset.okRgb & 0xFFFFFF);
    }

    public int warn() {
        return 0xFF000000 | (this.activePreset.warnRgb & 0xFFFFFF);
    }

    public int err() {
        return 0xFF000000 | (this.activePreset.errRgb & 0xFFFFFF);
    }

    public int radius() {
        return panelRadius();
    }

    public int panelRadius() {
        return current().cornerRadius;
    }

    /** Radius of a 1px-inset dock/dialog title bar flush to the top of its parent panel. */
    public int topHeaderRadius() {
        int r = panelRadius();
        return r <= 0 ? 0 : Math.max(1, r - 1);
    }

    public int innerRadius(int outerR) {
        return innerRadius(outerR, 1);
    }

    /** Concentric inner radius for a child element inset by {@code pad} pixels. */
    public int innerRadius(int outerR, int pad) {
        return outerR <= 0 ? 0 : Math.max(1, outerR - Math.max(0, pad));
    }

    /** Radius for nested sub-cards inside a dock panel (gallery cards, layer chips). */
    public int cardRadius() {
        return innerRadius(panelRadius(), 2);
    }

    public int controlRadius(int h) {
        StyleSettings s = current();
        if (s.cornerRadius <= 0) {
            return 0;
        }
        int maxR = Math.max(1, (h - 2) / 2);
        if (this.activePreset == UiThemePreset.GOOGLE && s.googlePillButtons) {
            return Math.min(Math.max(1, h / 2), 12);
        }
        return Math.max(1, Math.min(Math.max(1, s.cornerRadius - 2), maxR));
    }

    /** Radius for micro controls (checkboxes, swatches, row highlights, timeline clips). */
    public int microRadius(int h) {
        int r = panelRadius();
        if (r <= 0) {
            return 0;
        }
        return Math.max(1, Math.min(Math.max(1, r - 3), Math.max(1, h / 3)));
    }

    public int buttonRadius(int h) {
        return controlRadius(h);
    }

    public int tileGapPx() {
        if (this.activePreset != UiThemePreset.WINDOWS_TILE) {
            return 0;
        }
        return switch (current().tileGap) {
            case 0 -> 1;
            case 2 -> 4;
            default -> 2;
        };
    }

    public double scaleFactor() {
        return switch (current().density) {
            case 1 -> 1.0;
            case 2 -> 1.12;
            default -> 0.88;
        };
    }

    public static int mixRgb(int rgbA, int rgbB, double t) {
        t = Math.max(0.0, Math.min(1.0, t));
        int ar = (rgbA >> 16) & 0xFF;
        int ag = (rgbA >> 8) & 0xFF;
        int ab = rgbA & 0xFF;
        int br = (rgbB >> 16) & 0xFF;
        int bg = (rgbB >> 8) & 0xFF;
        int bb = rgbB & 0xFF;
        int r = (int) Math.round(ar + (br - ar) * t);
        int g = (int) Math.round(ag + (bg - ag) * t);
        int b = (int) Math.round(ab + (bb - ab) * t);
        return ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("particlepanel").resolve("ui_theme.json");
    }

    private void load() {
        try {
            Path path = file();
            if (!Files.exists(path)) {
                return;
            }
            PersistModel loaded = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), PersistModel.class);
            if (loaded != null) {
                this.activePreset = UiThemePreset.byName(loaded.activePreset);
                if (loaded.fontFamily != null && !loaded.fontFamily.isBlank()) {
                    this.fontFamily = loaded.fontFamily;
                }
                if (loaded.fontSizePct >= 60 && loaded.fontSizePct <= 150) {
                    if (loaded.fontScaleVersion < 2) {
                        this.fontSizePct = Math.max(75, Math.min(150, Math.round(loaded.fontSizePct / 0.85f)));
                    } else {
                        this.fontSizePct = Math.max(75, Math.min(150, loaded.fontSizePct));
                    }
                }
                if (loaded.presets != null) {
                    for (UiThemePreset p : UiThemePreset.values()) {
                        StyleSettings s = loaded.presets.get(p.name());
                        if (s != null) {
                            s.clamp();
                            this.settings.put(p, s);
                        }
                    }
                }
            }
        } catch (IOException | RuntimeException ignored) {
            // Defaults are safe.
        }
    }

    public void save() {
        try {
            Path path = file();
            Files.createDirectories(path.getParent());
            PersistModel model = new PersistModel();
            model.activePreset = this.activePreset.name();
            model.fontFamily = fontFamily();
            model.fontSizePct = fontSizePct();
            model.fontScaleVersion = 2;
            for (UiThemePreset p : UiThemePreset.values()) {
                StyleSettings s = this.settings.get(p);
                if (s != null) {
                    s.clamp();
                    model.presets.put(p.name(), s);
                }
            }
            Files.writeString(path, GSON.toJson(model), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException ignored) {
            // Non-fatal.
        }
    }
}
