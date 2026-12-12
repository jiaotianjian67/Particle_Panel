// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.render;

import org.joml.Quaternionf;

/** Scratch quaternion holder and toggle for Phase B extraction &amp; tick fast paths. */
public final class ParticleExtractFast {
    public static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("particlepanel.optV5B", "true"));
    private static final Quaternionf SCRATCH = new Quaternionf();

    private ParticleExtractFast() {}

    public static Quaternionf scratchQuat() {
        return SCRATCH;
    }
}
