// SPDX-License-Identifier: GPL-3.0-only
package com.particlepanel.panel;

import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;

/** Optional Iris API bridge. Refresh once per render-thread client tick, not per particle. */
public final class FireworkShaderState {
    private static Object irisApi;
    private static Method shaderPackInUse;
    private static boolean active;

    static {
        if (FabricLoader.getInstance().isModLoaded("iris")) {
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = api.getMethod("getInstance").invoke(null);
                shaderPackInUse = api.getMethod("isShaderPackInUse");
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // Iris is optional.
            }
        }
    }

    private FireworkShaderState() {}

    static void refresh() {
        if (shaderPackInUse == null) return;
        try {
            active = Boolean.TRUE.equals(shaderPackInUse.invoke(irisApi));
        } catch (ReflectiveOperationException | LinkageError ignored) {
            active = false;
            shaderPackInUse = null;
        }
    }

    public static boolean active() {
        return active;
    }
}
