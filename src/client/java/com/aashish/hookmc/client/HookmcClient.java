
package com.aashish.hookmc.client;

import com.aashish.hookmc.client.network.CommandManager;
import com.aashish.hookmc.client.network.UploadService;
import com.aashish.hookmc.client.network.TelemetryService;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HookmcClient implements ClientModInitializer {

    public static final Logger LOGGER =
            LoggerFactory.getLogger("hookmc");

    private static KeyMapping uploadKey;

    @Override
    public void onInitializeClient() {

        // -----------------------------------------
        // LOAD CONFIGURATION
        // -----------------------------------------

        HookmcConfig.load();

        LOGGER.info("Initializing HookMC for Minecraft 26.3");

        // -----------------------------------------
        // REGISTER COMMANDS
        // -----------------------------------------

        CommandManager.register();

        // -----------------------------------------
        // REGISTER KEYBINDING CATEGORY
        // -----------------------------------------

        KeyMapping.Category category =
                KeyMapping.Category.register(
                        Identifier.fromNamespaceAndPath(
                                "hookmc",
                                "general"
                        )
                );

        // -----------------------------------------
        // SCREENSHOT UPLOAD KEY (U)
        // -----------------------------------------

        uploadKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "key.hookmc.upload",
                        InputConstants.Type.KEYBOARD,
                        InputConstants.KEY_U,
                        category
                )
        );

        // -----------------------------------------
        // CLIENT TICK HANDLER
        // -----------------------------------------

        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            // Automatic telemetry synchronization.
            // TelemetryService handles its own interval
            // and background HTTP requests.
            TelemetryService.tick(client);

            // Manual screenshot upload.
            while (uploadKey.consumeClick()) {

                if (client.player == null || client.level == null) {
                    continue;
                }

                client.player.sendSystemMessage(
                        Component.literal(
                                "§b[HookMC] Uploading latest screenshot..."
                        )
                );

                Thread uploadThread = new Thread(
                        () -> UploadService.uploadLatestScreenshot(
                                client.gameDirectory.toPath(),
                                client
                        ),
                        "hookmc-upload-thread"
                );

                uploadThread.setDaemon(true);
                uploadThread.start();
            }
        });

        LOGGER.info(
                "HookMC initialized successfully. Press U to upload screenshots."
        );
    }
}
