package com.emberstudio;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** All saved choices, in config/emberstudio.properties. */
public final class Config {
    private static final Properties P = new Properties();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("emberstudio.properties");

    public static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("emberstudio");
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try (var in = Files.newBufferedReader(FILE)) {
            P.load(in);
        } catch (IOException | IllegalArgumentException ignored) {
            // broken file: start with defaults
        }
    }

    public static void save() {
        try (var out = Files.newBufferedWriter(FILE)) {
            P.store(out, "Ember Studio");
        } catch (IOException ignored) {
            // settings stay for this session only
        }
    }

    public static String get(String key, String fallback) {
        return P.getProperty(key, fallback);
    }

    public static void set(String key, String value) {
        if (value == null) P.remove(key);
        else P.setProperty(key, value);
        save();
    }

    public static boolean on(String key) {
        return Boolean.parseBoolean(get(key, "true"));
    }

    public static float number(String key, float fallback) {
        try {
            return Float.parseFloat(get(key, Float.toString(fallback)));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static void put(String key, float value) {
        P.setProperty(key, Float.toString(value));
    }
}
