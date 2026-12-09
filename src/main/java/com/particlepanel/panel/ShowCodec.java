// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * JSON / gzip / base64 codec for shows, shared by the client exporter and the server command.
 * Contains no client-only classes so it is safe on a dedicated server.
 */
public final class ShowCodec {
    private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();

    private ShowCodec() {
    }

    public static String pretty(Show show) {
        return PRETTY.toJson(show);
    }

    public static String compact(Show show) {
        return COMPACT.toJson(show);
    }

    public static Show fromJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            Show show = COMPACT.fromJson(json, Show.class);
            if (show != null) {
                show.clampValues();
            }
            return show;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Compresses a show into a compact base64 string that fits into a command block. */
    public static String encode(Show show) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (GZIPOutputStream gzip = new GZIPOutputStream(bytes)) {
                gzip.write(compact(show).getBytes(StandardCharsets.UTF_8));
            }
            return Base64.getEncoder().encodeToString(bytes.toByteArray());
        } catch (IOException e) {
            return "";
        }
    }

    public static Show decode(String data) {
        if (data == null || data.isBlank()) {
            return null;
        }
        try {
            byte[] compressed = Base64.getDecoder().decode(data.trim());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = gzip.read(buffer)) > 0) {
                    out.write(buffer, 0, read);
                }
            }
            return fromJson(out.toString(StandardCharsets.UTF_8));
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }
}
