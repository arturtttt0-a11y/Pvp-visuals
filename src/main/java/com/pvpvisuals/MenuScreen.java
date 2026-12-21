package com.pvpvisuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Click GUI: one column per category plus a style column. */
public class MenuScreen extends Screen {
    private static final int COL = 96, ROW = 16;

    private record Entry(int x, int y, String text, boolean active, Runnable click) {
    }

    public MenuScreen() {
        super(Component.literal("PvP Visuals"));
    }

    private List<Entry> entries() {
        List<Entry> list = new ArrayList<>();
        int x = width / 2 - (COL + 4) * 2;
        int top = height / 2 - 70;
        for (var category : Config.CATEGORIES.entrySet()) {
            int y = top + ROW + 2;
            for (String key : category.getValue()) {
                list.add(new Entry(x, y, key, Config.on(key), () -> {
                    Config.VALUES.put(key, !Config.on(key));
                    PvpVisuals.notify(key + (Config.on(key) ? " ON" : " OFF"));
                }));
                y += ROW;
            }
            x += COL + 4;
        }
        int y = top + ROW + 2;
        list.add(new Entry(x, y, "Theme: " + Config.THEMES[Config.theme], false,
                () -> Config.theme = (Config.theme + 1) % Config.THEMES.length));
        list.add(new Entry(x, y + ROW, "Hand: " + Config.HANDS[Config.hand], false,
                () -> Config.hand = (Config.hand + 1) % Config.HANDS.length));
        list.add(new Entry(x, y + ROW * 2, "Swing: " + Config.SWINGS[Config.swing], false,
                () -> Config.swing = (Config.swing + 1) % Config.SWINGS.length));
        return list;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = width / 2 - (COL + 4) * 2;
        int top = height / 2 - 70;
        List<String> titles = new ArrayList<>(Config.CATEGORIES.keySet());
        titles.add("Style");
        for (String title : titles) {
            g.fill(x, top, x + COL, top + ROW, 0xF0181824);
            g.fill(x, top + ROW, x + COL, top + ROW + 2, PvpVisuals.accent());
            g.drawCenteredString(font, title, x + COL / 2, top + 4, 0xFFFFFFFF);
            x += COL + 4;
        }
        for (Entry e : entries()) {
            boolean hover = inside(e, mouseX, mouseY);
            g.fill(e.x, e.y, e.x + COL, e.y + ROW, hover ? 0xE0303044 : 0xD0101018);
            if (e.active) g.fill(e.x, e.y, e.x + 2, e.y + ROW, PvpVisuals.accent());
            g.drawString(font, e.text, e.x + 6, e.y + 4, e.active ? 0xFFFFFFFF : 0xFFAAAABB);
        }
    }

    private static boolean inside(Entry e, double mx, double my) {
        return mx >= e.x && mx < e.x + COL && my >= e.y && my < e.y + ROW;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Entry e : entries()) {
                if (inside(e, event.x(), event.y())) {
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
