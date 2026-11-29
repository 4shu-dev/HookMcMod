package com.aashish.hookmc.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class HookmcConfig {

    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().create();

    private static final Path CONFIG_PATH =
            FabricLoader.getInstance()
                    .getConfigDir()
                    .resolve("hookmc.json");

    private static final String DEFAULT_API_BASE =
            "https://api.hookmc.4shu.dev";

    // Screenshot upload endpoint
    private static final String DEFAULT_UPLOAD_ENDPOINT =
            DEFAULT_API_BASE + "/api/v1/upload-screenshot";

    // Old hostname retained only for config migration
    private static final String LEGACY_OLD_UPLOAD_ENDPOINT =
            "https://hookmc.4shu.dev/api/v1/upload-screenshot";

    public static class Data {

        public String apiKey = "";

        public String apiBaseUrl = DEFAULT_API_BASE;

        // Backward compatibility with UploadService
        public String endpointUrl = DEFAULT_UPLOAD_ENDPOINT;

        // -----------------------------------------
        // CUSTOMIZABLE TELEMETRY DATA TOGGLES
        // -----------------------------------------
        public boolean trackPlayerStats = true;
        public boolean trackInventory = true;
        public boolean trackAchievements = true;
        public boolean trackWorldStats = true;
    }

    private static Data data = new Data();

    // -----------------------------------------
    // LOAD CONFIGURATION
    // -----------------------------------------

    public static void load() {

        if (!Files.exists(CONFIG_PATH)) {
            save();
            return;
        }

        try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {

            Data loaded = GSON.fromJson(reader, Data.class);

            if (loaded != null) {
                data = loaded;
            }

            if (data.apiKey == null) {
                data.apiKey = "";
            }

            if (data.apiBaseUrl == null ||
                    data.apiBaseUrl.isBlank()) {

                data.apiBaseUrl = DEFAULT_API_BASE;
            }

            data.apiBaseUrl = normalizeBaseUrl(data.apiBaseUrl);

            // Migrate old screenshot endpoint automatically
            if (data.endpointUrl == null ||
                    data.endpointUrl.isBlank() ||
                    data.endpointUrl.equalsIgnoreCase(
                            LEGACY_OLD_UPLOAD_ENDPOINT)) {

                data.endpointUrl = DEFAULT_UPLOAD_ENDPOINT;
            }

            save();

            HookmcClient.LOGGER.info(
                    "HookMC configuration loaded."
            );

        } catch (Exception e) {

            HookmcClient.LOGGER.error(
                    "Failed to load HookMC configuration.", e
            );
        }
    }

    // -----------------------------------------
    // SAVE CONFIGURATION
    // -----------------------------------------

    public static void save() {

        try {

            Files.createDirectories(CONFIG_PATH.getParent());

            try (Writer writer =
                         Files.newBufferedWriter(CONFIG_PATH)) {

                GSON.toJson(data, writer);
            }

        } catch (Exception e) {

            HookmcClient.LOGGER.error(
                    "Failed to save HookMC configuration.", e
            );
        }
    }

    // -----------------------------------------
    // API KEY
    // -----------------------------------------

    public static String getApiKey() {
        return data.apiKey;
    }

    public static void setApiKey(String key) {

        data.apiKey = key == null ? "" : key.trim();

        save();
    }

    // -----------------------------------------
    // API BASE URL
    // -----------------------------------------

    public static String getApiBaseUrl() {
        return normalizeBaseUrl(data.apiBaseUrl);
    }

    public static void setApiBaseUrl(String url) {

        if (url == null || url.isBlank()) {
            return;
        }

        data.apiBaseUrl = normalizeBaseUrl(url);

        save();
    }

    private static String normalizeBaseUrl(String url) {

        String normalized = url.trim();

        while (normalized.endsWith("/")) {
            normalized = normalized.substring(
                    0, normalized.length() - 1
            );
        }

        return normalized;
    }

    // -----------------------------------------
    // TELEMETRY API
    // -----------------------------------------

    public static String getTelemetryEndpoint() {

        return getApiBaseUrl() + "/api/v1/telemetry";
    }

    // -----------------------------------------
    // PLAYER STATUS API
    // -----------------------------------------

    public static String getStatusEndpoint() {

        return getApiBaseUrl() + "/api/v1/status";
    }

    // -----------------------------------------
    // PERSONALIZED KEY API
    // -----------------------------------------

    public static String getPersonalisedKeyEndpoint() {

        return getApiBaseUrl() + "/api/personalised-key";
    }

    // -----------------------------------------
    // SCREENSHOT UPLOAD API
    // -----------------------------------------

    public static String getEndpointUrl() {
        return data.endpointUrl;
    }

    public static void setEndpointUrl(String url) {

        if (url == null || url.isBlank()) {
            return;
        }

        data.endpointUrl = url.trim();

        save();
    }

    // -----------------------------------------
    // TELEMETRY DATA TOGGLE GETTERS/SETTERS
    // -----------------------------------------

    public static boolean isTrackPlayerStats() {
        return data.trackPlayerStats;
    }

    public static void setTrackPlayerStats(boolean track) {
        data.trackPlayerStats = track;
        save();
    }

    public static boolean isTrackInventory() {
        return data.trackInventory;
    }

    public static void setTrackInventory(boolean track) {
        data.trackInventory = track;
        save();
    }

    public static boolean isTrackAchievements() {
        return data.trackAchievements;
    }

    public static void setTrackAchievements(boolean track) {
        data.trackAchievements = track;
        save();
    }

    public static boolean isTrackWorldStats() {
        return data.trackWorldStats;
    }

    public static void setTrackWorldStats(boolean track) {
        data.trackWorldStats = track;
        save();
    }
}