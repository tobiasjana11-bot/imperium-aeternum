package com.imperium.aeternum.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.imperium.aeternum.ImperiumMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persistent JSON configuration for IMPERIUM: AETERNUM (config/imperium_aeternum.json).
 * Editable live in-game via the Imperium Settings GUI ([O] or Cursus Honorum button).
 */
public final class ImperiumConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ImperiumConfig instance;

    public double gloriaXpMultiplier = 1.0;
    public int arenaExtraMobs = 0;
    public boolean enableFactionWarfare = true;
    public boolean giveStarterCodex = true;
    public boolean enableCustomSounds = true;

    public static ImperiumConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("imperium_aeternum.json");
    }

    public static ImperiumConfig load() {
        Path path = configPath();
        if (Files.exists(path)) {
            try {
                ImperiumConfig cfg = GSON.fromJson(Files.readString(path), ImperiumConfig.class);
                if (cfg != null) return cfg;
            } catch (Exception e) {
                ImperiumMod.LOGGER.warn("Failed to read imperium_aeternum.json, using defaults.", e);
            }
        }
        ImperiumConfig fresh = new ImperiumConfig();
        fresh.save();
        return fresh;
    }

    public void save() {
        try {
            Path path = configPath();
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this));
        } catch (IOException e) {
            ImperiumMod.LOGGER.error("Failed to save imperium_aeternum.json", e);
        }
    }
}
