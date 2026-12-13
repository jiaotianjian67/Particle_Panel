// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel;

import com.mojang.blaze3d.platform.InputConstants;
import com.particlepanel.net.ShowPayload;
import com.particlepanel.panel.Show;
import com.particlepanel.panel.ShowCodec;
import com.particlepanel.panel.ShowRunner;
import com.particlepanel.ui.PanelScreen;
import com.particlepanel.ui.TutorialState;
import com.particlepanel.ui.WorkspaceState;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ParticlePanel client entrypoint.
 *
 * <p>Adds a configurable key binding (default: P) and the client command {@code /ppanel}
 * which both open the particle preset panel.</p>
 */
public final class ParticlePanelClient implements ClientModInitializer {
    public static final String MOD_ID = "particlepanel";
    public static final Logger LOGGER = LoggerFactory.getLogger("ParticlePanel");

    private static KeyMapping openKey;
    private static boolean openRequested;
    private static int openRequestTicks;
    private static boolean fireworksRequested;
    private static int fireworksRequestTicks;
    private static int firstRunTicks;
    private static boolean firstRunHandled;
    private static int reopenCooldownTicks;

    @Override
    public void onInitializeClient() {
        openKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.particlepanel.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P, KeyMapping.Category.MISC));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommands.literal("ppanel").executes(context -> {
                openPanel();
                return 1;
            }));
            dispatcher.register(ClientCommands.literal("fireworks").executes(context -> {
                openFireworks();
                return 1;
            }));
        });

        com.particlepanel.net.ShowRemote.register();
        ClientPlayNetworking.registerGlobalReceiver(ShowPayload.TYPE, (payload, context) -> {
            Show show = ShowCodec.fromJson(payload.json());
            if (show != null) {
                context.client().execute(() -> ShowRunner.playAt(show, context.client(),
                        new double[]{payload.x(), payload.y(), payload.z()}));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (reopenCooldownTicks > 0) {
                reopenCooldownTicks--;
                if (openKey != null) {
                    while (openKey.consumeClick()) {
                        // Drain buffered click from the key press that just closed the workspace.
                    }
                }
            } else if (openKey != null) {
                while (openKey.consumeClick()) {
                    if (client.screen == null) {
                        if (WorkspaceState.lastOpened() == WorkspaceState.Kind.FIREWORK) {
                            openFireworks();
                        } else {
                            openPanel();
                        }
                    }
                }
            }
            processOpenRequest(client);
            processFirstRun(client);
            com.particlepanel.viewport.EditorCamera.tick(client);
            com.particlepanel.panel.Runner.tick(client);
            if (client.level==null && ShowRunner.isPaused()) ShowRunner.stop();
            if (!ShowRunner.isHosted() && !ShowRunner.isPaused()) {
                com.particlepanel.panel.FireworkPhysicsEngine.tick(client);
                ShowRunner.tick(client);
            }
            com.particlepanel.net.ShowRemote.tick(client);

            com.particlepanel.dev.HostedTest.tick(client);
            com.particlepanel.dev.DevAutoTest.tick(client);
        });

        com.particlepanel.viewport.GizmoRenderer.register();
        LOGGER.info("[ParticlePanel] initialized");
    }

    /**
     * Requests the panel. The actual screen is installed on the next client tick so commands
     * typed into the chat (which still has its ChatScreen open while the command runs) work.
     */
    public static void openPanel() {
        if (Minecraft.getInstance() != null) {
            openRequested = true;
            openRequestTicks = 0;
        }
    }

    /** Requests the fireworks show editor (same deferred handling as the panel). */
    public static void openFireworks() {
        if (Minecraft.getInstance() != null) {
            fireworksRequested = true;
            fireworksRequestTicks = 0;
        }
    }

    /** Opens the tutorial once for brand-new users (after the world has settled). */
    private static void processFirstRun(Minecraft client) {
        if (firstRunHandled || client.player == null || client.level == null) {
            return;
        }
        if (client.screen != null) {
            firstRunTicks = 0;
            return;
        }
        if (++firstRunTicks < 80) {
            return;
        }
        firstRunHandled = true;
        if (!TutorialState.seen()) {
            TutorialState.markSeen();
            client.player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "[ParticlePanel] 首次使用提示：按 P 打开粒子面板，/fireworks 打开烟花秀；烟花秀里会自动开始交互式引导。"));
        }
    }

    private static void processOpenRequest(Minecraft client) {
        if (openRequested) {
            if (client.screen == null) {
                openRequested = false;
                WorkspaceState.setLastOpened(WorkspaceState.Kind.PARTICLE);
                client.setScreen(new PanelScreen());
            } else if (++openRequestTicks > 5) {
                // Some other screen is intentionally open; drop the request instead of popping it later.
                openRequested = false;
            }
        }
        if (fireworksRequested) {
            if (client.screen == null) {
                fireworksRequested = false;
                WorkspaceState.setLastOpened(WorkspaceState.Kind.FIREWORK);
                client.setScreen(new com.particlepanel.ui.FireworkScreen());
            } else if (++fireworksRequestTicks > 5) {
                fireworksRequested = false;
            }
        }
    }

    /** Returns true when {@code event} matches the user's configured open keybinding (default P). */
    public static boolean matchesOpenKey(KeyEvent event) {
        return openKey != null && event != null && openKey.matches(event);
    }

    /** Returns the human-readable display string for the user's configured open keybinding. */
    public static String openKeyDisplay() {
        return openKey == null ? "P" : openKey.getTranslatedKeyMessage().getString();
    }

    /** Suppresses immediate re-open when the user toggles the editor closed via the open key. */
    public static void markClosedByKey() {
        reopenCooldownTicks = 4;
        if (openKey != null) {
            while (openKey.consumeClick()) {
                // Drain buffered click.
            }
        }
    }

    /** Development helper: feeds a click through the real key mapping, exercising the tick handler. */
    public static void devSimulateKeyPress() {
        if (openKey != null) {
            KeyMapping.click(KeyMappingHelper.getBoundKeyOf(openKey));
        }
    }
}
