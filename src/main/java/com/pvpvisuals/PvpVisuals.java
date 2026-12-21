package com.pvpvisuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class PvpVisuals implements ClientModInitializer {
    private static final int BG = 0xB0101018;
    private static final int WHITE = 0xFFFFFFFF;

    private static int hitTicks;
    private static int combo, comboTicks;
    private static String note = "";
    private static long noteUntil;

    static void notify(String text) {
        note = text;
        noteUntil = System.currentTimeMillis() + 2000;
    }
    private static boolean wasOnGround = true;

    @Override
    public void onInitializeClient() {
        Config.load();
        ChinaHat.register();

        KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.pvpvisuals.menu", GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new MenuScreen());
            }
            if (mc.player != null && mc.level != null && !mc.isPaused()) tick(mc, mc.player);
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            Minecraft mc = Minecraft.getInstance();
            if (level.isClientSide() && !player.isSpectator() && entity instanceof LivingEntity) {
                hitTicks = 6;
                combo++;
                comboTicks = 60;
                if (Config.on("Hit particles")) {
                    mc.particleEngine.createTrackingEmitter(entity, ParticleTypes.END_ROD);
                    mc.particleEngine.createTrackingEmitter(entity, ParticleTypes.ENCHANTED_HIT);
                }
            }
            return InteractionResult.PASS;
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("pvpvisuals", "hud"),
                (graphics, delta) -> render(graphics));
    }

    private static void tick(Minecraft mc, LocalPlayer player) {
        if (hitTicks > 0) hitTicks--;
        if (comboTicks > 0) comboTicks--;
        if (comboTicks == 0 || player.hurtTime > 0) combo = 0;

        boolean jumped = wasOnGround && !player.onGround() && player.getDeltaMovement().y > 0;
        wasOnGround = player.onGround();
        if (jumped && Config.on("Jump circle")) {
            for (int i = 0; i < 36; i++) {
                double angle = Math.PI * 2 * i / 36;
                double cos = Math.cos(angle), sin = Math.sin(angle);
                mc.level.addParticle(ParticleTypes.END_ROD,
                        player.getX() + cos * 0.6, player.getY() + 0.05, player.getZ() + sin * 0.6,
                        cos * 0.06, 0, sin * 0.06);
            }
        }

        boolean moving = player.getDeltaMovement().horizontalDistanceSqr() > 0.005;
        if (Config.on("Trail") && moving && !player.isInvisible() && !mc.options.getCameraType().isFirstPerson()) {
            mc.level.addParticle(ParticleTypes.END_ROD,
                    player.getX(), player.getY() + 0.2, player.getZ(), 0, 0, 0);
        }
    }

    /** Accent color that slowly shifts between purple and cyan. */
    static int accent() {
        double t = (Math.sin(System.currentTimeMillis() / 700.0) + 1) / 2;
        int[][] pairs = {{0xAA50FF, 0x32DCFF}, {0xFF2850, 0xFF8C3C}, {0x50FF78, 0xC8FF3C},
                {0xFFB428, 0xFFF078}, {0x78C8FF, 0xF0FFFF}};
        int from = pairs[Config.theme][0], to = pairs[Config.theme][1];
        int color = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 0xFF, b = to >> shift & 0xFF;
            color |= (int) (a + (b - a) * t) << shift;
        }
        return color;
    }

    /** Dark panel with cut corners and an accent line on top. */
    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 1, y, x + w - 1, y + h, BG);
        g.fill(x, y + 1, x + 1, y + h - 1, BG);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, BG);
        g.fill(x + 1, y, x + w - 1, y + 1, accent());
    }

    private static void label(GuiGraphics g, String text, int x, int y) {
        var font = Minecraft.getInstance().font;
        panel(g, x, y, font.width(text) + 10, 15);
        g.drawString(font, text, x + 5, y + 4, WHITE);
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight();

        if (Config.on("Watermark")) {
            var connection = mc.getConnection();
            var info = connection == null ? null : connection.getPlayerInfo(player.getUUID());
            int ping = info == null ? 0 : info.getLatency();
            label(g, "PvP Visuals | " + mc.getFps() + " fps | " + ping + " ms", 4, 4);
        }
        if (Config.on("Coordinates")) {
            label(g, String.format("XYZ %d %d %d",
                    player.getBlockX(), player.getBlockY(), player.getBlockZ()), 4, h - 19);
        }
        if (Config.on("Armor HUD")) armor(g, player, w / 2 + 96, h - 20);
        if (Config.on("Potion HUD")) effects(g, player);
        if (Config.on("Target HUD")) target(g, w / 2 + 14, h / 2 + 14);
        if (Config.on("Keystrokes")) keys(g, 4, h / 2 - 30);
        if (Config.on("Hit marker") && hitTicks > 0) marker(g, w / 2, h / 2);

        float charge = player.getAttackStrengthScale(0f);
        if (Config.on("Cooldown bar") && charge < 1f) {
            g.fill(w / 2 - 12, h / 2 + 10, w / 2 + 12, h / 2 + 12, BG);
            g.fill(w / 2 - 12, h / 2 + 10, w / 2 - 12 + (int) (24 * charge), h / 2 + 12, accent());
        }
        if (Config.on("Combo counter") && combo > 1) {
            g.drawCenteredString(mc.font, combo + " combo", w / 2, h / 2 - 20, accent());
        }
        if (Config.on("Module list")) {
            int y = 4;
            var names = Config.VALUES.keySet().stream().filter(Config::on)
                    .sorted((a, b) -> mc.font.width(b) - mc.font.width(a)).toList();
            for (String name : names) {
                int x = w - mc.font.width(name) - 8;
                g.fill(x, y, w - 2, y + 11, BG);
                g.fill(w - 2, y, w, y + 11, accent());
                g.drawString(mc.font, name, x + 3, y + 2, accent());
                y += 11;
            }
        }
        if (Config.on("Notifications") && System.currentTimeMillis() < noteUntil) {
            label(g, note, w - mc.font.width(note) - 14, h - 40);
        }
    }

    private static void armor(GuiGraphics g, LocalPlayer player, int x, int y) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            g.renderItem(stack, x, y);
            if (stack.isDamageableItem()) {
                int percent = 100 * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
                int color = percent > 50 ? 0xFF55FF77 : percent > 20 ? 0xFFFFD040 : 0xFFFF4040;
                g.drawCenteredString(Minecraft.getInstance().font, percent + "%", x + 8, y - 9, color);
            }
            x += 24;
        }
    }

    private static void effects(GuiGraphics g, LocalPlayer player) {
        var font = Minecraft.getInstance().font;
        int y = 23;
        for (MobEffectInstance effect : player.getActiveEffects()) {
            int seconds = effect.getDuration() / 20;
            String time = effect.isInfiniteDuration() ? "∞" : String.format("%d:%02d", seconds / 60, seconds % 60);
            String text = effect.getEffect().value().getDisplayName().getString()
                    + " " + (effect.getAmplifier() + 1) + "  " + time;
            label(g, text, 4, y);
            y += 18;
        }
    }

    /** Shown only while the crosshair is on a visible entity, so it never reveals hidden players. */
    private static void target(GuiGraphics g, int x, int y) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.crosshairPickEntity instanceof LivingEntity target) || target.isInvisible()) return;
        float ratio = Math.clamp(target.getHealth() / target.getMaxHealth(), 0f, 1f);
        String name = target.getDisplayName().getString();
        int w = Math.max(110, mc.font.width(name) + 12);
        panel(g, x, y, w, 34);
        g.drawString(mc.font, name, x + 6, y + 5, WHITE);
        g.drawString(mc.font, String.format("%.1f HP", target.getHealth()), x + 6, y + 16, 0xFFBBBBCC);
        g.fill(x + 6, y + 27, x + w - 6, y + 30, 0xFF303040);
        g.fill(x + 6, y + 27, x + 6 + (int) ((w - 12) * ratio), y + 30, accent());
    }

    private static void keys(GuiGraphics g, int x, int y) {
        var o = Minecraft.getInstance().options;
        key(g, "W", o.keyUp.isDown(), x + 20, y, 18);
        key(g, "A", o.keyLeft.isDown(), x, y + 20, 18);
        key(g, "S", o.keyDown.isDown(), x + 20, y + 20, 18);
        key(g, "D", o.keyRight.isDown(), x + 40, y + 20, 18);
        key(g, "LMB", o.keyAttack.isDown(), x, y + 40, 28);
        key(g, "RMB", o.keyUse.isDown(), x + 30, y + 40, 28);
        key(g, "SPACE", o.keyJump.isDown(), x, y + 60, 58);
    }

    private static void key(GuiGraphics g, String text, boolean down, int x, int y, int w) {
        g.fill(x, y, x + w, y + 18, down ? accent() : BG);
        g.drawCenteredString(Minecraft.getInstance().font, text, x + w / 2, y + 5, WHITE);
    }

    private static void marker(GuiGraphics g, int cx, int cy) {
        for (int i = 4; i < 8; i++) {
            for (int dx : new int[]{-1, 1}) {
                for (int dy : new int[]{-1, 1}) {
                    g.fill(cx + dx * i, cy + dy * i, cx + dx * i + 1, cy + dy * i + 1, accent());
                }
            }
        }
    }
}
