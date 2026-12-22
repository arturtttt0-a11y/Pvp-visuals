package com.pvpvisuals;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

public final class Config {
    /** category -> setting names, in menu order */
    public static final Map<String, String[]> CATEGORIES = new LinkedHashMap<>();
    /** setting name -> enabled */
    public static final Map<String, Boolean> VALUES = new LinkedHashMap<>();
    /** HUD element name -> {x, y} as fractions of the screen */
    public static final Map<String, float[]> POSITIONS = new HashMap<>();

    public static final String[] THEMES = {"Sakura", "Neon", "Crimson", "Lime", "Gold", "Ice", "Custom"};
    public static final String[] HANDS = {"Vanilla", "Small", "Low", "Far"};
    public static final String[] SWINGS = {"Vanilla", "Spin", "Slash"};
    public static final String[] PARTICLES = {"Sakura", "Sparks", "Hearts", "Magic"};
    public static final String[] CROSSHAIRS = {"Dot", "Cross", "Circle", "Petal"};
    public static final String[] KILLS = {"Off", "Lightning", "Drone", "Pet", "Sword", "Sauna", "Random"};
    public static int theme, hand, swing, particle, crosshair, kill = 1;
    /** wanted aspect ratio of the picture; 0 = off */
    public static float stretch = 0f;
    public static float hue = 0.92f, scale = 1f, opacity = 0.65f;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("pvpvisuals.properties");

    static {
        add("HUD", true, "Watermark", "Coordinates", "Armor HUD", "Potion HUD", "Target HUD",
                "Keystrokes", "Module list", "Notifications", "Clock", "Speed", "Item counter",
                "Low armor alert");
        VALUES.put("Module list", false);
        add("Combat", true, "Hit marker", "Hit particles", "Cooldown bar", "Combo counter", "Hit sound");
        add("World", true, "Jump circle", "Trail", "China Hat", "Falling petals");
        add("Extra", false, "Custom crosshair", "Hide far items");
    }

    private static void add(String category, boolean enabled, String... keys) {
        CATEGORIES.put(category, keys);
        for (String key : keys) VALUES.put(key, enabled);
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
            particle = index(p, "particle", PARTICLES.length);
            crosshair = index(p, "crosshair", CROSSHAIRS.length);
            kill = Math.floorMod(Integer.parseInt(p.getProperty("kill", "1")), KILLS.length);
            stretch = number(p, "stretch", 0f, 0f, 2.4f);
            hue = number(p, "hue", hue, 0f, 1f);
            scale = number(p, "scale", scale, 0.5f, 1.5f);
            opacity = number(p, "opacity", opacity, 0f, 1f);
            for (String name : p.stringPropertyNames()) {
                if (!name.startsWith("pos.")) continue;
                String[] xy = p.getProperty(name).split(",");
                if (xy.length == 2) {
                    POSITIONS.put(name.substring(4), new float[]{Float.parseFloat(xy[0]), Float.parseFloat(xy[1])});
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            // broken file: keep what was read
        }
    }

    private static int index(Properties p, String key, int size) {
        return Math.floorMod(Integer.parseInt(p.getProperty(key, "0")), size);
    }

    private static float number(Properties p, String key, float fallback, float min, float max) {
        return Math.clamp(Float.parseFloat(p.getProperty(key, Float.toString(fallback))), min, max);
    }

    public static void save() {
        Properties p = new Properties();
        VALUES.forEach((k, v) -> p.setProperty(k, v.toString()));
        POSITIONS.forEach((k, v) -> p.setProperty("pos." + k, v[0] + "," + v[1]));
        p.setProperty("theme", Integer.toString(theme));
        p.setProperty("hand", Integer.toString(hand));
        p.setProperty("swing", Integer.toString(swing));
        p.setProperty("particle", Integer.toString(particle));
        p.setProperty("crosshair", Integer.toString(crosshair));
        p.setProperty("kill", Integer.toString(kill));
        p.setProperty("stretch", Float.toString(stretch));
        p.setProperty("hue", Float.toString(hue));
        p.setProperty("scale", Float.toString(scale));
        p.setProperty("opacity", Float.toString(opacity));
        try (var out = Files.newBufferedWriter(FILE)) {
            p.store(out, "PvP Visuals");
        } catch (IOException ignored) {
            // settings stay for this session only
        }
    }
}
