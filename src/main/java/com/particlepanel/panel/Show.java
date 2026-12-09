// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** A fireworks show: an ordered list of timed shots plus origin settings. */
public class Show {
    public int formatVersion = 1;
    public String name = "新烟花秀";
    public OriginMode originMode = OriginMode.MANUAL;
    public double manualX;
    public double manualY = 80;
    public double manualZ;
    public boolean loop;
    public boolean launchTrails = true;
    public boolean sounds = true;
    public List<Shot> shots = new ArrayList<>();

    public Show copy() {
        Show copy = new Show();
        copy.formatVersion = this.formatVersion;
        copy.name = this.name;
        copy.originMode = this.originMode;
        copy.manualX = this.manualX;
        copy.manualY = this.manualY;
        copy.manualZ = this.manualZ;
        copy.loop = this.loop;
        copy.launchTrails = this.launchTrails;
        copy.sounds = this.sounds;
        for (Shot shot : this.shots) {
            copy.shots.add(shot.copy());
        }
        return copy;
    }

    public void clampValues() {
        if (this.name == null || this.name.isBlank()) {
            this.name = "烟花秀";
        }
        if (this.originMode == null) {
            this.originMode = OriginMode.MANUAL;
        }
        if (this.shots == null) {
            this.shots = new ArrayList<>();
        }
        this.shots.removeIf(shot -> shot == null);
        for (Shot shot : this.shots) {
            shot.clampValues();
        }
        this.sort();
    }

    public void sort() {
        this.shots.sort(Comparator.comparingInt(shot -> shot.time));
    }

    public int durationTicks() {
        int max = 0;
        for (Shot shot : this.shots) {
            if (shot.enabled) {
                max = Math.max(max, shot.time);
            }
        }
        return Math.max(100, max + 120);
    }

    public int maxTime() {
        int max = 0;
        for (Shot shot : this.shots) {
            max = Math.max(max, shot.time);
        }
        return max;
    }

    /** Fills the show with a random but pleasant arrangement of shells. */
    public void autoArrange(int count, int durationTicks, Random random) {
        this.shots.clear();
        List<FireworkPreset> all = FireworkRegistry.all();
        if (all.isEmpty()) {
            return;
        }
        int duration = Math.max(100, durationTicks);
        for (int i = 0; i < count; i++) {
            Shot shot = new Shot();
            shot.presetId = all.get(random.nextInt(all.size())).id;
            double progress = (double) i / Math.max(1, count);
            shot.time = 10 + (int) (progress * (duration - 10)) + random.nextInt(8);
            shot.offX = (random.nextDouble() * 2.0 - 1.0) * 14.0;
            shot.offY = 4.0 + random.nextDouble() * 7.0;
            shot.offZ = (random.nextDouble() * 2.0 - 1.0) * 2.5;
            shot.scale = 3.0;
            shot.spreadX = 1.5 + random.nextDouble() * 2.5;
            shot.spreadY = 0.8 + random.nextDouble() * 1.8;
            shot.spreadZ = 0.8 + random.nextDouble() * 1.5;
            shot.launch = random.nextBoolean();
            shot.sound = true;
            shot.enabled = true;
            this.shots.add(shot);
        }
        this.sort();
    }

    public static Show sample() {
        Show show = new Show();
        show.name = "示例烟花秀";
        addShot(show, "peony_red", 0, -10, 2, 0);
        addShot(show, "chrysanthemum_gold", 36, 10, 4, 0);
        addShot(show, "heart_red", 72, 0, 7, 0);
        addShot(show, "star5_gold", 104, -15, 5, 2);
        addShot(show, "peony_blue", 136, 15, 6, -2);
        addShot(show, "galaxy_purple_cyan", 168, 0, 3, 0);
        addShot(show, "crown_silver", 200, -8, 8, -1);
        addShot(show, "double_burst_red_gold", 232, 8, 6, 1);
        show.sort();
        return show;
    }

    private static void addShot(Show show, String id, int time, double x, double y, double z) {
        Shot shot = new Shot(id, time);
        shot.offX = x;
        shot.offY = y;
        shot.offZ = z;
        shot.spreadX = 1.5;
        shot.spreadY = 1.0;
        shot.spreadZ = 1.0;
        show.shots.add(shot);
    }
}
