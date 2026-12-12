// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

/** Fast Mixin accessor on {@code DustParticleBase} to update animated sprite age without calling super.tick(). */
public interface DustSpriteAccess {
    void particlepanel$updateDustSprite();
}
