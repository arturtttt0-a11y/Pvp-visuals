package com.emberstudio;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Recolors game textures into a small resource pack and reloads it, without a restart. */
public final class Studio {
    /** thing -> texture paths under assets/minecraft/textures, without ".png" */
    public static final Map<String, List<String>> TARGETS = new LinkedHashMap<>();
    private static final String PACK = "ember-studio";

    static {
        items("Sword", "netherite_sword", "diamond_sword");
        items("Axe", "netherite_axe", "diamond_axe");
        items("Pickaxe", "netherite_pickaxe", "diamond_pickaxe");
        items("Mace", "mace");
        items("Bow", "bow", "bow_pulling_0", "bow_pulling_1", "bow_pulling_2");
        items("Crossbow", "crossbow_standby", "crossbow_pulling_0", "crossbow_pulling_1",
                "crossbow_pulling_2", "crossbow_arrow", "crossbow_firework");
        armor("Netherite armor", "netherite");
        armor("Diamond armor", "diamond");
        TARGETS.put("Hotbar", List.of("gui/sprites/hud/hotbar", "gui/sprites/hud/hotbar_selection"));
    }

    private static void items(String target, String... names) {
        List<String> paths = new ArrayList<>();
        for (String name : names) paths.add("item/" + name);
        TARGETS.put(target, paths);
    }

    private static void armor(String target, String material) {
        List<String> paths = new ArrayList<>();
        paths.add("entity/equipment/humanoid/" + material);
        paths.add("entity/equipment/humanoid_leggings/" + material);
        for (String part : new String[]{"helmet", "chestplate", "leggings", "boots"}) {
            paths.add("item/" + material + "_" + part);
        }
        TARGETS.put(target, paths);
    }

    /** A drawing only fits flat item icons, so only weapons accept one. */
    public static boolean takesDrawing(String target) {
        return !target.endsWith("armor") && !target.equals("Hotbar");
    }

    private static Path pack() {
        return FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve(PACK);
    }

    private static Path texture(String path) {
        return pack().resolve("assets/minecraft/textures/" + path + ".png");
    }

    public static String recolor(String target, float hue) {
        try {
            prepare();
            for (String path : TARGETS.get(target)) {
                Identifier id = Identifier.withDefaultNamespace("textures/" + path + ".png");
                var source = Minecraft.getInstance().getVanillaPackResources()
                        .getResource(PackType.CLIENT_RESOURCES, id);
                if (source == null) continue;
                Files.createDirectories(texture(path).getParent());
                try (InputStream in = source.get(); NativeImage image = NativeImage.read(in)) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        for (int y = 0; y < image.getHeight(); y++) {
                            image.setPixel(x, y, shift(image.getPixel(x, y), hue));
                        }
                    }
                    image.writeToFile(texture(path));
                }
            }
            reload();
            return target + " recolored";
        } catch (IOException e) {
            return "Could not write the texture";
        }
    }

    /** Uses config/emberstudio/<name>.png, for example sword.png. */
    public static String drawing(String target) {
        Path folder = FabricLoader.getInstance().getConfigDir().resolve("emberstudio");
        Path file = folder.resolve(target.toLowerCase(Locale.ROOT) + ".png");
        try {
            Files.createDirectories(folder);
            if (!Files.exists(file)) return "Add " + file.getFileName() + " to config/emberstudio";
            prepare();
            for (String path : TARGETS.get(target)) {
                Files.createDirectories(texture(path).getParent());
                Files.copy(file, texture(path), StandardCopyOption.REPLACE_EXISTING);
            }
            reload();
            return target + " uses your drawing";
        } catch (IOException e) {
            return "Could not copy the texture";
        }
    }

    public static String reset(String target) {
        try {
            for (String path : TARGETS.get(target)) Files.deleteIfExists(texture(path));
            prepare();
            reload();
            return target + " reset";
        } catch (IOException e) {
            return "Could not reset";
        }
    }

    private static void prepare() throws IOException {
        Files.createDirectories(pack());
        Files.writeString(pack().resolve("pack.mcmeta"),
                "{\"pack\":{\"description\":\"Ember Studio\",\"min_format\":75,\"max_format\":75}}");
    }

    private static void reload() {
        Minecraft mc = Minecraft.getInstance();
        var repository = mc.getResourcePackRepository();
        repository.reload();
        String id = "file/" + PACK;
        repository.addPack(id);
        if (!mc.options.resourcePacks.contains(id)) mc.options.resourcePacks.add(id);
        mc.options.save();
        mc.reloadResourcePacks();
    }

    /** Keeps shading and wooden handles; changes the color of everything else. */
    private static int shift(int argb, float hue) {
        if (argb >>> 24 == 0) return argb;
        float[] hsb = java.awt.Color.RGBtoHSB(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, null);
        if (hsb[0] > 0.04f && hsb[0] < 0.13f && hsb[1] > 0.4f) return argb;
        float brightness = Math.min(1f, hsb[2] * 1.15f + 0.08f);
        int rgb = java.awt.Color.HSBtoRGB(hue, Math.max(hsb[1], 0.65f), brightness) & 0xFFFFFF;
        return argb & 0xFF000000 | rgb;
    }
}
