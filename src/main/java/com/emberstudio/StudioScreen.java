package com.emberstudio;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Sidebar, variant cards and a preview with a color picker. */
public class StudioScreen extends Screen {
    private static final int W = 560, H = 318, SIDE = 112, RIGHT = 430;
    private static final int ORANGE = 0xFFEE8A2C, BACK = 0xF5121316, PANEL = 0xFF191A1E, CARD = 0xFF202126,
            HOVER = 0xFF292A30, TEXT = 0xFFFFFFFF, GREY = 0xFF8E9098;

    private static int category, item, tier;
    private static boolean picturePage;

    private record Zone(int x, int y, int w, int h, Runnable click) {
    }

    private record Card(String label, boolean selected, Identifier icon, int fallback, Runnable click) {
    }

    private final List<Zone> zones = new ArrayList<>();
    private String search = "";
    private int scroll;
    private String toast = "";
    private long toastUntil;
    /** which part "My color" edits */
    private boolean handlePart;
    private float hue, sat, val;
    private boolean colorDirty;
    private int dragging; // 1 square, 2 hue, 3 size, 4 height, 5 direction
    private float fit = 1f;
    private int left, top;

    public StudioScreen() {
        super(Component.literal("Ember Studio"));
    }

    /** Also used by the game test. */
    public void open(int newCategory, boolean pictures) {
        category = newCategory;
        picturePage = pictures;
        item = tier = scroll = 0;
        loadColor();
    }

    private static Catalog.Category category() {
        return Catalog.ALL.get(category);
    }

    private Catalog.Target target() {
        var items = category().items();
        var tiers = items.get(Math.min(item, items.size() - 1)).tiers();
        return tiers.get(Math.min(tier, tiers.size() - 1));
    }

    private String colorKey() {
        return category().page() == Catalog.Page.SKY ? "sky" : target().key();
    }

    private void loadColor() {
        handlePart = false;
        colorDirty = false;
        if (category().page() != Catalog.Page.SKY && category().page() != Catalog.Page.TEXTURES) return;
        setHsv(Textures.color(colorKey(), false));
    }

    private void setHsv(int rgb) {
        float[] hsb = java.awt.Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null);
        hue = hsb[0];
        sat = hsb[1];
        val = hsb[2];
    }

    private int picked() {
        return java.awt.Color.HSBtoRGB(hue, sat, val) & 0xFFFFFF;
    }

    private void toast(String text) {
        toast = text;
        toastUntil = System.currentTimeMillis() + 2500;
    }

    @Override
    protected void init() {
        float room = Math.min(width / (W + 12f), height / (H + 12f));
        int guiScale = Math.max(1, minecraft.getWindow().getGuiScale());
        // whole screen pixels per menu pixel keep the text sharp
        int whole = (int) (room * guiScale);
        fit = whole >= 2 ? whole / (float) guiScale : room;
        left = (int) ((width / fit - W) / 2);
        top = (int) ((height / fit - H) / 2);
        loadColor();
    }

    // ---- drawing helpers

    private static void round(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    private static void icon(GuiGraphics g, Identifier id, int x, int y, int size) {
        if (id != null) g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, size, size, size, size);
    }

    private static Identifier plain(String path) {
        return Textures.thumbnail(null, path, Style.NORMAL, 0, -1);
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void zone(int x, int y, int w, int h, Runnable click) {
        zones.add(new Zone(x, y, w, h, click));
    }

    private void button(GuiGraphics g, int mx, int my, int x, int y, int w, String text, int color, Runnable click) {
        round(g, x, y, w, 16, in(mx, my, x, y, w, 16) ? Style.mix(color, 0xFFFFFF, 0.12f) | 0xFF000000 : color);
        g.drawCenteredString(font, text, x + w / 2, y + 4, TEXT);
        zone(x, y, w, 16, click);
    }

    // ---- render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        zones.clear();
        int mx = (int) (mouseX / fit) - left, my = (int) (mouseY / fit) - top;
        g.pose().pushMatrix();
        g.pose().scale(fit, fit);
        g.pose().translate(left, top);
        round(g, 0, 0, W, H, BACK);
        round(g, 3, 3, SIDE - 6, H - 6, PANEL);
        round(g, RIGHT, 3, W - RIGHT - 3, H - 6, PANEL);
        sidebar(g, mx, my);
        header(g, mx, my);
        grid(g, mx, my);
        side(g, mx, my);
        if (System.currentTimeMillis() < toastUntil || Textures.busy) {
            int w = Math.max(150, font.width(toast) + 30);
            round(g, W / 2 - w / 2, -4, w, 26, 0xFF0C0D0F);
            g.drawCenteredString(font, toast, W / 2, 3, TEXT);
            int bar = Textures.busy ? (int) (System.currentTimeMillis() / 8 % (w - 40)) : w - 20;
            g.fill(W / 2 - w / 2 + 10, 16, W / 2 - w / 2 + 10 + bar, 18, ORANGE);
        }
        g.pose().popMatrix();
    }

    private void sidebar(GuiGraphics g, int mx, int my) {
        // pixel flame logo
        int[][] flame = {{4, 0, 6, 3}, {3, 3, 8, 6}, {1, 6, 10, 12}, {2, 12, 9, 14}};
        for (int[] f : flame) g.fill(12 + f[0], 9 + f[1], 12 + f[2], 9 + f[3], ORANGE);
        g.fill(17, 17, 20, 22, 0xFFFFD45C);
        g.drawString(font, "EMBER", 28, 9, TEXT);
        g.drawString(font, "STUDIO", 28, 19, ORANGE);

        int y = 32;
        String group = "";
        for (int i = 0; i < Catalog.ALL.size(); i++) {
            var c = Catalog.ALL.get(i);
            if (!c.group().equals(group)) {
                group = c.group();
                g.drawString(font, group, 10, y + 2, 0xFF5C5E66);
                y += 11;
            }
            boolean active = i == category;
            if (active) round(g, 7, y, SIDE - 14, 14, 0xFF3A2A1C);
            else if (in(mx, my, 7, y, SIDE - 14, 14)) round(g, 7, y, SIDE - 14, 14, HOVER);
            icon(g, plain(c.icon()), 10, y + 1, 12);
            g.drawString(font, c.label(), 26, y + 3, active ? ORANGE : GREY);
            int index = i;
            zone(7, y, SIDE - 14, 14, () -> {
                category = index;
                item = tier = scroll = 0;
                picturePage = false;
                search = "";
                loadColor();
            });
            y += 15;
        }
        toggle(g, "Textures", "replace", H - 34, () -> Textures.reload());
        toggle(g, "My sky", "skyOn", H - 19, () -> {
        });
    }

    private void toggle(GuiGraphics g, String label, String key, int y, Runnable after) {
        boolean on = Config.on(key);
        g.drawString(font, label, 10, y + 2, GREY);
        round(g, SIDE - 32, y, 22, 11, on ? ORANGE : 0xFF3A3B42);
        round(g, on ? SIDE - 20 : SIDE - 31, y + 1, 9, 9, TEXT);
        zone(8, y - 1, SIDE - 16, 13, () -> {
            Config.set(key, Boolean.toString(!on));
            after.run();
        });
    }

    private void header(GuiGraphics g, int mx, int my) {
        var c = category();
        g.drawString(font, c.label(), SIDE + 6, 10, TEXT);
        if (c.page() == Catalog.Page.TEXTURES) {
            g.drawString(font, target().label(), SIDE + 12 + font.width(c.label()), 10, GREY);
        }
        round(g, RIGHT - 96, 6, 90, 16, CARD);
        g.drawString(font, search.isEmpty() ? "Search..." : search + "_", RIGHT - 90, 10,
                search.isEmpty() ? GREY : TEXT);

        if (c.page() == Catalog.Page.TEXTURES && c.items().size() > 1) {
            int x = SIDE + 6;
            for (int i = 0; i < c.items().size(); i++) {
                var it = c.items().get(i);
                boolean active = i == item;
                round(g, x, 26, 26, 22, active ? 0xFF4A321C : in(mx, my, x, 26, 26, 22) ? HOVER : CARD);
                icon(g, plain(it.tiers().get(0).icon()), x + 5, 29, 16);
                if (in(mx, my, x, 26, 26, 22)) {
                    g.drawCenteredString(font, it.label(), x + 13, 17, ORANGE);
                }
                int index = i;
                zone(x, 26, 26, 22, () -> {
                    item = index;
                    tier = scroll = 0;
                    loadColor();
                });
                x += 29;
            }
        }
        if (c.page() == Catalog.Page.TEXTURES && c.items().get(item).tiers().size() > 1) {
            int x = SIDE + 6;
            for (int i = 0; i < c.items().get(item).tiers().size(); i++) {
                tab(g, mx, my, x, 52, 48, Catalog.TIERS[i], i == tier, i, false);
                x += 51;
            }
        }
        if (c.page() == Catalog.Page.SKY) {
            tab(g, mx, my, SIDE + 6, 52, 60, "Sky", !picturePage, 0, true);
            tab(g, mx, my, SIDE + 69, 52, 76, "My picture", picturePage, 1, true);
        }
    }

    private void tab(GuiGraphics g, int mx, int my, int x, int y, int w, String text, boolean active, int index,
                     boolean sky) {
        round(g, x, y, w, 14, active ? 0xFF4A321C : in(mx, my, x, y, w, 14) ? HOVER : CARD);
        g.drawCenteredString(font, text, x + w / 2, y + 3, active ? ORANGE : GREY);
        zone(x, y, w, 14, () -> {
            scroll = 0;
            if (sky) picturePage = index == 1;
            else {
                tier = index;
                loadColor();
            }
        });
    }

    private List<Card> cards() {
        List<Card> cards = new ArrayList<>();
        var page = category().page();
        if (page == Catalog.Page.TEXTURES) {
            var t = target();
            String chosen = Config.get("look." + t.key(), "Normal");
            for (Style s : Style.ALL) {
                if (s.kind() == Style.Kind.DRAWING && !t.takesDrawing()) continue;
                cards.add(new Card(s.name(), s.name().equals(chosen), null, 0, () -> {
                    if (s.kind() == Style.Kind.CUSTOM) saveColor();
                    toast(Textures.apply(t, s));
                }));
            }
        } else if (page == Catalog.Page.SKY && !picturePage) {
            for (var p : Sky.PRESETS) {
                cards.add(new Card(p.name(), p == Sky.current(), null, 0, () -> {
                    if (p.name().equals("My color")) saveColor();
                    Config.set("sky", p.name());
                    Config.set("skyOn", "true");
                    toast("Sky: " + p.name());
                }));
            }
        } else if (page == Catalog.Page.SKY) {
            String chosen = Config.get("picture", "");
            cards.add(new Card("None", chosen.isEmpty(), null, 0xFF2A2B31, () -> Config.set("picture", null)));
            cards.add(new Card("Open folder", false, plain("item/bundle"), 0, () -> {
                Util.getPlatform().openPath(Sky.pictureFolder());
                toast("Drop PNG or JPG pictures there");
            }));
            for (String name : Sky.pictures()) {
                cards.add(new Card(name, name.equals(chosen), plain("item/painting"), 0, () -> {
                    Config.set("picture", name);
                    // show it in front of you, so there is no hunting for it
                    if (minecraft.player != null) {
                        Config.put("picYaw", net.minecraft.util.Mth.wrapDegrees(minecraft.player.getYRot()));
                    }
                    Config.set("skyOn", "true");
                    toast("Picture: " + name);
                }));
            }
        } else {
            boolean sounds = page == Catalog.Page.SOUNDS;
            String key = sounds ? "sound" : "particle";
            String[] names = sounds ? Effects.SOUNDS : Effects.PARTICLES;
            String[] icons = sounds
                    ? new String[]{"item/barrier", "item/experience_bottle", "item/bell", "item/iron_ingot",
                    "item/gold_nugget", "item/egg", "item/amethyst_shard", "item/bone"}
                    : new String[]{"item/barrier", "item/apple", "item/pink_dye", "item/glowstone_dust",
                    "item/enchanted_book", "item/blaze_powder", "item/music_disc_13"};
            for (int i = 0; i < names.length; i++) {
                String name = names[i];
                cards.add(new Card(name, name.equals(Config.get(key, "Off")), plain(icons[i]), 0xFF2A2B31, () -> {
                    Config.set(key, name);
                    var sound = sounds ? Effects.sound(name) : null;
                    if (sound != null && minecraft.player != null) minecraft.player.playSound(sound, 0.4f, 1.4f);
                }));
            }
        }
        if (search.isEmpty()) return cards;
        String needle = search.toLowerCase(Locale.ROOT);
        return cards.stream().filter(c -> c.label().toLowerCase(Locale.ROOT).contains(needle)).toList();
    }

    private void grid(GuiGraphics g, int mx, int my) {
        List<Card> cards = cards();
        int x0 = SIDE + 6, y0 = 82, cw = 58, ch = 58, columns = 5, bottom = H - 6;
        g.drawString(font, "Variants " + cards.size(), x0, 70, GREY);
        int rows = (cards.size() + columns - 1) / columns;
        int max = Math.max(0, rows * (ch + 4) - (bottom - y0));
        scroll = Math.clamp(scroll, 0, max);
        g.enableScissor(x0, y0, RIGHT - 4, bottom);
        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            int x = x0 + i % columns * (cw + 4), y = y0 + i / columns * (ch + 4) - scroll;
            if (y + ch < y0 || y > bottom) continue;
            boolean hover = in(mx, my, x, y, cw, ch) && my >= y0 && my < bottom;
            if (card.selected) {
                round(g, x, y, cw, ch, ORANGE);
                round(g, x + 1, y + 1, cw - 2, ch - 2, 0xFF2C2119);
            } else {
                round(g, x, y, cw, ch, hover ? HOVER : CARD);
            }
            art(g, card, x, y, cw);
            String label = card.label;
            if (font.width(label) > cw - 4) label = font.plainSubstrByWidth(label, cw - 8) + "..";
            g.drawCenteredString(font, label, x + cw / 2, y + ch - 12, card.selected ? ORANGE : GREY);
            int cardTop = Math.max(y, y0), cardBottom = Math.min(y + ch, bottom);
            zone(x, cardTop, cw, cardBottom - cardTop, card.click);
        }
        g.disableScissor();
        if (max > 0) {
            int length = bottom - y0, knob = Math.max(16, length * length / (length + max));
            g.fill(RIGHT - 4, y0 + (length - knob) * scroll / max, RIGHT - 2,
                    y0 + (length - knob) * scroll / max + knob, 0xFF4A4B52);
        }
    }

    /** Card pictures are made only for cards that are on screen. */
    private void art(GuiGraphics g, Card card, int x, int y, int w) {
        var page = category().page();
        if (page == Catalog.Page.TEXTURES) {
            var t = target();
            Style s = Style.byName(card.label);
            if (s.kind() == Style.Kind.DRAWING) {
                icon(g, plain("item/writable_book"), x + 13, y + 8, 32);
            } else {
                icon(g, Textures.thumbnail(t, t.icon(), s, Textures.color(t.key(), false),
                        Textures.color(t.key(), true)), x + 13, y + 8, 32);
            }
        } else if (page == Catalog.Page.SKY && !picturePage) {
            for (var p : Sky.PRESETS) {
                if (p.name().equals(card.label)) icon(g, Sky.thumbnail(p), x + 9, y + 4, 40);
            }
        } else {
            if (card.fallback != 0) round(g, x + 9, y + 4, 40, 40, card.fallback);
            icon(g, card.icon, x + 13, y + 8, 32);
        }
    }

    private void side(GuiGraphics g, int mx, int my) {
        var page = category().page();
        int x = RIGHT + 8, w = W - RIGHT - 19;
        int cx = x + w / 2;
        String name;
        if (page == Catalog.Page.TEXTURES) {
            var t = target();
            Style s = Style.byName(Config.get("look." + t.key(), "Normal"));
            Identifier id = Textures.thumbnail(t, t.icon(), s,
                    colorDirty && !handlePart ? picked() : Textures.color(t.key(), false),
                    colorDirty && handlePart ? picked() : Textures.color(t.key(), true));
            if (id != null) {
                for (int i = 4; i > 0; i--) {
                    g.blit(RenderPipelines.GUI_TEXTURED, id, cx - 36 + i, 14 + i, 0, 0, 72, 72, 72, 72, 0xFF404048);
                }
                icon(g, id, cx - 36, 14, 72);
            }
            name = s.name();
        } else if (page == Catalog.Page.SKY) {
            icon(g, Sky.thumbnail(Sky.current()), cx - 36, 14, 72);
            name = Sky.current().name();
        } else {
            name = Config.get(page == Catalog.Page.SOUNDS ? "sound" : "particle", "Off");
            g.drawCenteredString(font, "Plays when you", cx, 40, GREY);
            g.drawCenteredString(font, "hit something", cx, 52, GREY);
        }
        g.drawCenteredString(font, name, cx, 94, TEXT);
        g.drawCenteredString(font, category().label(), cx, 105, GREY);

        if (page == Catalog.Page.SKY && picturePage) {
            slider(g, x, 130, w, "Size", "picSize", 10, 110, 40);
            slider(g, x, 156, w, "Height", "picHeight", 0, 70, 24);
            slider(g, x, 182, w, "Direction", "picYaw", -180, 180, 0);
            button(g, mx, my, x, 214, w, "Put where I look", CARD, () -> {
                if (minecraft.player == null) return;
                Config.put("picYaw", minecraft.player.getYRot() % 360f);
                Config.put("picHeight", Math.clamp(-minecraft.player.getXRot(), 0f, 70f));
                Config.save();
                toast("Picture moved");
            });
        } else if (page == Catalog.Page.TEXTURES || page == Catalog.Page.SKY) {
            picker(g, mx, my, x, w, page);
        }

        button(g, mx, my, x, H - 30, 46, "Reset", CARD, () -> {
            if (page == Catalog.Page.TEXTURES) toast(Textures.apply(target(), Style.NORMAL));
            else if (page == Catalog.Page.SKY) {
                Config.set("sky", "Normal");
                Config.set("picture", null);
            } else {
                Config.set(page == Catalog.Page.SOUNDS ? "sound" : "particle", "Off");
            }
        });
        button(g, mx, my, x + 50, H - 30, w - 50, colorDirty ? "Apply" : "Done", 0xFFD97A20, () -> {
            if (!colorDirty) {
                onClose();
                return;
            }
            saveColor();
            if (page == Catalog.Page.SKY) {
                Config.set("sky", "My color");
                Config.set("skyOn", "true");
                toast("Sky color applied");
            } else {
                toast(Textures.apply(target(), Style.byName("My color")));
            }
        });
    }

    private void picker(GuiGraphics g, int mx, int my, int x, int w, Catalog.Page page) {
        if (page == Catalog.Page.TEXTURES && target().handle()) {
            partTab(g, x, "Main", false);
            partTab(g, x + w / 2, "Handle", true);
        } else {
            g.drawString(font, "My color", x, 122, GREY);
        }
        int y = 136, h = 70;
        for (int i = 0; i < w; i += 2) {
            int full = java.awt.Color.HSBtoRGB(hue, i / (float) (w - 1), 1f);
            g.fillGradient(x + i, y, Math.min(x + w, x + i + 2), y + h, full, 0xFF000000);
        }
        int px = x + (int) (sat * (w - 1)), py = y + (int) ((1 - val) * (h - 1));
        round(g, px - 3, py - 3, 7, 7, TEXT);
        g.fill(px - 1, py - 1, px + 2, py + 2, 0xFF000000 | picked());
        for (int i = 0; i < w; i++) {
            g.fill(x + i, y + h + 6, x + i + 1, y + h + 13, java.awt.Color.HSBtoRGB(i / (float) w, 0.9f, 1f));
        }
        g.fill(x + (int) (hue * (w - 1)) - 1, y + h + 4, x + (int) (hue * (w - 1)) + 2, y + h + 15, TEXT);
        round(g, x, y + h + 20, w, 15, CARD);
        round(g, x + 4, y + h + 23, 9, 9, 0xFF000000 | picked());
        g.drawString(font, String.format("#%06X", picked()), x + 18, y + h + 24, TEXT);
    }

    private void partTab(GuiGraphics g, int x, String text, boolean handle) {
        boolean active = handlePart == handle;
        g.drawString(font, text, x + 4, 122, active ? ORANGE : GREY);
        if (active) g.fill(x + 4, 132, x + 4 + font.width(text), 133, ORANGE);
        zone(x, 118, 52, 16, () -> {
            if (colorDirty) saveColor();
            handlePart = handle;
            colorDirty = false;
            int color = Textures.color(target().key(), handle);
            setHsv(color < 0 ? 0x8A5A2B : color);
        });
    }

    private void saveColor() {
        String key = colorKey();
        int main = Textures.color(key, false), wood = Textures.color(key, true);
        if (colorDirty && handlePart) wood = picked();
        else if (colorDirty) main = picked();
        Config.set("color." + key, String.format("%06X,%s", main, wood < 0 ? "-1" : String.format("%06X", wood)));
        colorDirty = false;
    }

    private void slider(GuiGraphics g, int x, int y, int w, String label, String key, float min, float max,
                        float fallback) {
        float value = Config.number(key, fallback);
        g.drawString(font, label + ": " + Math.round(value), x, y, GREY);
        g.fill(x, y + 13, x + w, y + 16, 0xFF3A3B42);
        int knob = x + (int) (Math.clamp((value - min) / (max - min), 0f, 1f) * (w - 1));
        g.fill(x, y + 13, knob, y + 16, ORANGE);
        round(g, knob - 3, y + 11, 7, 7, TEXT);
    }

    // ---- input

    private int localX(double x) {
        return (int) (x / fit) - left;
    }

    private int localY(double y) {
        return (int) (y / fit) - top;
    }

    private void drag(int mx, int my) {
        int x = RIGHT + 8, w = W - RIGHT - 19;
        float t = Math.clamp((mx - x) / (float) (w - 1), 0f, 1f);
        switch (dragging) {
            case 1 -> {
                sat = t;
                val = 1f - Math.clamp((my - 136) / 69f, 0f, 1f);
                colorDirty = true;
            }
            case 2 -> {
                hue = Math.min(t, 0.999f);
                colorDirty = true;
            }
            case 3 -> Config.put("picSize", 10 + t * 100);
            case 4 -> Config.put("picHeight", t * 70);
            case 5 -> Config.put("picYaw", -180 + t * 360);
            default -> {
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return false;
        int mx = localX(event.x()), my = localY(event.y());
        int x = RIGHT + 8, w = W - RIGHT - 19;
        var page = category().page();
        dragging = 0;
        if (page == Catalog.Page.SKY && picturePage) {
            if (in(mx, my, x, 138, w, 14)) dragging = 3;
            if (in(mx, my, x, 164, w, 14)) dragging = 4;
            if (in(mx, my, x, 190, w, 14)) dragging = 5;
        } else if (page == Catalog.Page.TEXTURES || page == Catalog.Page.SKY) {
            if (in(mx, my, x, 136, w, 70)) dragging = 1;
            if (in(mx, my, x, 209, w, 12)) dragging = 2;
        }
        if (dragging != 0) {
            drag(mx, my);
            return true;
        }
        for (Zone z : List.copyOf(zones)) {
            if (in(mx, my, z.x, z.y, z.w, z.h)) {
                if (!Textures.busy) z.click.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == 0) return false;
        drag(localX(event.x()), localY(event.y()));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging >= 3) Config.save();
        dragging = 0;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll -= (int) (vertical * 31);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (!event.isAllowedChatCharacter() || search.length() >= 14) return false;
        search += event.codepointAsString();
        scroll = 0;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
