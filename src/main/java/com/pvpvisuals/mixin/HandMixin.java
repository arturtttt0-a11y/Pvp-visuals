package com.pvpvisuals.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pvpvisuals.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves the first-person hands and adds a swing animation. Looks only; attacks are untouched. */
@Mixin(ItemInHandRenderer.class)
public class HandMixin {
    @Inject(method = "renderArmWithItem", require = 0,
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",
                    ordinal = 0, shift = At.Shift.AFTER))
    private void pvpvisuals$hand(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose,
                                 @Local(argsOnly = true) InteractionHand hand) {
        float side = hand == InteractionHand.MAIN_HAND ? 1f : -1f;
        switch (Config.hand) {
            case 1 -> pose.translate(side * 0.18f, -0.08f, -0.25f); // Small: further and to the side
            case 2 -> pose.translate(0f, -0.18f, 0f);              // Low
            case 3 -> pose.translate(0f, 0f, -0.35f);              // Far
            default -> {
            }
        }
        var player = Minecraft.getInstance().player;
        if (player == null || hand != InteractionHand.MAIN_HAND || Config.swing == 0) return;
        float progress = player.getAttackAnim(
                Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
        if (progress <= 0f) return;
        float wave = (float) Math.sin(Math.sqrt(progress) * Math.PI);
        // rotate around the item, not around the camera
        pose.translate(0.56f, -0.52f, -0.72f);
        if (Config.swing == 1) pose.mulPose(Axis.YP.rotationDegrees(progress * 360f));
        else pose.mulPose(Axis.ZP.rotationDegrees(wave * 45f));
        pose.translate(-0.56f, 0.52f, 0.72f);
    }
}
