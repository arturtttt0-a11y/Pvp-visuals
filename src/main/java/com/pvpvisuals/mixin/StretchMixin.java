package com.pvpvisuals.mixin;

import com.pvpvisuals.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stretched resolution: draws the world as if the window had another aspect ratio. */
@Mixin(GameRenderer.class)
public class StretchMixin {
    @Inject(method = "getProjectionMatrix", at = @At("RETURN"))
    private void pvpvisuals$stretch(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        if (Config.stretch <= 0f) return;
        var window = Minecraft.getInstance().getWindow();
        if (window.getHeight() == 0) return;
        float actual = window.getWidth() / (float) window.getHeight();
        Matrix4f matrix = cir.getReturnValue();
        matrix.m00(matrix.m00() * actual / Config.stretch);
    }
}
