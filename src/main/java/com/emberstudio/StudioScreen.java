package com.emberstudio;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pick a thing on the left, then a color on the right. */
public class StudioScreen extends Screen {
    private static final String[] COLORS = {"Red", "Orange", "Gold", "Green", "Mint", "Blue", "Purple", "Pink"};
    private static final float[] HUES = {0f, 0.07f, 0.14f, 0.33f, 0.45f, 0.6f, 0.76f, 0.92f};
    private String target = "Sword";
    private String status = "";

    public StudioScreen() {
        super(Component.literal("Ember Studio"));
    }

    @Override
    protected void init() {
        int left = width / 2 - 140, top = height / 2 - 100;
        int i = 0;
        for (String name : Studio.TARGETS.keySet()) {
            button(name.equals(target) ? "> " + name : name, left, top + i++ * 22, 100, () -> {
                target = name;
                rebuildWidgets();
            });
        }
        int x = left + 116;
        for (int c = 0; c < COLORS.length; c++) {
            float hue = HUES[c];
            button(COLORS[c], x + (c % 2) * 84, top + (c / 2) * 22, 80, () -> status = Studio.recolor(target, hue));
        }
        if (Studio.takesDrawing(target)) {
            button("My drawing", x, top + 96, 80, () -> status = Studio.drawing(target));
        }
        button("Reset", x + 84, top + 96, 80, () -> status = Studio.reset(target));
        button("Done", x, top + 176, 164, this::onClose);
    }

    private void button(String text, int x, int y, int w, Runnable click) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> click.run()).bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "Ember Studio", width / 2, height / 2 - 114, 0xFFFF9A3C);
        g.drawCenteredString(font, status, width / 2, height / 2 + 102, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
