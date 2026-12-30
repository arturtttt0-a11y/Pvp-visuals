package com.emberstudio;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

public class EmberStudio implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        Sky.register();
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.emberstudio.menu", GLFW.GLFW_KEY_O, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new StudioScreen());
            }
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && !player.isSpectator() && entity instanceof LivingEntity) {
                var sound = Effects.sound(Config.get("sound", "Off"));
                if (sound != null) player.playSound(sound, 0.4f, 1.4f);
                var particle = Effects.particle(Config.get("particle", "Off"));
                if (particle != null) Minecraft.getInstance().particleEngine.createTrackingEmitter(entity, particle);
            }
            return InteractionResult.PASS;
        });
    }
}
