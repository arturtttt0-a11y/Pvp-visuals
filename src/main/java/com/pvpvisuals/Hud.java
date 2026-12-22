package com.pvpvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Movable HUD elements. Each draws at (0, 0) and returns its size. */
public final class Hud {
    private static final int WHITE = 0xFFFFFFFF;
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private interface Drawer {
        int[] draw(GuiGraphics g, LocalPlayer player, boolean editing);
    }

    private record Element(String key, float x, float y, Drawer drawer) {
    }

    /** Screen rectangle of an element drawn in the last frame. */
    public record Box(String key, int x, int y, int w, int h) {
    }

    private static final List<Element> ELEMENTS = List.of(
            new Element("Watermark", 0.01f, 0.01f, Hud::watermark),
            new Element("Coordinates", 0.01f, 0.2f, Hud::coordinates),
            new Element("Armor HUD", 1f, 0.55f, Hud::armor),
            new Element("Potion HUD", 0.01f, 0.09f, Hud::potions),
            new Element("Target HUD", 0.53f, 0.56f, Hud::target),
            new Element("Keystrokes", 0.01f, 0.38f, Hud::keys),
            new Element("Module list", 1f, 0f, Hud::modules),
            new Element("Clock", 0.42f, 0.01f, Hud::clock),
            new Element("Speed", 0.01f, 0.28f, Hud::speed),
            new Element("Item counter", 1f, 0.72f, Hud::counter));

    public static List<Box> render(GuiGraphics g, boolean editing) {
        List<Box> boxes = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return boxes;
        for (Element e : ELEMENTS) {
            if (!Config.on(e.key)) continue;
            float[] pos = Config.POSITIONS.getOrDefault(e.key, new float[]{e.x, e.y});
            // first pass off screen to measure, second pass in place
            g.pose().pushMatrix();
            g.pose().translate(-10000f, -10000f);
            int[] size = e.drawer.draw(g, player, editing);
            g.pose().popMatrix();
            if (size[0] == 0) continue;
            int w = Math.round(size[0] * Config.scale), h = Math.round(size[1] * Config.scale);
            int x = Math.clamp(Math.round(pos[0] * g.guiWidth()), 0, Math.max(0, g.guiWidth() - w));
            int y = Math.clamp(Math.round(pos[1] * g.guiHeight()), 0, Math.max(0, g.guiHeight() - h));
            g.pose().pushMatrix();
            g.pose().translate((float) x, (float) y);
            g.pose().scale(Config.scale, Config.scale);
            e.drawer.draw(g, player, editing);
            g.pose().popMatrix();
            boxes.add(new Box(e.key, x, y, w, h));
        }
        return boxes;
    }

    private static int[] label(GuiGraphics g, String text) {
        var font = Minecraft.getInstance().font;
        int w = font.width(text) + 12;
        Theme.panel(g, 0, 0, w, 16);
        g.drawString(font, text, 6, 4, WHITE);
        return new int[]{w, 16};
    }

    private static int[] watermark(GuiGraphics g, LocalPlayer player, boolean editing) {
        Minecraft mc = Minecraft.getInstance();
        var connection = mc.getConnection();
        var info = connection == null ? null : connection.getPlayerInfo(player.getUUID());
        int ping = info == null ? 0 : info.getLatency();
        return label(g, "PvP Visuals | " + mc.getFps() + " fps | " + ping + " ms");
    }

    private static int[] coordinates(GuiGraphics g, LocalPlayer player, boolean editing) {
        return label(g, "XYZ " + player.getBlockX() + " " + player.getBlockY() + " " + player.getBlockZ()
                + "  " + player.getDirection().getName());
    }

    private static int[] clock(GuiGraphics g, LocalPlayer player, boolean editing) {
        return label(g, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
    }

    private static int[] speed(GuiGraphics g, LocalPlayer player, boolean editing) {
        double blocks = Math.hypot(player.getX() - player.xo, player.getZ() - player.zo) * 20;
        return label(g, String.format("%.1f b/s", blocks));
    }

    private static int[] armor(GuiGraphics g, LocalPlayer player, boolean editing) {
        List<ItemStack> worn = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty()) worn.add(stack);
        }
        if (worn.isEmpty()) return editing ? label(g, "Armor HUD") : new int[]{0, 0};
        int w = worn.size() * 24 + 6;
        Theme.panel(g, 0, 0, w, 32);
        int x = 7;
        for (ItemStack stack : worn) {
            g.renderItem(stack, x, 4);
            if (stack.isDamageableItem()) {
                int percent = durability(stack);
                int color = percent > 50 ? 0xFF55FF77 : percent > 20 ? 0xFFFFD040 : 0xFFFF4040;
                g.drawCenteredString(Minecraft.getInstance().font, percent + "%", x + 8, 22, color);
            }
            x += 24;
        }
        return new int[]{w, 32};
    }

    static int durability(ItemStack stack) {
        return 100 * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
    }

    static boolean lowArmor(LocalPlayer player) {
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isDamageableItem() && durability(stack) <= 15) return true;
        }
        return false;
    }

    private static int[] potions(GuiGraphics g, LocalPlayer player, boolean editing) {
        var font = Minecraft.getInstance().font;
        List<String> lines = new ArrayList<>();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            int seconds = effect.getDuration() / 20;
            String time = effect.isInfiniteDuration() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
            lines.add(effect.getEffect().value().getDisplayName().getString()
                    + " " + (effect.getAmplifier() + 1) + "  " + time);
        }
        if (lines.isEmpty()) return editing ? label(g, "Potion HUD") : new int[]{0, 0};
        int w = lines.stream().mapToInt(font::width).max().orElse(0) + 12;
        int h = lines.size() * 11 + 6;
        Theme.panel(g, 0, 0, w, h);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), 6, 4 + i * 11, WHITE);
        return new int[]{w, h};
    }

    /** Shown only while the crosshair is on a visible entity, so it never reveals hidden players. */
    private static int[] target(GuiGraphics g, LocalPlayer player, boolean editing) {
        Minecraft mc = Minecraft.getInstance();
        LivingEntity target = mc.crosshairPickEntity instanceof LivingEntity living && !living.isInvisible()
                ? living : null;
        if (target == null) return editing ? label(g, "Target HUD") : new int[]{0, 0};
        float ratio = Math.clamp(target.getHealth() / target.getMaxHealth(), 0f, 1f);
        String name = target.getDisplayName().getString();
        int w = Math.max(116, mc.font.width(name) + 16);
        Theme.panel(g, 0, 0, w, 36);
        g.drawString(mc.font, name, 7, 5, WHITE);
        g.drawString(mc.font, String.format("%.1f HP", target.getHealth()), 7, 16, 0xFFDDCCD5);
        g.fill(7, 28, w - 7, 31, 0xFF40303A);
        g.fill(7, 28, 7 + (int) ((w - 14) * ratio), 31, Theme.accent());
        return new int[]{w, 36};
    }

    private static int[] keys(GuiGraphics g, LocalPlayer player, boolean editing) {
        var o = Minecraft.getInstance().options;
        key(g, "W", o.keyUp.isDown(), 20, 0, 18);
        key(g, "A", o.keyLeft.isDown(), 0, 20, 18);
        key(g, "S", o.keyDown.isDown(), 20, 20, 18);
        key(g, "D", o.keyRight.isDown(), 40, 20, 18);
        key(g, "LMB", o.keyAttack.isDown(), 0, 40, 28);
        key(g, "RMB", o.keyUse.isDown(), 30, 40, 28);
        key(g, "SPACE", o.keyJump.isDown(), 0, 60, 58);
        return new int[]{58, 78};
    }

    private static void key(GuiGraphics g, String text, boolean down, int x, int y, int w) {
        g.fill(x, y, x + w, y + 18, down ? Theme.accent() : Theme.background());
        g.drawCenteredString(Minecraft.getInstance().font, text, x + w / 2, y + 5, WHITE);
    }

    private static int[] modules(GuiGraphics g, LocalPlayer player, boolean editing) {
        var font = Minecraft.getInstance().font;
        var names = Config.VALUES.keySet().stream().filter(Config::on)
                .sorted((a, b) -> font.width(b) - font.width(a)).toList();
        if (names.isEmpty()) return new int[]{0, 0};
        int w = font.width(names.getFirst()) + 8;
        int y = 0;
        for (String name : names) {
            int x = w - font.width(name) - 8;
            g.fill(x, y, w - 2, y + 10, Theme.background());
            g.fill(w - 2, y, w, y + 10, Theme.accent());
            g.drawString(font, name, x + 3, y + 1, Theme.accent());
            y += 10;
        }
        return new int[]{w, y};
    }

    private static int[] counter(GuiGraphics g, LocalPlayer player, boolean editing) {
        Item[] items = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.ARROW};
        Theme.panel(g, 0, 0, items.length * 22 + 6, 24);
        int x = 6;
        for (Item item : items) {
            int count = 0;
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (stack.is(item)) count += stack.getCount();
            }
            g.renderItem(new ItemStack(item), x, 4);
            g.drawString(Minecraft.getInstance().font, Integer.toString(count), x + 11, 14, WHITE);
            x += 22;
        }
        return new int[]{items.length * 22 + 6, 24};
    }
}
