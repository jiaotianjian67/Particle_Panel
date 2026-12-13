// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

/** Persisted, user-rebindable editor shortcuts. */
public final class ShortcutConfig {
    public static final String[] ACTIONS = {"delete", "copy", "paste", "duplicate", "save", "undo", "redo", "play"};
    public static final String[] LABELS = {"删除镜头", "复制镜头", "粘贴镜头", "再制镜头", "保存", "撤销", "重做", "播放/暂停/继续"};
    private static final int[] DEFAULT_KEYS = {
            GLFW.GLFW_KEY_DELETE, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_D,
            GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_Y, GLFW.GLFW_KEY_SPACE
    };
    private static final boolean[] DEFAULT_CTRL = {false, true, true, true, true, true, true, false};
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ShortcutConfig instance;

    private final Map<String, int[]> bindings = new LinkedHashMap<>();

    private ShortcutConfig() {
        for (int i = 0; i < ACTIONS.length; i++) {
            this.bindings.put(ACTIONS[i], new int[]{DEFAULT_KEYS[i], DEFAULT_CTRL[i] ? 1 : 0});
        }
        load();
    }

    public static ShortcutConfig get() {
        if (instance == null) {
            instance = new ShortcutConfig();
        }
        return instance;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("particlepanel").resolve("shortcuts.json");
    }

    private void load() {
        try {
            Path path = file();
            if (!Files.exists(path)) {
                return;
            }
            Map<String, int[]> saved = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8),
                    GSON_TYPE);
            if (saved != null) {
                for (Map.Entry<String, int[]> entry : saved.entrySet()) {
                    if (this.bindings.containsKey(entry.getKey()) && entry.getValue() != null && entry.getValue().length >= 2) {
                        this.bindings.put(entry.getKey(), new int[]{entry.getValue()[0], entry.getValue()[1]});
                    }
                }
            }
        } catch (IOException | RuntimeException ignored) {
            // Defaults are fine.
        }
    }

    private static final java.lang.reflect.Type GSON_TYPE =
            new com.google.gson.reflect.TypeToken<Map<String, int[]>>() {
            }.getType();

    public void save() {
        try {
            Path path = file();
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this.bindings, GSON_TYPE), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // Non-fatal.
        }
    }

    public boolean matches(String action, int key, int modifiers) {
        int[] binding = this.bindings.get(action);
        if (binding == null) {
            return false;
        }
        boolean ctrl = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
        return binding[0] == key && (binding[1] != 0) == ctrl;
    }

    public void bind(String action, int key, boolean ctrl) {
        this.bindings.put(action, new int[]{key, ctrl ? 1 : 0});
        save();
    }

    public int key(String action) {
        int[] binding = this.bindings.get(action);
        return binding == null ? -1 : binding[0];
    }

    public boolean ctrl(String action) {
        int[] binding = this.bindings.get(action);
        return binding != null && binding[1] != 0;
    }

    public String display(String action) {
        int[] binding = this.bindings.get(action);
        if (binding == null) {
            return "?";
        }
        String keyName = GLFW.glfwGetKeyName(binding[0], 0);
        if (keyName == null) {
            keyName = switch (binding[0]) {
                case GLFW.GLFW_KEY_DELETE -> "Delete";
                case GLFW.GLFW_KEY_SPACE -> "Space";
                case GLFW.GLFW_KEY_ENTER -> "Enter";
                case GLFW.GLFW_KEY_TAB -> "Tab";
                case GLFW.GLFW_KEY_ESCAPE -> "Esc";
                case GLFW.GLFW_KEY_LEFT -> "Left";
                case GLFW.GLFW_KEY_RIGHT -> "Right";
                case GLFW.GLFW_KEY_UP -> "Up";
                case GLFW.GLFW_KEY_DOWN -> "Down";
                default -> "Key " + binding[0];
            };
        }
        return (binding[1] != 0 ? "Ctrl+" : "") + keyName.toUpperCase();
    }
}
