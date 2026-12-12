// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** One scheduled firework in a show. */
public class Shot {
    public String presetId = "peony_red";
    /** Ticks after the show starts. */
    public int time;
    /** Particle lifetime in ticks; 0 means the preset default. */
    public int duration;
    public double offX;
    public double offY;
    public double offZ;
    /** Whether a custom launch position is set; false = ground directly below burst. */
    public boolean customLaunch;
    public double launchX;
    public double launchY;
    public double launchZ;
    /** Random position spread around the shot position, in blocks. */
    public double spreadX;
    public double spreadY;
    public double spreadZ;
    public double scale = 3.0;
    public boolean launch = true;
    public boolean sound = true;
    public boolean enabled = true;
    /** Text content for text shells. */
    public String text = "";
    /** Custom colour keyframes over the particle lifetime; empty = preset colours. */
    public List<ColorFrame> colorFrames = new ArrayList<>();
    /** Per-shot physics/effect multipliers. */
    public EffectParams effects = new EffectParams();

    public Shot() {
    }

    public Shot(String presetId, int time) {
        this.presetId = presetId;
        this.time = time;
    }

    public FireworkPreset preset() {
        return FireworkRegistry.byId(this.presetId);
    }

    public int effectiveDuration() {
        FireworkPreset preset = this.preset();
        int base = preset == null ? 130 : preset.displayLife();
        return this.duration > 0 ? this.duration : base;
    }

    public double lifeScale() {
        FireworkPreset preset = this.preset();
        int base = preset == null ? 130 : preset.displayLife();
        return this.duration > 0 ? Math.max(0.4, Math.min(2.5, this.duration / (double) base)) : 1.0;
    }

    public Shot copy() {
        Shot copy = new Shot();
        copy.presetId = this.presetId;
        copy.time = this.time;
        copy.duration = this.duration;
        copy.offX = this.offX;
        copy.offY = this.offY;
        copy.offZ = this.offZ;
        copy.customLaunch = this.customLaunch;
        copy.launchX = this.launchX;
        copy.launchY = this.launchY;
        copy.launchZ = this.launchZ;
        copy.spreadX = this.spreadX;
        copy.spreadY = this.spreadY;
        copy.spreadZ = this.spreadZ;
        copy.scale = this.scale;
        copy.launch = this.launch;
        copy.sound = this.sound;
        copy.enabled = this.enabled;
        copy.text = this.text;
        copy.effects = this.effects.copy();
        for (ColorFrame frame : this.colorFrames) {
            copy.colorFrames.add(frame.copy());
        }
        return copy;
    }

    public void clampValues() {
        if (this.preset() == null) {
            this.presetId = FireworkRegistry.all().isEmpty() ? "peony_red" : FireworkRegistry.all().get(0).id;
        }
        this.time = (int) Layer.clamp(this.time, 0, 36000);
        this.duration = (int) Layer.clamp(this.duration, 0, 800);
        this.offX = Layer.clamp(this.offX, -160, 160);
        this.offY = Layer.clamp(this.offY, -64, 160);
        this.offZ = Layer.clamp(this.offZ, -160, 160);
        this.launchX = Layer.clamp(this.launchX, -160, 160);
        this.launchY = Layer.clamp(this.launchY, -64, 160);
        this.launchZ = Layer.clamp(this.launchZ, -160, 160);
        this.spreadX = Layer.clamp(this.spreadX, 0, 64);
        this.spreadY = Layer.clamp(this.spreadY, 0, 64);
        this.spreadZ = Layer.clamp(this.spreadZ, 0, 64);
        this.scale = Layer.clamp(this.scale, 0.3, 5.0);
        if (this.text == null) {
            this.text = "";
        }
        if (this.text.length() > 24) {
            this.text = this.text.substring(0, 24);
        }
        if (this.colorFrames == null) {
            this.colorFrames = new ArrayList<>();
        }
        this.colorFrames.removeIf(frame -> frame == null);
        for (ColorFrame frame : this.colorFrames) {
            frame.at = Math.max(0f, Math.min(1f, frame.at));
            frame.rgb &= 0xFFFFFF;
        }
        this.colorFrames.sort(Comparator.comparingDouble(frame -> frame.at));
        while (this.colorFrames.size() > 5) {
            this.colorFrames.remove(this.colorFrames.size() - 1);
        }
        if (this.effects == null) {
            this.effects = new EffectParams();
        }
        this.effects.clampValues();
    }
}
