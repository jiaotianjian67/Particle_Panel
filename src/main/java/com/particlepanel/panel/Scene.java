// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.ArrayList;
import java.util.List;

/** A combination of particle layers plus the origin settings. */
public class Scene {
    public int formatVersion = 1;
    public String name = "我的场景";
    public OriginMode originMode = OriginMode.PLAYER;
    public double manualX;
    public double manualY = 64.0;
    public double manualZ;
    public boolean loop;
    public int loopInterval = 60;
    public List<Layer> layers = new ArrayList<>();

    public Scene copy() {
        Scene copy = new Scene();
        copy.formatVersion = this.formatVersion;
        copy.name = this.name;
        copy.originMode = this.originMode;
        copy.manualX = this.manualX;
        copy.manualY = this.manualY;
        copy.manualZ = this.manualZ;
        copy.loop = this.loop;
        copy.loopInterval = this.loopInterval;
        for (Layer layer : this.layers) {
            copy.layers.add(layer.copy());
        }
        return copy;
    }

    public void clampValues() {
        if (this.name == null) {
            this.name = "场景";
        }
        if (this.originMode == null) {
            this.originMode = OriginMode.PLAYER;
        }
        if (this.layers == null) {
            this.layers = new ArrayList<>();
        }
        this.loopInterval = (int) Layer.clamp(this.loopInterval, 10, 1200);
        for (Layer layer : this.layers) {
            if (layer != null) {
                layer.clampValues();
            }
        }
        this.layers.removeIf(layer -> layer == null);
    }

    public int totalParticles() {
        int total = 0;
        for (Layer layer : this.layers) {
            if (layer.enabled) {
                total += Math.max(0, layer.count);
            }
        }
        return total;
    }
}
