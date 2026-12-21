package com.pvpvisuals;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

public final class Config {
    /** category -> setting names, in menu order */
    public static final Map<String, String[]> CATEGORIES = new LinkedHashMap<>();
    /** setting name -> enabled */
    public static final Map<String, Boolean> VALUES = new LinkedHashMap<>();
    public static final String[] THEMES = {"Neon", "Crimson", "Lime", "Gold", "Ice"};
    public static final String[] HANDS = {"Vanilla", "Small", "Low", "Far"};
    public static final String[] SWINGS = {"Vanilla", "Spin", "Slash"};
    public static int theme, hand, swing;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("pvpvisuals.properties");

    static {
        CATEGORIES.put("HUD", new String[]{"Watermark", "Coordinates", "Armor HUD", "Potion HUD",
                "Target HUD", "Keystrokes", "Module list", "Notifications"});
        CATEGORIES.put("Combat", new String[]{"Hit marker", "Hit particles", "Cooldown bar", "Combo counter"});
        CATEGORIES.put("World", new String[]{"Jump circle", "Trail", "China Hat"});
        CATEGORIES.values().forEach(keys -> {
            for (String key : keys) VALUES.put(key, true);
        });
    }

    public static boolean on(String key) {
        return VALUES.getOrDefault(key, false);
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (var in = Files.newBufferedReader(FILE)) {
            p.load(in);
            VALUES.replaceAll((k, v) -> Boolean.parseBoolean(p.getProperty(k, v.toString())));
            theme = index(p, "theme", THEMES.length);
            hand = index(p, "hand", HANDS.length);
            swing = index(p, "swing", SWINGS.length);
        } catch (IOException | IllegalArgumentException e) {
            // broken file: keep defaults
        }
    }

    private static int index(Properties p, String key, int size) {
        return Math.floorMod(Integer.parseInt(p.getProperty(key, "0")), size);
    }

    public static void save() {
        Properties p = new Properties();
        VALUES.forEach((k, v) -> p.setProperty(k, v.toString()));
        p.setProperty("theme", Integer.toString(theme));
        p.setProperty("hand", Integer.toString(hand));
        p.setProperty("swing", Integer.toString(swing));
        try (var out = Files.newBufferedWriter(FILE)) {
            p.store(out, "PvP Visuals");
        } catch (IOException ignored) {
            // settings stay for this session only
        }
    }
}
