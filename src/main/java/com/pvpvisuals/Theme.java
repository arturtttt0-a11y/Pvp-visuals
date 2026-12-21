package com.pvpvisuals;

import net.minecraft.client.gui.GuiGraphics;

/** Colors and shared drawing helpers. */
public final class Theme {
    private static final int[][] PAIRS = {{0xFF8FBF, 0xFFD6E8}, {0xAA50FF, 0x32DCFF}, {0xFF2850, 0xFF8C3C},
            {0x50FF78, 0xC8FF3C}, {0xFFB428, 0xFFF078}, {0x78C8FF, 0xF0FFFF}};

    public static int accent() {
        double t = (Math.sin(System.currentTimeMillis() / 700.0) + 1) / 2;
        if (Config.theme >= PAIRS.length) {
            return 0xFF000000 | hsv(Config.hue, 0.35f + 0.35f * (float) t, 1f);
        }
        int from = PAIRS[Config.theme][0], to = PAIRS[Config.theme][1];
        int color = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 0xFF, b = to >> shift & 0xFF;
            color |= (int) (a + (b - a) * t) << shift;
        }
        return color;
    }

    public static int hsv(float h, float s, float v) {
        return java.awt.Color.HSBtoRGB(h, s, v) & 0xFFFFFF;
    }

    public static int background() {
        int base = Config.theme == 0 ? 0x2A1420 : 0x101018;
        return (int) (Config.opacity * 255) << 24 | base;
    }

    /** Rounded panel with an accent line; the sakura theme gets a blossom in the corner. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        int bg = background();
        g.fill(x + 2, y, x + w - 2, y + 1, bg);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, bg);
        g.fill(x, y + 2, x + w, y + h - 2, bg);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, bg);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, bg);
        g.fill(x + 2, y, x + w - 2, y + 1, accent());
        if (Config.theme == 0) blossom(g, x + w - 2, y + 1);
    }

    /** Five small petals around a yellow center. */
    public static void blossom(GuiGraphics g, int cx, int cy) {
        int pink = 0xFFFF9EC7, light = 0xFFFFD1E3;
        g.fill(cx - 1, cy - 3, cx + 2, cy - 1, light);
        g.fill(cx - 3, cy - 1, cx - 1, cy + 1, pink);
        g.fill(cx + 2, cy - 1, cx + 4, cy + 1, pink);
        g.fill(cx - 2, cy + 1, cx, cy + 3, light);
        g.fill(cx + 1, cy + 1, cx + 3, cy + 3, light);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 1, pink);
        g.fill(cx, cy, cx + 1, cy + 1, 0xFFFFE066);
    }
}
