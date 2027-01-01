package com.emberstudio;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector3f;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Generated skies plus one picture of your own floating in them. */
public final class Sky {
    /**
     * @param body   0 none, 1 sun, 2 moon, 3 striped retro sun
     * @param land   0 none, 1 mountains, 2 city
     * @param extra  0 none, 1 aurora, 2 nebula, 3 comet, 4 lanterns, 5 petals
     */
    public record Preset(String name, int top, int horizon, int clouds, float cover, boolean stars,
                         int body, int bodyColor, int land, int landColor, int extra, int extraColor) {
    }

    public static final Preset OFF = new Preset("Normal", 0, 0, 0, 0, false, 0, 0, 0, 0, 0, 0);
    public static final List<Preset> PRESETS = new ArrayList<>(List.of(OFF,
            new Preset("My color", 0, 0, 0xFFFFFF, 0.35f, false, 0, 0, 0, 0, 0, 0),
            new Preset("Summer", 0x2F7FE8, 0xBFE8FF, 0xFFFFFF, 0.55f, false, 1, 0xFFF6C8, 0, 0, 0, 0),
            new Preset("Sunset", 0x4A3A9C, 0xFFA45C, 0xFFD0B0, 0.45f, false, 1, 0xFFE2A0, 1, 0x3A2450, 0, 0),
            new Preset("Pink dawn", 0x9A78D8, 0xFFC0C8, 0xFFE8F0, 0.55f, false, 0, 0, 0, 0, 0, 0),
            new Preset("Sakura", 0xF2A6D0, 0xFFE8F2, 0xFFFFFF, 0.4f, false, 2, 0xFFF4FA, 1, 0xC0709C, 5, 0xFF7FB4),
            new Preset("Mint", 0x6FD8C4, 0xE8FFF4, 0xFFFFFF, 0.6f, false, 0, 0, 0, 0, 0, 0),
            new Preset("Moon night", 0x050A24, 0x23407C, 0x5C78B8, 0.3f, true, 2, 0xF4F8FF, 1, 0x070B1C, 0, 0),
            new Preset("Blood moon", 0x160206, 0x701020, 0x380810, 0.45f, true, 2, 0xFF4038, 1, 0x0C0103, 0, 0),
            new Preset("Galaxy", 0x040214, 0x241050, 0, 0f, true, 0, 0, 1, 0x05030C, 2, 0x8A40E0),
            new Preset("Rose space", 0x12020E, 0x4A0C3C, 0, 0f, true, 0, 0, 0, 0, 2, 0xF0409C),
            new Preset("Aurora", 0x020A16, 0x0C2C40, 0, 0f, true, 0, 0, 1, 0x03080E, 1, 0x40FFA8),
            new Preset("Comet", 0x0A1440, 0x3C62B0, 0xA0C0FF, 0.35f, true, 0, 0, 1, 0x0A1030, 3, 0xD8F0FF),
            new Preset("Lanterns", 0x180C40, 0x8C3C70, 0x70306C, 0.3f, true, 0, 0, 1, 0x140822, 4, 0xFFB040),
            new Preset("Synthwave", 0x1A0840, 0xF0408C, 0, 0f, true, 3, 0xFFC838, 1, 0x14042C, 0, 0),
            new Preset("Neon city", 0x0C0428, 0x7C28A0, 0x501870, 0.3f, true, 2, 0xE8D0FF, 2, 0x0A0416, 0, 0),
            new Preset("Amber", 0x7A3A04, 0xFFC040, 0xFFE090, 0.6f, false, 1, 0xFFF4C0, 1, 0x3C1C02, 0, 0),
            new Preset("Lavender", 0x6E5CC0, 0xD8C8FF, 0xF4ECFF, 0.55f, false, 2, 0xFFFFFF, 0, 0, 0, 0),
            new Preset("Storm", 0x171B22, 0x4C5662, 0x242A34, 0.8f, false, 0, 0, 1, 0x0C0F14, 0, 0),
            new Preset("Emerald", 0x023020, 0x30C080, 0x90FFC8, 0.4f, true, 2, 0xD8FFE8, 1, 0x012014, 0, 0)));

    private static final Map<String, Identifier> THUMBS = new HashMap<>();
    private static final Vector3f BODY = direction(0f, 24f);
    private static Identifier skyTexture, pictureTexture;
    private static String skyKey = "", pictureKey = "";
    private static float pictureAspect = 1f;
    private static RenderPipeline pipeline;
    private static final Map<Identifier, RenderType> TYPES = new HashMap<>();

    public static Preset current() {
        String name = Config.get("sky", "Normal");
        for (Preset p : PRESETS) {
            if (p.name().equals(name)) return p;
        }
        return OFF;
    }

    public static Path pictureFolder() {
        Path folder = Config.folder().resolve("sky");
        try {
            Files.createDirectories(folder);
        } catch (IOException ignored) {
            // the menu just shows no pictures
        }
        return folder;
    }

    public static List<String> pictures() {
        List<String> names = new ArrayList<>();
        try (var files = Files.list(pictureFolder())) {
            files.map(f -> f.getFileName().toString())
                    .filter(n -> n.toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g)"))
                    .sorted().forEach(names::add);
        } catch (IOException ignored) {
            // no pictures
        }
        return names;
    }

    public static void register() {
        // a sky needs no fog and must not hide terrain, so it gets its own pipeline
        pipeline = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("emberstudio", "pipeline/sky"))
                .withVertexShader("core/position_tex_color")
                .withFragmentShader("core/position_tex_color")
                .withSampler("Sampler0")
                .withBlend(BlendFunction.TRANSLUCENT)
                .withDepthWrite(false)
                .withCull(false)
                .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                .build());
        WorldRenderEvents.AFTER_ENTITIES.register(Sky::render);
    }

    private static RenderType type(Identifier texture) {
        return TYPES.computeIfAbsent(texture, id -> RenderType.create("emberstudio_sky",
                RenderSetup.builder(pipeline).withTexture("Sampler0", id).createRenderSetup()));
    }

    private static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.on("skyOn") || mc.level == null || mc.level.dimension() != Level.OVERWORLD
                || mc.gameRenderer.getMainCamera().getFluidInCamera() != FogType.NONE) return;
        float radius = mc.options.getEffectiveRenderDistance() * 16 * 1.8f;
        PoseStack.Pose pose = context.matrices().last();

        Preset preset = current();
        if (preset != OFF) {
            String key = preset.name() + Textures.color("sky", false);
            if (!key.equals(skyKey)) {
                skyKey = key;
                skyTexture = Textures.register(panorama(preset, 2048, 1024));
            }
            sphere(context.consumers().getBuffer(type(skyTexture)), pose, radius);
        }

        String picture = Config.get("picture", "");
        if (picture.isEmpty()) return;
        if (!picture.equals(pictureKey)) {
            pictureKey = picture;
            pictureTexture = load(pictureFolder().resolve(picture));
        }
        if (pictureTexture == null) return;
        float distance = radius * 0.97f;
        Vector3f forward = direction(Config.number("picYaw", 0f), Config.number("picHeight", 24f));
        Vector3f right = new Vector3f(forward).cross(0f, 1f, 0f).normalize();
        Vector3f up = new Vector3f(right).cross(forward).normalize();
        float half = distance * (float) Math.tan(Math.toRadians(Config.number("picSize", 40f) / 2));
        right.mul(half * Math.min(1f, pictureAspect));
        up.mul(half / Math.max(1f, pictureAspect));
        Vector3f c = forward.mul(distance);
        VertexConsumer buffer = context.consumers().getBuffer(type(pictureTexture));
        corner(buffer, pose, c.x - right.x + up.x, c.y - right.y + up.y, c.z - right.z + up.z, 0, 0);
        corner(buffer, pose, c.x - right.x - up.x, c.y - right.y - up.y, c.z - right.z - up.z, 0, 1);
        corner(buffer, pose, c.x + right.x - up.x, c.y + right.y - up.y, c.z + right.z - up.z, 1, 1);
        corner(buffer, pose, c.x + right.x + up.x, c.y + right.y + up.y, c.z + right.z + up.z, 1, 0);
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z,
                               float u, float v) {
        buffer.addVertex(pose, x, y, z).setUv(u, v).setColor(0xFFFFFFFF);
    }

    private static void sphere(VertexConsumer buffer, PoseStack.Pose pose, float r) {
        int slices = 48, stacks = 24;
        for (int i = 0; i < slices; i++) {
            for (int j = 0; j < stacks; j++) {
                for (int[] q : new int[][]{{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                    float u = (i + q[0]) / (float) slices, v = (j + q[1]) / (float) stacks;
                    Vector3f d = direction(u * 360f - 180f, 90f - v * 180f);
                    corner(buffer, pose, d.x * r, d.y * r, d.z * r, u, v);
                }
            }
        }
    }

    /** Minecraft yaw and an elevation above the horizon, in degrees. */
    public static Vector3f direction(float yaw, float elevation) {
        double a = Math.toRadians(yaw), e = Math.toRadians(elevation);
        return new Vector3f((float) (-Math.sin(a) * Math.cos(e)), (float) Math.sin(e),
                (float) (Math.cos(a) * Math.cos(e)));
    }

    private static NativeImage panorama(Preset p, int w, int h) {
        NativeImage image = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) {
            float elevation = 90f - (y + 0.5f) / h * 180f;
            for (int x = 0; x < w; x++) {
                float yaw = (x + 0.5f) / w * 360f - 180f;
                image.setPixel(x, y, 0xFF000000 | shade(p, yaw, elevation));
            }
        }
        return image;
    }

    public static Identifier thumbnail(Preset p) {
        String key = p.name() + Textures.color("sky", false);
        return THUMBS.computeIfAbsent(key, k -> {
            NativeImage image = new NativeImage(64, 64, false);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    boolean cloud = (y >= 40 && y < 48 && x >= 8 && x < 40) || (y >= 32 && y < 40 && x >= 16 && x < 32)
                            || (y >= 16 && y < 24 && x >= 40 && x < 56);
                    int rgb = p == OFF
                            ? (cloud ? 0xFFFFFF : Style.mix(0x78A7FF, 0xC0D8FF, y / 64f))
                            : shade(p, x - 32f, 52f - y * 0.9f);
                    image.setPixel(x, y, 0xFF000000 | rgb);
                }
            }
            return Textures.register(image);
        });
    }

    private static int shade(Preset p, float yaw, float elevation) {
        Vector3f d = direction(yaw, elevation);
        int top = p.top(), horizon = p.horizon();
        if (p.name().equals("My color")) {
            top = Textures.color("sky", false);
            horizon = Style.mix(top, 0xFFFFFF, 0.6f);
        }
        float h = Math.max(0f, d.y);
        int color = Style.mix(horizon, top, (float) Math.pow(h, 0.55));
        if (d.y < 0) color = Style.mix(horizon, Style.mix(horizon, 0, 0.5f), -d.y * 3);

        if (p.extra() == 2) {
            float n = fbm(d.x * 2.2f + 7, d.y * 3.5f, d.z * 2.2f);
            color = Style.mix(color, p.extraColor(), (n - 0.45f) * 2.6f);
            color = Style.mix(color, 0xFFFFFF, (fbm(d.x * 5, d.y * 5 + 3, d.z * 5) - 0.66f) * 2.2f);
        }
        if (p.stars() && d.y > 0.02f) {
            float cell = hash((int) Math.floor(d.x * 260), (int) Math.floor(d.y * 260), (int) Math.floor(d.z * 260));
            if (cell > 0.994f) color = Style.mix(color, 0xFFFFFF, (cell - 0.994f) * 160f);
        }
        if (p.body() != 0) {
            float angle = (float) Math.toDegrees(Math.acos(Math.clamp(d.dot(BODY), -1f, 1f)));
            float size = p.body() == 3 ? 17f : p.body() == 2 ? 8f : 6f;
            color = Style.mix(color, p.bodyColor(), (float) Math.exp(-angle / (size * 1.3f)) * 0.55f);
            boolean gap = p.body() == 3 && elevation < 26f && (elevation % 4f + 4f) % 4f < 1.2f;
            if (angle < size && !gap) {
                int disc = p.bodyColor();
                if (p.body() == 2) disc = Style.mix(disc, 0x60607C, (fbm(d.x * 22, d.y * 22, d.z * 22) - 0.5f) * 1.6f);
                if (p.body() == 3) disc = Style.mix(0xFF2C8C, disc, (elevation - 10f) / 28f);
                color = Style.mix(color, disc, (size - angle) * 4f);
            }
        }
        if (p.extra() == 1 && d.y > 0.1f) {
            float wave = fbm(d.x * 3, 0.5f, d.z * 3);
            float band = d.y - 0.22f - wave * 0.45f;
            if (band > 0) {
                float ray = 0.5f + 0.5f * fbm(d.x * 30, 2f, d.z * 30);
                color = Style.mix(color, Style.mix(p.extraColor(), 0x9040FF, band * 3),
                        (float) Math.exp(-band * 8) * ray);
            }
        }
        if (p.extra() == 3) {
            float along = yaw + 30f, off = elevation - 36f + along * 0.35f;
            if (along > -34 && along < 14) {
                float tail = (along + 34f) / 48f;
                color = Style.mix(color, p.extraColor(), tail * tail * (float) Math.exp(-off * off / (0.3f + tail * 2)));
            }
        }
        if (p.cover() > 0f && d.y > -0.02f) {
            float n = fbm(d.x * 3.2f, d.y * 9f, d.z * 3.2f);
            float amount = (n - (0.72f - p.cover() * 0.35f)) * 4f;
            color = Style.mix(color, p.clouds(), amount * (1f - h * 0.7f));
        }
        if (p.extra() == 4 || p.extra() == 5) {
            int gx = (int) Math.floor(yaw / 6f), gy = (int) Math.floor(elevation / 6f);
            float seed = hash(gx, gy, 5);
            if (seed > 0.8f && elevation > 6 && elevation < 70) {
                float dx = yaw / 6f - gx - 0.5f, dy = elevation / 6f - gy - 0.5f;
                float r = p.extra() == 4 ? Math.max(Math.abs(dx) * 1.5f, Math.abs(dy))
                        : (float) Math.sqrt(dx * dx + dy * dy * 3);
                float size = 0.08f + (seed - 0.8f);
                if (r < size) color = p.extraColor();
                else color = Style.mix(color, p.extraColor(), (size * 2.2f - r) * (p.extra() == 4 ? 1.5f : 0f));
            }
        }
        if (p.land() == 1) {
            float ridge = -1f + fbm(d.x * 3.5f, 9f, d.z * 3.5f) * 2.6f;
            float height = 2f + Math.max(0f, ridge) * 14f + fbm(d.x * 14, 1f, d.z * 14) * 3f;
            if (elevation < height) color = Style.mix(p.landColor(), horizon, 0.25f - elevation * 0.02f);
        } else if (p.land() == 2) {
            int block = (int) Math.floor((yaw + 180f) / 4f);
            float height = 3f + hash(block, 3, 1) * 15f;
            if (elevation < height) {
                color = p.landColor();
                int wx = (int) Math.floor((yaw + 180f) * 1.6f), wy = (int) Math.floor(elevation * 1.4f);
                if (wx % 2 == 0 && wy % 2 == 0 && hash(wx, wy, 8) > 0.62f) {
                    color = hash(wx, wy, 2) > 0.5f ? 0xFF58D0 : 0x50E8FF;
                }
            }
        }
        return color;
    }

    private static float hash(int x, int y, int z) {
        int n = x * 374761393 + y * 668265263 + z * 1440662683;
        n = (n ^ (n >>> 13)) * 1274126177;
        return ((n ^ (n >>> 16)) & 0xFFFFFF) / (float) 0xFFFFFF;
    }

    private static float noise(float x, float y, float z) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
        float fx = x - xi, fy = y - yi, fz = z - zi;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);
        float a = lerp(hash(xi, yi, zi), hash(xi + 1, yi, zi), fx);
        float b = lerp(hash(xi, yi + 1, zi), hash(xi + 1, yi + 1, zi), fx);
        float c = lerp(hash(xi, yi, zi + 1), hash(xi + 1, yi, zi + 1), fx);
        float e = lerp(hash(xi, yi + 1, zi + 1), hash(xi + 1, yi + 1, zi + 1), fx);
        return lerp(lerp(a, b, fy), lerp(c, e, fy), fz);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float fbm(float x, float y, float z) {
        return noise(x, y, z) * 0.55f + noise(x * 2.1f, y * 2.1f, z * 2.1f) * 0.3f
                + noise(x * 4.3f, y * 4.3f, z * 4.3f) * 0.15f;
    }

    /** PNG or JPG; pictures without transparency get soft edges. */
    private static Identifier load(Path file) {
        try {
            BufferedImage in = ImageIO.read(file.toFile());
            if (in == null) return null;
            float scale = Math.min(1f, 1024f / Math.max(in.getWidth(), in.getHeight()));
            int w = Math.max(1, (int) (in.getWidth() * scale)), h = Math.max(1, (int) (in.getHeight() * scale));
            boolean opaque = !in.getColorModel().hasAlpha();
            NativeImage out = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = in.getRGB((int) (x / scale), (int) (y / scale));
                    if (opaque) {
                        float edge = Math.min(Math.min(x, w - 1 - x) / (w * 0.12f), Math.min(y, h - 1 - y) / (h * 0.12f));
                        argb = argb & 0xFFFFFF | (int) (Math.clamp(edge, 0f, 1f) * 255) << 24;
                    }
                    out.setPixel(x, y, argb);
                }
            }
            pictureAspect = w / (float) h;
            return Textures.register(out);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
