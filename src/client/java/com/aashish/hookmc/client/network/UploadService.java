package com.aashish.hookmc.client.network;

import com.aashish.hookmc.client.HookmcClient;
import com.aashish.hookmc.client.HookmcConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.io.File;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Comparator;

public class UploadService {

    private static final HttpClient HTTP_CLIENT =
            HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();

    public static void uploadLatestScreenshot(
            Path gameDirectory,
            Minecraft client
    ) {

        try {
            String apiToken = HookmcConfig.getApiKey();

            if (apiToken == null || apiToken.isBlank()) {
                notifyPlayer(client,
                        "§c[HookMC] API key missing! Use /hookmc setkey <key>");
                return;
            }

            String endpointUrl = HookmcConfig.getEndpointUrl();

            if (endpointUrl == null || endpointUrl.isBlank()) {
                notifyPlayer(client,
                        "§c[HookMC] Screenshot endpoint is not configured!");
                return;
            }

            Path screenshotsDirectory =
                    gameDirectory.resolve("screenshots");

            if (!Files.exists(screenshotsDirectory)) {
                notifyPlayer(client,
                        "§c[HookMC] Screenshots directory not found!");
                return;
            }

            File latestFile;

            try (var files = Files.list(screenshotsDirectory)) {

                latestFile = files
                        .filter(path -> path.getFileName()
                                .toString().toLowerCase()
                                .endsWith(".png"))
                        .filter(Files::isRegularFile)
                        .max(Comparator.comparingLong(path -> {
                            try {
                                return Files.getLastModifiedTime(path)
                                        .toMillis();
                            } catch (Exception e) {
                                return 0L;
                            }
                        }))
                        .map(Path::toFile)
                        .orElse(null);
            }

            if (latestFile == null || !latestFile.exists()) {
                notifyPlayer(client,
                        "§c[HookMC] No screenshots found!");
                return;
            }

            byte[] imageBytes =
                    Files.readAllBytes(latestFile.toPath());

            // Send raw binary PNG data directly (matching worker request.arrayBuffer())
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpointUrl))
                    .timeout(Duration.ofSeconds(60))
                    .header("Authorization", "Bearer " + apiToken)
                    .header("Accept", "application/json")
                    .header("Content-Type", "image/png")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(imageBytes))
                    .build();

            HttpResponse<String> response =
                    HTTP_CLIENT.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            if (response.statusCode() >= 200
                    && response.statusCode() < 300) {

                HookmcClient.LOGGER.info(
                        "Screenshot uploaded: {}",
                        response.body()
                );

                notifyPlayer(client,
                        "§a[HookMC] Screenshot uploaded successfully!");

            } else {

                HookmcClient.LOGGER.warn(
                        "Screenshot upload failed. HTTP {}: {}",
                        response.statusCode(),
                        response.body()
                );

                notifyPlayer(client,
                        "§c[HookMC] Upload failed! HTTP "
                                + response.statusCode());
            }

        } catch (Exception e) {

            HookmcClient.LOGGER.error(
                    "Screenshot upload error.",
                    e
            );

            notifyPlayer(client,
                    "§c[HookMC] Upload error: " + e.getMessage());
        }
    }

    private static void notifyPlayer(
            Minecraft client,
            String message
    ) {

        client.execute(() -> {
            if (client.player != null) {
                client.player.sendSystemMessage(
                        Component.literal(message)
                );
            }
        });
    }
}