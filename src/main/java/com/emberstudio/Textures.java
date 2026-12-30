package com.emberstudio;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Menu thumbnails, and the resource pack that holds the chosen looks. */
public final class Textures {
    private static final String PACK = "ember-studio";
    private static final Map<String, Identifier> CACHE = new HashMap<>();
    private static int counter;

    /** Reads the original game texture, ignoring every resource pack. */
    private static NativeImage vanilla(String path) throws IOException {
        var source = Minecraft.getInstance().getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES,
                Identifier.withDefaultNamespace("textures/" + path + ".png"));
        if (source == null) return null;
        try (InputStream in = source.get()) {
            return NativeImage.read(in);
        }
    }

    public static Identifier register(NativeImage image) {
        Identifier id = Identifier.fromNamespaceAndPath("emberstudio", "generated/" + counter++);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "Ember Studio", image));
        return id;
    }

    /** Square icon (first frame for animated textures) in the given style. */
    public static Identifier thumbnail(Catalog.Target target, String path, Style style, int main, int wood) {
        String key = path + "|" + style.name() + "|" + (style.kind() == Style.Kind.CUSTOM ? main + ":" + wood : "");
        Identifier cached = CACHE.get(key);
        if (cached != null) return cached;
        try (NativeImage full = vanilla(path)) {
            if (full == null) return null;
            int size = Math.min(full.getWidth(), full.getHeight());
            NativeImage out = new NativeImage(size, size, true);
            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) out.setPixel(x, y, full.getPixel(x, y));
            }
            style.paint(out, target != null && target.handle(), target != null && target.light(), main, wood);
            Identifier id = register(out);
            CACHE.put(key, id);
            return id;
        } catch (IOException e) {
            return null;
        }
    }

    public static int color(String key, boolean wood) {
        String[] parts = Config.get("color." + key, "FF8A2A,-1").split(",");
        try {
            if (!wood) return Integer.parseInt(parts[0], 16);
            return parts.length > 1 && !parts[1].equals("-1") ? Integer.parseInt(parts[1], 16) : -1;
        } catch (NumberFormatException e) {
            return wood ? -1 : 0xFF8A2A;
        }
    }

    private static Path pack() {
        return FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve(PACK);
    }

    public static Path drawing(Catalog.Target target) {
        return Config.folder().resolve(target.key().toLowerCase(Locale.ROOT) + ".png");
    }

    /** Writes the look into the pack and reloads. Returns a message for the player. */
    public static String apply(Catalog.Target target, Style style) {
        try {
            if (style.kind() == Style.Kind.DRAWING) {
                Files.createDirectories(Config.folder());
                if (!target.takesDrawing()) return "Drawings work on items and blocks only";
                if (!Files.exists(drawing(target))) {
                    return "Put " + drawing(target).getFileName() + " in config/emberstudio";
                }
            }
            Files.createDirectories(pack());
            Files.writeString(pack().resolve("pack.mcmeta"),
                    "{\"pack\":{\"description\":\"Ember Studio\",\"min_format\":75,\"max_format\":75}}");
            for (String path : target.paths()) {
                Path file = pack().resolve("assets/minecraft/textures/" + path + ".png");
                Path meta = file.resolveSibling(file.getFileName() + ".mcmeta");
                Files.deleteIfExists(file);
                Files.deleteIfExists(meta);
                if (style.kind() == Style.Kind.NORMAL) continue;
                Files.createDirectories(file.getParent());
                if (style.kind() == Style.Kind.DRAWING) {
                    Files.copy(drawing(target), file);
                    continue;
                }
                try (NativeImage image = vanilla(path)) {
                    if (image == null) continue;
                    style.paint(image, target.handle(), target.light(),
                            color(target.key(), false), color(target.key(), true));
                    image.writeToFile(file);
                }
                // animated textures need their frame list next to them
                var source = Minecraft.getInstance().getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES,
                        Identifier.withDefaultNamespace("textures/" + path + ".png.mcmeta"));
                if (source != null) {
                    try (InputStream in = source.get()) {
                        Files.copy(in, meta);
                    }
                }
            }
            Config.set("look." + target.key(), style.name());
            reload();
            return target.label() + ": " + style.name();
        } catch (IOException e) {
            return "Could not write the texture";
        }
    }

    public static boolean busy;

    public static void reload() {
        Minecraft mc = Minecraft.getInstance();
        if (!Files.exists(pack().resolve("pack.mcmeta"))) return;
        var repository = mc.getResourcePackRepository();
        repository.reload();
        String id = "file/" + PACK;
        if (Config.on("replace")) {
            repository.addPack(id);
            if (!mc.options.resourcePacks.contains(id)) mc.options.resourcePacks.add(id);
        } else {
            repository.removePack(id);
            mc.options.resourcePacks.remove(id);
        }
        mc.options.save();
        busy = true;
        mc.reloadResourcePacks().whenComplete((ok, error) -> busy = false);
    }
}
