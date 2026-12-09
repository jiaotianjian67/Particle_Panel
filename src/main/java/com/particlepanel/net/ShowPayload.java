// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.net;

import java.nio.charset.StandardCharsets;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server-to-client show replay packet.
 *
 * <p>The whole show is sent as gzip+base64 JSON so a command block only needs
 * {@code /ppanelplay <data>}. Clients then play the show at the position of the command block.</p>
 */
public record ShowPayload(String json, double x, double y, double z) implements CustomPacketPayload {
    public static final Type<ShowPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("particlepanel", "play_show"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShowPayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUtf(payload.json, 4_000_000);
                buf.writeDouble(payload.x);
                buf.writeDouble(payload.y);
                buf.writeDouble(payload.z);
            },
            buf -> new ShowPayload(buf.readUtf(4_000_000), buf.readDouble(), buf.readDouble(), buf.readDouble()));

    public ShowPayload {
        if (json == null) {
            json = "";
        }
    }

    public byte[] bytes() {
        return this.json.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public Type<ShowPayload> type() {
        return TYPE;
    }
}
