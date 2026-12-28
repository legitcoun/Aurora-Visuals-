package dev.aurora;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    public Map<String, Boolean> modules = new HashMap<>();
    /** HUD position as a fraction of the screen: {x, y}. */
    public Map<String, float[]> positions = new HashMap<>();
    /** Menu category panels, pixel positions. */
    public Map<String, int[]> panels = new HashMap<>();
    public Map<String, Float> scales = new HashMap<>();
    public Map<String, Float> opacities = new HashMap<>();
    /** Per HUD element; 0 or missing means the default colour. */
    public Map<String, Integer> textColors = new HashMap<>();
    public Map<String, Integer> bgColors = new HashMap<>();
    public Map<String, Float> bgAlphas = new HashMap<>();
    public Map<String, Float> textAlphas = new HashMap<>();
    public boolean gui3d = false;
    public int theme = 0;
    public int lyricsOffsetMs = 0;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("auroravisuals.json");
    }

    public static Config get() {
        if (instance == null) {
            try {
                if (Files.exists(file())) instance = GSON.fromJson(Files.readString(file()), Config.class);
            } catch (Exception e) {
                Aurora.LOG.warn("Could not read config, using defaults", e);
            }
            if (instance == null) instance = new Config();
        }
        return instance;
    }

    private static Path profileDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("auroravisuals-configs");
    }

    private static Path profile(String name) {
        return profileDir().resolve(name + ".json");
    }

    public static java.util.List<String> profiles() {
        try (var files = Files.list(profileDir())) {
            return files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - 5)).sorted().toList();
        } catch (IOException e) {
            return java.util.List.of();
        }
    }

    public static void saveProfile(String name) {
        String safe = name.replaceAll("[^a-zA-Z0-9_-]", "_");
        if (safe.isEmpty()) return;
        try {
            Files.createDirectories(profileDir());
            Files.writeString(profile(safe), GSON.toJson(get()));
        } catch (IOException e) {
            Aurora.LOG.warn("Could not save profile", e);
        }
    }

    public static void loadProfile(String name) {
        try {
            Config loaded = GSON.fromJson(Files.readString(profile(name)), Config.class);
            if (loaded != null) {
                instance = loaded;
                save();
            }
        } catch (Exception e) {
            Aurora.LOG.warn("Could not load profile", e);
        }
    }

    public static void deleteProfile(String name) {
        try {
            Files.deleteIfExists(profile(name));
        } catch (IOException e) {
            Aurora.LOG.warn("Could not delete profile", e);
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(get()));
        } catch (IOException e) {
            Aurora.LOG.warn("Could not save config", e);
        }
    }
}
