package com.morechest.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.Expose;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Mod configuration loaded from config/morechest.json.
 * Controls capacity limits, double-chest behavior, upgrades, and explosion protection.
 */
public class ModConfig {

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .excludeFieldsWithoutExposeAnnotation()
            .create();

    private static ModConfig INSTANCE = new ModConfig();

    // ========== Config Fields ==========

    @Expose public int maxCapacity = 256;
    @Expose public boolean allowDoubleChest = true;
    @Expose public boolean allowUpgrades = true;
    @Expose public boolean explosionProtection = false;

    // ========== Singleton ==========

    public static ModConfig getInstance() {
        return INSTANCE;
    }

    // ========== Load / Save ==========

    /**
     * Load config from the given directory (typically ./config/).
     * If the file doesn't exist, creates one with default values.
     */
    public static void load(Path configDir) {
        Path configFile = configDir.resolve("morechest.json");

        if (Files.exists(configFile)) {
            try (Reader reader = Files.newBufferedReader(configFile)) {
                INSTANCE = GSON.fromJson(reader, ModConfig.class);
            } catch (IOException e) {
                System.err.println("[MoreChestPlus] Failed to load config: " + e.getMessage());
            }
        }

        // Always save to ensure new fields are written
        save(configDir);
    }

    /**
     * Write the current config to disk.
     */
    public static void save(Path configDir) {
        Path configFile = configDir.resolve("morechest.json");
        try {
            Files.createDirectories(configDir);
            try (Writer writer = Files.newBufferedWriter(configFile)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (IOException e) {
            System.err.println("[MoreChestPlus] Failed to save config: " + e.getMessage());
        }
    }
}
