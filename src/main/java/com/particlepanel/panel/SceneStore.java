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
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

/** Saves and loads scenes as JSON files under {@code config/particlepanel/scenes}. */
public final class SceneStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private SceneStore() {
    }

    public static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve("particlepanel").resolve("scenes");
    }

    public static void ensureDir() {
        try {
            Files.createDirectories(dir());
        } catch (IOException ignored) {
            // The directory is created lazily again on save.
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
            // No scene directory yet.
        }
        Collections.sort(names);
        return names;
    }

    public static String sanitize(String name) {
        if (name == null || name.isBlank()) {
            return "scene";
        }
        String cleaned = name.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        if (cleaned.length() > 40) {
            cleaned = cleaned.substring(0, 40);
        }
        return cleaned.isBlank() ? "scene" : cleaned;
    }

    public static boolean save(Scene scene) {
        if (scene == null) {
            return false;
        }
        ensureDir();
        String fileName = sanitize(scene.name) + ".json";
        Path path = dir().resolve(fileName);
        try {
            Files.writeString(path, GSON.toJson(scene), StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static Scene load(String name) {
        Path path = dir().resolve(sanitize(name) + ".json");
        if (!Files.exists(path)) {
            return null;
        }
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            Scene scene = GSON.fromJson(json, Scene.class);
            if (scene == null) {
                return null;
            }
            scene.clampValues();
            return scene;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public static String describe() {
        return String.format(Locale.ROOT, "%s", dir().toAbsolutePath());
    }
}
