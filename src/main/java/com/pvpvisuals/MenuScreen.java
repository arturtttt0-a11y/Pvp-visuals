package com.pvpvisuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Click GUI: one column per category plus a style column with a color bar. */
public class MenuScreen extends Screen {
    private static final int COL = 92, ROW = 14;

    private static final float[] RATIOS = {0f, 16f / 9, 16f / 10, 4f / 3, 5f / 4, 1f};
    private static final String[] RATIO_NAMES = {"Off", "16:9", "16:10", "4:3", "5:4", "1:1"};
    private static final float MIN_RATIO = 1f, MAX_RATIO = 2.4f;

    private static String ratioName() {
        for (int i = 0; i < RATIOS.length; i++) {
            if (Math.abs(RATIOS[i] - Config.stretch) < 0.001f) return RATIO_NAMES[i];
        }
        return String.format("%.2f:1", Config.stretch);
    }

    private static void nextRatio() {
        for (int i = 0; i < RATIOS.length; i++) {
            if (Math.abs(RATIOS[i] - Config.stretch) < 0.001f) {
                Config.stretch = RATIOS[(i + 1) % RATIOS.length];
                return;
            }
        }
        Config.stretch = 0f;
    }

    private int stretchY() {
        return barY() + 16;
    }

    private record Entry(int x, int y, String text, boolean active, Runnable click) {
    }

    public MenuScreen() {
        super(Component.literal("PvP Visuals"));
    }

    /** The menu shrinks to fit narrow windows. */
    private float fit() {
        return Math.min(1f, width / (float) ((COL + 4) * (Config.CATEGORIES.size() + 1) + 4));
    }

    private int left() {
        return (int) (width / fit()) / 2 - (COL + 4) * (Config.CATEGORIES.size() + 1) / 2;
    }

    private int top() {
        return Math.max(4, (int) (height / fit()) / 2 - 105);
    }

    private static int next(int value, String[] options) {
        return (value + 1) % options.length;
    }

    private List<Entry> entries() {
        List<Entry> list = new ArrayList<>();
        int x = left();
        for (var category : Config.CATEGORIES.entrySet()) {
            int y = top() + ROW + 2;
            for (String key : category.getValue()) {
                list.add(new Entry(x, y, key, Config.on(key), () -> {
                    Config.VALUES.put(key, !Config.on(key));
                    PvpVisuals.notify(key + (Config.on(key) ? " ON" : " OFF"));
                }));
                y += ROW;
            }
            x += COL + 4;
        }
        List<Entry> style = new ArrayList<>();
        int sx = x, y = top() + ROW + 2;
        style.add(new Entry(sx, y, "Theme: " + Config.THEMES[Config.theme], false,
                () -> Config.theme = next(Config.theme, Config.THEMES)));
        style.add(new Entry(sx, y += ROW, "Hand: " + Config.HANDS[Config.hand], false,
                () -> Config.hand = next(Config.hand, Config.HANDS)));
        style.add(new Entry(sx, y += ROW, "Swing: " + Config.SWINGS[Config.swing], false,
                () -> Config.swing = next(Config.swing, Config.SWINGS)));
        style.add(new Entry(sx, y += ROW, "Particle: " + Config.PARTICLES[Config.particle], false,
                () -> Config.particle = next(Config.particle, Config.PARTICLES)));
        style.add(new Entry(sx, y += ROW, "Aim: " + Config.CROSSHAIRS[Config.crosshair], false,
                () -> Config.crosshair = next(Config.crosshair, Config.CROSSHAIRS)));
        style.add(new Entry(sx, y += ROW, String.format("HUD size: %.0f%%", Config.scale * 100), false,
                () -> Config.scale = Config.scale >= 1.45f ? 0.6f : Config.scale + 0.1f));
        style.add(new Entry(sx, y += ROW, String.format("Panels: %.0f%%", Config.opacity * 100), false,
                () -> Config.opacity = Config.opacity >= 0.95f ? 0.2f : Config.opacity + 0.15f));
        style.add(new Entry(sx, y += ROW, "Kill: " + Config.KILLS[Config.kill], false,
                () -> Config.kill = next(Config.kill, Config.KILLS)));
        style.add(new Entry(sx, y += ROW, "Stretch: " + ratioName(), false, MenuScreen::nextRatio));
        style.add(new Entry(sx, y += ROW, "Edit HUD...", false,
                () -> minecraft.setScreen(new HudEditorScreen())));
        style.add(new Entry(sx, y + ROW, "Boost FPS", false, Optimizer::apply));
        list.addAll(style);
        return list;
    }

    /** y of the rainbow bar that picks the custom color */
    private int barY() {
        return top() + ROW + 2 + ROW * 11 + 4;
    }

    private int barX() {
        return left() + (COL + 4) * Config.CATEGORIES.size();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        float s = fit();
        mouseX = (int) (mouseX / s);
        mouseY = (int) (mouseY / s);
        g.pose().pushMatrix();
        g.pose().scale(s, s);
        int x = left(), top = top();
        List<String> titles = new ArrayList<>(Config.CATEGORIES.keySet());
        titles.add("Style");
        for (String title : titles) {
            g.fill(x, top, x + COL, top + ROW, 0xF0201420);
            g.fill(x, top + ROW, x + COL, top + ROW + 2, Theme.accent());
            g.drawCenteredString(font, title, x + COL / 2, top + 3, 0xFFFFFFFF);
            if (Config.theme == 0) Theme.blossom(g, x + 8, top + 7);
            x += COL + 4;
        }
        for (Entry e : entries()) {
            boolean hover = inside(e, mouseX, mouseY);
            g.fill(e.x, e.y, e.x + COL, e.y + ROW, hover ? 0xE0442A3C : Theme.background());
            if (e.active) g.fill(e.x, e.y, e.x + 2, e.y + ROW, Theme.accent());
            g.drawString(font, e.text, e.x + 5, e.y + 3, e.active ? 0xFFFFFFFF : 0xFFBBAAB4);
        }
        for (int i = 0; i < COL; i++) {
            g.fill(barX() + i, barY(), barX() + i + 1, barY() + 10, 0xFF000000 | Theme.hsv(i / (float) COL, 0.7f, 1f));
        }
        int mark = barX() + (int) (Config.hue * (COL - 1));
        g.fill(mark, barY() - 2, mark + 1, barY() + 12, 0xFFFFFFFF);
        // drag-free slider for any ratio between 1:1 and 2.4:1
        g.fill(barX(), stretchY(), barX() + COL, stretchY() + 10, Theme.background());
        if (Config.stretch > 0f) {
            int knob = barX() + (int) ((Config.stretch - MIN_RATIO) / (MAX_RATIO - MIN_RATIO) * (COL - 1));
            g.fill(knob - 1, stretchY(), knob + 1, stretchY() + 10, Theme.accent());
        }
        g.drawCenteredString(font, "any ratio", barX() + COL / 2, stretchY() + 1, 0xFFBBAAB4);
        g.pose().popMatrix();
    }

    private static boolean inside(Entry e, double mx, double my) {
        return mx >= e.x && mx < e.x + COL && my >= e.y && my < e.y + ROW;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x() / fit(), my = event.y() / fit();
        if (event.button() == 0) {
            if (mx >= barX() && mx < barX() + COL && my >= barY() && my < barY() + 10) {
                Config.hue = (float) ((mx - barX()) / COL);
                Config.theme = Config.THEMES.length - 1;
                Config.save();
                return true;
            }
            if (mx >= barX() && mx < barX() + COL && my >= stretchY() && my < stretchY() + 10) {
                Config.stretch = MIN_RATIO + (float) ((mx - barX()) / (COL - 1)) * (MAX_RATIO - MIN_RATIO);
                Config.stretch = Math.min(Config.stretch, MAX_RATIO);
                Config.save();
                return true;
            }
            for (Entry e : entries()) {
                if (inside(e, mx, my)) {
                    e.click.run();
                    Config.save();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
