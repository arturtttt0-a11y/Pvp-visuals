package com.pvpvisuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

public class PvpVisuals implements ClientModInitializer {
    private static int hitTicks;
    private static int combo, comboTicks;
    private static boolean wasOnGround = true;
    private static String note = "";
    private static long noteUntil;

    static void notify(String text) {
        note = text;
        noteUntil = System.currentTimeMillis() + 2000;
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        ChinaHat.register();
        KillEffects.register();

        KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.pvpvisuals.menu", GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new MenuScreen());
            }
            if (mc.player == null || mc.level == null) KillEffects.clear();
            else if (!mc.isPaused()) {
                tick(mc, mc.player);
                KillEffects.tick(mc);
            }
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && !player.isSpectator() && entity instanceof LivingEntity) {
                Minecraft mc = Minecraft.getInstance();
                hitTicks = 6;
                combo++;
                comboTicks = 60;
                KillEffects.hit((LivingEntity) entity);
                if (Config.on("Hit particles")) mc.particleEngine.createTrackingEmitter(entity, particle());
                if (Config.on("Hit sound")) player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.3f, 1.8f);
            }
            return InteractionResult.PASS;
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("pvpvisuals", "hud"),
                (graphics, delta) -> render(graphics));
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (graphics, delta) -> {
            if (Config.on("Custom crosshair") && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
                crosshair(graphics, graphics.guiWidth() / 2, graphics.guiHeight() / 2);
            } else {
                vanilla.render(graphics, delta);
            }
        });
    }

    private static SimpleParticleType particle() {
        return switch (Config.particle) {
            case 1 -> ParticleTypes.END_ROD;
            case 2 -> ParticleTypes.HEART;
            case 3 -> ParticleTypes.ENCHANTED_HIT;
            default -> ParticleTypes.CHERRY_LEAVES;
        };
    }

    private static void tick(Minecraft mc, LocalPlayer player) {
        if (hitTicks > 0) hitTicks--;
        if (comboTicks > 0) comboTicks--;
        if (comboTicks == 0 || player.hurtTime > 0) combo = 0;

        boolean jumped = wasOnGround && !player.onGround() && player.getDeltaMovement().y > 0;
        wasOnGround = player.onGround();
        if (jumped && Config.on("Jump circle") && !player.isInvisible()) {
            for (int i = 0; i < 28; i++) {
                double angle = Math.PI * 2 * i / 28;
                double cos = Math.cos(angle), sin = Math.sin(angle);
                mc.level.addParticle(particle(),
                        player.getX() + cos * 0.7, player.getY() + 0.1, player.getZ() + sin * 0.7,
                        cos * 0.05, 0, sin * 0.05);
            }
        }

        boolean moving = player.getDeltaMovement().horizontalDistanceSqr() > 0.005;
        if (Config.on("Trail") && moving && !player.isInvisible() && !mc.options.getCameraType().isFirstPerson()) {
            mc.level.addParticle(particle(), player.getX(), player.getY() + 0.3, player.getZ(), 0, 0, 0);
        }
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || mc.screen instanceof HudEditorScreen) return;
        int w = g.guiWidth(), h = g.guiHeight();

        if (Config.on("Falling petals")) petals(g, w, h);
        Hud.render(g, false);
        if (Config.on("Hit marker") && hitTicks > 0) marker(g, w / 2, h / 2);

        float charge = player.getAttackStrengthScale(0f);
        if (Config.on("Cooldown bar") && charge < 1f) {
            g.fill(w / 2 - 12, h / 2 + 10, w / 2 + 12, h / 2 + 12, Theme.background());
            g.fill(w / 2 - 12, h / 2 + 10, w / 2 - 12 + (int) (24 * charge), h / 2 + 12, Theme.accent());
        }
        if (Config.on("Combo counter") && combo > 1) {
            g.drawCenteredString(mc.font, combo + " combo", w / 2, h / 2 - 20, Theme.accent());
        }
        if (Config.on("Low armor alert") && Hud.lowArmor(player)) {
            g.drawCenteredString(mc.font, "! LOW ARMOR !", w / 2, h / 2 + 30, 0xFFFF5566);
        }
        if (Config.on("Notifications") && System.currentTimeMillis() < noteUntil) {
            int width = mc.font.width(note) + 12;
            Theme.panel(g, w - width - 4, h - 42, width, 16);
            g.drawString(mc.font, note, w - width + 2, h - 38, 0xFFFFFFFF);
        }
    }

    /** Petals drift only along the screen edges so they never cover a fight. */
    private static void petals(GuiGraphics g, int w, int h) {
        double time = System.currentTimeMillis() / 1000.0;
        int edge = w / 8;
        for (int i = 0; i < 16; i++) {
            int base = (i * 37) % Math.max(1, edge);
            int x = (i % 2 == 0 ? base : w - edge + base) + (int) (Math.sin(time + i) * 6);
            int y = (int) ((time * (12 + i % 5 * 4) + i * 71) % (h + 10)) - 5;
            g.fill(x, y, x + 3, y + 2, 0xA0FF9EC7);
            g.fill(x + 1, y + 2, x + 4, y + 3, 0x80FFD1E3);
        }
    }

    private static void crosshair(GuiGraphics g, int x, int y) {
        int c = Theme.accent();
        switch (Config.crosshair) {
            case 1 -> {
                g.fill(x - 5, y, x - 1, y + 1, c);
                g.fill(x + 2, y, x + 6, y + 1, c);
                g.fill(x, y - 5, x + 1, y - 1, c);
                g.fill(x, y + 2, x + 1, y + 6, c);
            }
            case 2 -> {
                for (int i = 0; i < 24; i++) {
                    int px = x + (int) Math.round(Math.cos(Math.PI * i / 12) * 5);
                    int py = y + (int) Math.round(Math.sin(Math.PI * i / 12) * 5);
                    g.fill(px, py, px + 1, py + 1, c);
                }
                g.fill(x, y, x + 1, y + 1, c);
            }
            case 3 -> Theme.blossom(g, x, y);
            default -> g.fill(x - 1, y - 1, x + 1, y + 1, c);
        }
    }

    private static void marker(GuiGraphics g, int cx, int cy) {
        for (int i = 4; i < 8; i++) {
            for (int dx : new int[]{-1, 1}) {
                for (int dy : new int[]{-1, 1}) {
                    g.fill(cx + dx * i, cy + dy * i, cx + dx * i + 1, cy + dy * i + 1, Theme.accent());
                }
            }
        }
    }
}
