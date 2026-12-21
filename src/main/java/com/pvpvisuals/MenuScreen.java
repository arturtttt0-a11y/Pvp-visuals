package com.pvpvisuals;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    public MenuScreen() {
        super(Component.literal("PvP Visuals"));
    }

    @Override
    protected void init() {
        int i = 0;
        for (String key : Config.VALUES.keySet()) {
            int x = width / 2 - 154 + (i % 2) * 158;
            int y = height / 2 - 60 + (i / 2) * 24;
            addRenderableWidget(Button.builder(label(key), button -> {
                Config.VALUES.put(key, !Config.on(key));
                button.setMessage(label(key));
                Config.save();
            }).bounds(x, y, 150, 20).build());
            i++;
        }
    }

    private static Component label(String key) {
        return Component.literal(key + ": " + (Config.on(key) ? "ON" : "OFF"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
