
package com.aashish.hookmc.client.network;

import com.aashish.hookmc.client.HookmcClient;
import com.aashish.hookmc.client.HookmcConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

public final class TelemetryService {

    private static final HttpClient HTTP_CLIENT =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

    private static final long SYNC_INTERVAL = 10_000L;

    private static long lastSyncTime = 0L;

    private static final AtomicBoolean UPLOAD_IN_PROGRESS =
            new AtomicBoolean(false);

    private TelemetryService() {
    }

    // -----------------------------------------
    // CLIENT TICK
    // -----------------------------------------

    public static void tick(Minecraft client) {

        if (client.player == null || client.level == null) {
            return;
        }

        String apiKey = HookmcConfig.getApiKey();
        String endpoint = HookmcConfig.getTelemetryEndpoint();

        if (apiKey == null || apiKey.isBlank()) {
            return;
        }

        if (endpoint == null || endpoint.isBlank()) {
            return;
        }

        long now = System.currentTimeMillis();

        if (now - lastSyncTime < SYNC_INTERVAL) {
            return;
        }

        if (!UPLOAD_IN_PROGRESS.compareAndSet(false, true)) {
            return;
        }

        lastSyncTime = now;

        try {
            LocalPlayer player = client.player;

            JsonObject json = new JsonObject();

            // ---------------------------------
            // CORE PLAYER INFORMATION
            // ---------------------------------

            json.addProperty(
                    "player_name",
                    player.getName().getString()
            );

            // ResourceKey.toString() is used as a
            // compatible fallback for the 26.3 API.
            json.addProperty(
                    "dimension",
                    client.level.dimension().toString()
            );

            json.addProperty(
                    "is_singleplayer",
                    client.hasSingleplayerServer()
            );

            JsonObject position = new JsonObject();

            position.addProperty("x", round(player.getX()));
            position.addProperty("y", round(player.getY()));
            position.addProperty("z", round(player.getZ()));

            json.add("position", position);

            // ---------------------------------
            // OPTIONAL PLAYER STATISTICS
            // ---------------------------------

            if (HookmcConfig.isTrackPlayerStats()) {

                JsonObject stats = new JsonObject();

                stats.addProperty("health", player.getHealth());
                stats.addProperty("max_health", player.getMaxHealth());
                stats.addProperty("armor", player.getArmorValue());

                stats.addProperty(
                        "food_level",
                        player.getFoodData().getFoodLevel()
                );

                stats.addProperty(
                        "saturation",
                        player.getFoodData().getSaturationLevel()
                );

                stats.addProperty(
                        "xp_level",
                        player.experienceLevel
                );

                stats.addProperty(
                        "score",
                        player.getScore()
                );

                json.add("player_stats", stats);
            }

            // ---------------------------------
            // OPTIONAL INVENTORY
            // ---------------------------------

            if (HookmcConfig.isTrackInventory()) {

                JsonArray inventory = new JsonArray();

                for (int slot = 0;
                     slot < player.getInventory().getContainerSize();
                     slot++) {

                    ItemStack stack =
                            player.getInventory().getItem(slot);

                    if (stack.isEmpty()) {
                        continue;
                    }

                    JsonObject item = new JsonObject();

                    item.addProperty("slot", slot);

                    item.addProperty(
                            "id",
                            BuiltInRegistries.ITEM
                                    .getKey(stack.getItem())
                                    .toString()
                    );

                    item.addProperty(
                            "name",
                            stack.getHoverName().getString()
                    );

                    item.addProperty(
                            "count",
                            stack.getCount()
                    );

                    inventory.add(item);
                }

                json.add("inventory", inventory);
            }

            // ---------------------------------
            // SEND DATA
            // ---------------------------------

            String payload = json.toString();

            Thread thread = new Thread(() -> {

                try {

                    HttpRequest request =
                            HttpRequest.newBuilder()
                                    .uri(URI.create(endpoint))
                                    .timeout(Duration.ofSeconds(15))
                                    .header(
                                            "Authorization",
                                            "Bearer " + apiKey
                                    )
                                    .header(
                                            "Content-Type",
                                            "application/json"
                                    )
                                    .header(
                                            "Accept",
                                            "application/json"
                                    )
                                    .POST(
                                            HttpRequest.BodyPublishers
                                                    .ofString(payload)
                                    )
                                    .build();

                    HttpResponse<String> response =
                            HTTP_CLIENT.send(
                                    request,
                                    HttpResponse.BodyHandlers.ofString()
                            );

                    if (response.statusCode() >= 200
                            && response.statusCode() < 300) {

                        HookmcClient.LOGGER.debug(
                                "Telemetry synced. HTTP {}",
                                response.statusCode()
                        );

                    } else {

                        HookmcClient.LOGGER.warn(
                                "Telemetry failed. HTTP {}: {}",
                                response.statusCode(),
                                response.body()
                        );
                    }

                } catch (Exception e) {

                    HookmcClient.LOGGER.error(
                            "Telemetry synchronization error.",
                            e
                    );

                } finally {

                    UPLOAD_IN_PROGRESS.set(false);
                }

            }, "hookmc-telemetry-thread");

            thread.setDaemon(true);
            thread.start();

        } catch (Exception e) {

            UPLOAD_IN_PROGRESS.set(false);

            HookmcClient.LOGGER.error(
                    "Failed to prepare telemetry.",
                    e
            );
        }
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
