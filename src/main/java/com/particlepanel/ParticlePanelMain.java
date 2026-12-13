// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.particlepanel.net.ShowPayload;
import com.particlepanel.panel.Show;
import com.particlepanel.panel.ShowCodec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint: registers the show payload and the {@code /ppanelplay <base64>} command.
 * The command decodes the show and broadcasts it to clients; particles are spawned client-side.
 */
public final class ParticlePanelMain implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("ParticlePanel");

    @Override
    public void onInitialize() {
        com.particlepanel.net.ShowHost.register();
        PayloadTypeRegistry.clientboundPlay().registerLarge(ShowPayload.TYPE, ShowPayload.CODEC, 4_000_000);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("ppanelplay")
                        .requires(source -> source.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS)))
                        .then(Commands.argument("data", StringArgumentType.greedyString())
                                .executes(context -> {
                                    String data = StringArgumentType.getString(context, "data");
                                    Show show = ShowCodec.decode(data);
                                    if (show == null) {
                                        context.getSource().sendFailure(Component.literal("ParticlePanel: 无法解析烟花秀数据"));
                                        return 0;
                                    }
                                    Vec3 pos = context.getSource().getPosition();
                                    ShowPayload payload = new ShowPayload(ShowCodec.compact(show), pos.x, pos.y + 1.0, pos.z);
                                    int sent = 0;
                                    for (ServerPlayer player : context.getSource().getServer().getPlayerList().getPlayers()) {
                                        if (ServerPlayNetworking.canSend(player, ShowPayload.TYPE)) {
                                            ServerPlayNetworking.send(player, payload);
                                            sent++;
                                        }
                                    }
                                    LOGGER.info("[ParticlePanel] replayed '{}' ({} shots) to {} client(s) at {}, {}, {}",
                                            show.name, show.shots.size(), sent, pos.x, pos.y, pos.z);
                                    return sent > 0 ? 1 : 0;
                                }))));
        LOGGER.info("[ParticlePanel] common entrypoint ready (/ppanelplay)");
    }
}
