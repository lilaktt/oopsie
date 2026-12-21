package net.lilaktt.oopsie;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance;

    public boolean enabled = true;
    public boolean sound = true;
    public int caught = 0;
    private Map<String, Boolean> guards = new TreeMap<>();

    public static Config get() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static void reset() {
        instance = new Config();
    }

    public boolean on(Guard guard) {
        return enabled && set(guard);
    }

    public boolean set(Guard guard) {
        return guards.getOrDefault(guard.key(), true);
    }

    public void set(Guard guard, boolean value) {
        guards.put(guard.key(), value);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("oopsie.json");
    }

    private static void load() {
        instance = new Config();
        if (!Files.isRegularFile(file())) {
            return;
        }
        try {
            Config read = GSON.fromJson(Files.readString(file()), Config.class);
            if (read != null) {
                if (read.guards == null) {
                    read.guards = new TreeMap<>();
                }
                read.guards.values().removeIf(value -> value == null);
                instance = read;
            }
        } catch (IOException | RuntimeException e) {
            Oopsie.LOG.warn("Could not read {}, using defaults", file(), e);
        }
    }

    public void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(this));
        } catch (IOException e) {
            Oopsie.LOG.warn("Could not save {}", file(), e);
        }
    }
}
