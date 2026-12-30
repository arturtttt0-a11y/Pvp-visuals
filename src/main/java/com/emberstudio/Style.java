package com.emberstudio;

import com.mojang.blaze3d.platform.NativeImage;

import java.util.ArrayList;
import java.util.List;

/** One look for a texture: a pattern plus up to two colors. */
public record Style(String name, Kind kind, int a, int b) {
    public enum Kind { NORMAL, SOLID, GRADIENT, STRIPES, GALAXY, TIPS, NEON, RAINBOW, CUSTOM, DRAWING }

    public static final Style NORMAL = new Style("Normal", Kind.NORMAL, 0, 0);
    public static final List<Style> ALL = new ArrayList<>();

    static {
        ALL.add(NORMAL);
        ALL.add(new Style("My color", Kind.CUSTOM, 0, 0));
        ALL.add(new Style("My drawing", Kind.DRAWING, 0, 0));
        String[] solids = {"Ruby", "Orange", "Gold", "Lime", "Emerald", "Mint", "Aqua", "Sapphire",
                "Indigo", "Violet", "Magenta", "Rose", "Sakura", "Snow", "Steel", "Obsidian"};
        int[] colors = {0xE0203A, 0xF5791D, 0xFFC928, 0x93E11E, 0x1FCB55, 0x35E0AE, 0x25CBE6, 0x2668F0,
                0x4A3BE0, 0x8B35E8, 0xD126D6, 0xF0357F, 0xFF97C4, 0xEEF3FF, 0x8894AA, 0x3A3348};
        for (int i = 0; i < solids.length; i++) ALL.add(new Style(solids[i], Kind.SOLID, colors[i], 0));
        pairs(Kind.GRADIENT, new String[]{"Sunset", "Ocean", "Toxic", "Candyfloss", "Inferno", "Frost",
                        "Twilight", "Jungle"},
                new int[][]{{0xFF3D7F, 0xFFB52E}, {0x1747D6, 0x2CF0D0}, {0x2BD62B, 0xE8FF3A}, {0xFF7FC8, 0x7FD8FF},
                        {0xB00018, 0xFF9A10}, {0x58A8FF, 0xF4FDFF}, {0x3A1C8C, 0xF060C0}, {0x0D6B3A, 0x9BE04A}});
        pairs(Kind.STRIPES, new String[]{"Candy cane", "Bumblebee", "Mint stripes", "Grape soda", "Domino"},
                new int[][]{{0xE4202E, 0xFFFFFF}, {0xFFC61A, 0x2A2620}, {0x34D9A0, 0xF2FFF9},
                        {0x8B35E8, 0xE7A6FF}, {0xF4F4F4, 0x23232B}});
        pairs(Kind.GALAXY, new String[]{"Cosmos blue", "Cosmos violet", "Cosmos gold", "Cosmos red", "Cosmos teal"},
                new int[][]{{0x0B1E8A, 0x2C6BFF}, {0x2A0C70, 0xA044F0}, {0x7A4A00, 0xF2C01E},
                        {0x60000C, 0xE0203A}, {0x02424A, 0x1FC9B4}});
        pairs(Kind.TIPS, new String[]{"Vintage", "Vintage ice", "Vintage night", "Vintage mint", "Vintage fire"},
                new int[][]{{0xD11F35, 0xFFD9D0}, {0x2C7BE0, 0xDFF6FF}, {0x4A22C0, 0xF2B8FF},
                        {0x138F6A, 0xD9FFF0}, {0xE25A0C, 0xFFF0A8}});
        pairs(Kind.NEON, new String[]{"Neon pink", "Neon cyan", "Neon green", "Neon red", "Neon gold"},
                new int[][]{{0x1A0A18, 0xFF3CC0}, {0x061620, 0x30F0FF}, {0x07180C, 0x4DFF62},
                        {0x1A0608, 0xFF2A3D}, {0x1A1406, 0xFFD23A}});
        ALL.add(new Style("Rainbow", Kind.RAINBOW, 0, 0));
    }

    private static void pairs(Kind kind, String[] names, int[][] colors) {
        for (int i = 0; i < names.length; i++) ALL.add(new Style(names[i], kind, colors[i][0], colors[i][1]));
    }

    public static Style byName(String name) {
        for (Style s : ALL) {
            if (s.name.equals(name)) return s;
        }
        return NORMAL;
    }

    /** Brown pixels of tool handles. */
    static boolean wood(int argb) {
        float[] hsb = java.awt.Color.RGBtoHSB(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, null);
        return hsb[0] > 0.04f && hsb[0] < 0.13f && hsb[1] > 0.4f;
    }

    private static float luma(int argb) {
        return ((argb >> 16 & 0xFF) * 0.3f + (argb >> 8 & 0xFF) * 0.59f + (argb & 0xFF) * 0.11f) / 255f;
    }

    public static int mix(int a, int b, float t) {
        t = Math.clamp(t, 0f, 1f);
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int x = a >> shift & 0xFF, y = b >> shift & 0xFF;
            out |= (int) (x + (y - x) * t) << shift;
        }
        return out;
    }

    /**
     * Repaints the image in place, keeping its shading.
     *
     * @param handle   leave wooden pixels alone (tools with a handle)
     * @param light    additive textures such as the glint keep their dark areas dark
     * @param mainRgb  "My color" main color
     * @param woodRgb  "My color" handle color, or -1 to keep the handle
     */
    public void paint(NativeImage image, boolean handle, boolean light, int mainRgb, int woodRgb) {
        if (kind == Kind.NORMAL || kind == Kind.DRAWING) return;
        int w = image.getWidth(), h = image.getHeight();
        int frame = Math.min(w, h);
        int[] source = new int[w * h];
        float min = 1f, max = 0f;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = image.getPixel(x, y);
                source[y * w + x] = p;
                if (p >>> 24 == 0) continue;
                min = Math.min(min, luma(p));
                max = Math.max(max, luma(p));
            }
        }
        float range = Math.max(0.05f, max - min);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = source[y * w + x];
                if (p >>> 24 == 0) continue;
                float t = (luma(p) - min) / range;
                float u = x / (float) w, v = (y % frame) / (float) frame;
                float diagonal = (u + 1f - v) / 2f;
                boolean isWood = (handle || kind == Kind.CUSTOM) && wood(p);
                int color;
                if (kind == Kind.CUSTOM) {
                    if (isWood && woodRgb < 0) continue;
                    color = isWood ? woodRgb : mainRgb;
                } else if (isWood) {
                    continue;
                } else {
                    color = switch (kind) {
                        case GRADIENT -> mix(a, b, (diagonal - 0.2f) / 0.6f);
                        case STRIPES -> ((x + y) * 16 / frame / 3) % 2 == 0 ? a : b;
                        case GALAXY -> mix(a, b, diagonal);
                        case TIPS -> mix(a, b, (diagonal - 0.55f) / 0.25f);
                        case NEON -> edge(source, w, h, x, y) ? b : mix(a, b, t * 0.25f);
                        case RAINBOW -> java.awt.Color.HSBtoRGB(diagonal * 1.4f, 0.75f, 1f) & 0xFFFFFF;
                        default -> a;
                    };
                }
                int rgb;
                if (light) rgb = mix(0, color, t * 1.2f);
                else if (kind == Kind.NEON) rgb = color;
                else if (t < 0.6f) rgb = mix(mix(0, color, 0.35f), color, t / 0.6f);
                else rgb = mix(color, 0xFFFFFF, (t - 0.6f) * 1.7f);
                if (kind == Kind.GALAXY && ((x * 7919 + (y % frame) * 104729) >>> 2) % 11 == 0) rgb = 0xFFFFFF;
                image.setPixel(x, y, p & 0xFF000000 | rgb);
            }
        }
    }

    private static boolean edge(int[] source, int w, int h, int x, int y) {
        return x == 0 || y == 0 || x == w - 1 || y == h - 1
                || source[y * w + x - 1] >>> 24 == 0 || source[y * w + x + 1] >>> 24 == 0
                || source[(y - 1) * w + x] >>> 24 == 0 || source[(y + 1) * w + x] >>> 24 == 0;
    }
}
