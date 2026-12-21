package com.pvpvisuals;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

public final class Config {
    /** setting name -> enabled, in menu order */
    public static final Map<String, Boolean> VALUES = new LinkedHashMap<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("pvpvisuals.properties");

    static {
        for (String key : new String[]{"Watermark", "Coordinates", "Armor HUD", "Potion HUD", "Target HUD",
                "Keystrokes", "Hit marker", "Hit particles", "Jump circle", "Trail"}) {
            VALUES.put(key, true);
        }
    }

    public static boolean on(String key) {
        return VALUES.getOrDefault(key, false);
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (var in = Files.newBufferedReader(FILE)) {
            p.load(in);
        } catch (IOException e) {
            return;
        }
        VALUES.replaceAll((k, v) -> Boolean.parseBoolean(p.getProperty(k, v.toString())));
    }

    public static void save() {
        Properties p = new Properties();
        VALUES.forEach((k, v) -> p.setProperty(k, v.toString()));
        try (var out = Files.newBufferedWriter(FILE)) {
            p.store(out, "PvP Visuals");
        } catch (IOException ignored) {
            // settings stay for this session only
        }
    }
}
