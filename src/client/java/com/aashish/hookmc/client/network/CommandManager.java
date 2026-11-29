
package com.aashish.hookmc.client.network;

import com.aashish.hookmc.client.HookmcConfig;

import com.mojang.brigadier.arguments.StringArgumentType;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;

import net.minecraft.network.chat.Component;

public class CommandManager {

    public static void register() {

        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess) -> {

                    dispatcher.register(
                            ClientCommands.literal("hookmc")

                                    // --------------------------------
                                    // SET API KEY
                                    // /hookmc setkey <key>
                                    // --------------------------------

                                    .then(
                                            ClientCommands.literal("setkey")
                                                    .then(
                                                            ClientCommands.argument(
                                                                    "key",
                                                                    StringArgumentType.greedyString()
                                                            ).executes(context -> {

                                                                String key =
                                                                        StringArgumentType.getString(
                                                                                context, "key"
                                                                        ).trim();

                                                                if (key.isBlank()) {

                                                                    context.getSource().sendFeedback(
                                                                            Component.literal(
                                                                                    "§c[HookMC] API key cannot be empty!"
                                                                            )
                                                                    );

                                                                    return 0;
                                                                }

                                                                HookmcConfig.setApiKey(key);

                                                                context.getSource().sendFeedback(
                                                                        Component.literal(
                                                                                "§a[HookMC] API key saved successfully!"
                                                                        )
                                                                );

                                                                context.getSource().sendFeedback(
                                                                        Component.literal(
                                                                                "§7API: " +
                                                                                        HookmcConfig.getApiBaseUrl()
                                                                        )
                                                                );

                                                                return 1;
                                                            })
                                                    )
                                    )

                                    // --------------------------------
                                    // LOCAL CONFIG STATUS
                                    // /hookmc status
                                    // --------------------------------

                                    .then(
                                            ClientCommands.literal("status")
                                                    .executes(context -> {

                                                        String apiKey =
                                                                HookmcConfig.getApiKey();

                                                        boolean configured =
                                                                apiKey != null &&
                                                                        !apiKey.isBlank();

                                                        context.getSource().sendFeedback(
                                                                Component.literal(
                                                                        configured
                                                                                ? "§a[HookMC] API key configured."
                                                                                : "§e[HookMC] No API key configured."
                                                                )
                                                        );

                                                        context.getSource().sendFeedback(
                                                                Component.literal(
                                                                        "§7API Base: " +
                                                                                HookmcConfig.getApiBaseUrl()
                                                                )
                                                        );

                                                        context.getSource().sendFeedback(
                                                                Component.literal(
                                                                        "§7Telemetry: " +
                                                                                HookmcConfig.getTelemetryEndpoint()
                                                                )
                                                        );

                                                        context.getSource().sendFeedback(
                                                                Component.literal(
                                                                        "§7Status API: " +
                                                                                HookmcConfig.getStatusEndpoint()
                                                                )
                                                        );

                                                        context.getSource().sendFeedback(
                                                                Component.literal(
                                                                        "§7Screenshot API: " +
                                                                                HookmcConfig.getEndpointUrl()
                                                                )
                                                        );

                                                        context.getSource().sendFeedback(
                                                                Component.literal(
                                                                        "§7Telemetry: Automatic 10-second sync"
                                                                )
                                                        );

                                                        context.getSource().sendFeedback(
                                                                Component.literal(
                                                                        "§7Authentication: " +
                                                                                (configured ? "Bearer key configured" : "Not configured")
                                                                )
                                                        );

                                                        return 1;
                                                    })
                                    )

                                    // --------------------------------
                                    // CLEAR API KEY
                                    // /hookmc clear
                                    // --------------------------------

                                    .then(
                                            ClientCommands.literal("clear")
                                                    .executes(context -> {

                                                        HookmcConfig.setApiKey("");

                                                        context.getSource().sendFeedback(
                                                                Component.literal(
                                                                        "§e[HookMC] API key cleared."
                                                                )
                                                        );

                                                        return 1;
                                                    })
                                    )
                    );
                }
        );
    }
}
