package com.pvpvisuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Drag HUD elements with the left button; right click resets one. */
public class HudEditorScreen extends Screen {
    private List<Hud.Box> boxes = List.of();
    private String dragging;
    private double grabX, grabY;

    public HudEditorScreen() {
        super(Component.literal("HUD editor"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        boxes = Hud.render(g, true);
        for (Hud.Box b : boxes) {
            int c = Theme.accent();
            g.fill(b.x() - 1, b.y() - 1, b.x() + b.w() + 1, b.y(), c);
            g.fill(b.x() - 1, b.y() + b.h(), b.x() + b.w() + 1, b.y() + b.h() + 1, c);
            g.fill(b.x() - 1, b.y(), b.x(), b.y() + b.h(), c);
            g.fill(b.x() + b.w(), b.y(), b.x() + b.w() + 1, b.y() + b.h(), c);
        }
        g.drawCenteredString(font, "Drag to move · right click to reset · Esc to save",
                width / 2, height / 2 - 30, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Hud.Box b : boxes) {
            if (event.x() >= b.x() && event.x() < b.x() + b.w() && event.y() >= b.y() && event.y() < b.y() + b.h()) {
                if (event.button() == 1) {
                    Config.POSITIONS.remove(b.key());
                } else {
                    dragging = b.key();
                    grabX = event.x() - b.x();
                    grabY = event.y() - b.y();
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        Config.POSITIONS.put(dragging, new float[]{
                (float) Math.clamp((event.x() - grabX) / width, 0, 1),
                (float) Math.clamp((event.y() - grabY) / height, 0, 1)});
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
