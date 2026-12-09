// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

/** Saves and loads fireworks shows as JSON under {@code config/particlepanel/shows}. */
public final class ShowStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private ShowStore() {
    }

    public static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve("particlepanel").resolve("shows");
    }

    public static void ensureDir() {
        try {
            Files.createDirectories(dir());
        } catch (IOException ignored) {
            // Created lazily on the next save.
        }
    }

    public static List<String> list() {
        ensureDir();
        List<String> names = new ArrayList<>();
        try (Stream<Path> stream = Files.list(dir())) {
            stream.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .forEach(path -> {
                        String file = path.getFileName().toString();
                        names.add(file.substring(0, file.length() - 5));
                    });
        } catch (IOException ignored) {
            // No show directory yet.
        }
        Collections.sort(names);
        return names;
    }

    public static String sanitize(String name) {
        return SceneStore.sanitize(name);
    }

    public static boolean save(Show show) {
        if (show == null) {
            return false;
        }
        ensureDir();
        Path path = dir().resolve(sanitize(show.name) + ".json");
        try {
            Files.writeString(path, GSON.toJson(show), StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** A quick "temporary save" slot, separate from the named show list. */
    public static boolean stash(Show show) {
        if (show == null) {
            return false;
        }
        ensureDir();
        try {
            Files.writeString(stashPath(), GSON.toJson(show), StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static Show loadStash() {
        Path path = stashPath();
        if (!Files.exists(path)) {
            return null;
        }
        try {
            Show show = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), Show.class);
            if (show != null) {
                show.clampValues();
            }
            return show;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public static Path stashPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("particlepanel").resolve("stash.json");
    }

    /** Loads a show from an explicit JSON file or an exported folder (containing show.json). */
    public static Show loadFromPath(java.nio.file.Path path) {
        try {
            java.nio.file.Path file = java.nio.file.Files.isDirectory(path) ? path.resolve("show.json") : path;
            if (!java.nio.file.Files.exists(file)) {
                return null;
            }
            String json = java.nio.file.Files.readString(file, StandardCharsets.UTF_8);
            return ShowCodec.fromJson(json);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public static Show load(String name) {
        Path path = dir().resolve(sanitize(name) + ".json");
        if (!Files.exists(path)) {
            return null;
        }
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            Show show = GSON.fromJson(json, Show.class);
            if (show == null) {
                return null;
            }
            show.clampValues();
            return show;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
