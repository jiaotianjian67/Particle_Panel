// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Remembers whether the first-run tutorial has been shown. */
public final class TutorialState {
    private static Boolean seen;

    private TutorialState() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("particlepanel").resolve("tutorial_seen");
    }

    public static boolean guideSeen() {
        return Files.exists(FabricLoader.getInstance().getConfigDir()
                .resolve("particlepanel").resolve("guide_seen"));
    }

    public static void markGuideSeen() {
        try {
            Path path = FabricLoader.getInstance().getConfigDir()
                    .resolve("particlepanel").resolve("guide_seen");
            Files.createDirectories(path.getParent());
            Files.writeString(path, "1", StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // The guide stays available from the 教程 button.
        }
    }

    public static boolean seen() {
        if (seen == null) {
            seen = Files.exists(file());
        }
        return seen;
    }

    public static void markSeen() {
        seen = true;
        try {
            Path path = file();
            Files.createDirectories(path.getParent());
            Files.writeString(path, "1", StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // The tutorial can still be reopened from the 教程 buttons.
        }
    }
}
