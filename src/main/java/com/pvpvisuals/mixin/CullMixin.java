package com.pvpvisuals.mixin;

import com.pvpvisuals.Config;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Skips drawing dropped items that are far from the camera. */
@Mixin(EntityRenderDispatcher.class)
public class CullMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void pvpvisuals$farItems(Entity entity, Frustum frustum, double x, double y, double z,
                                     CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof ItemEntity && Config.on("Hide far items")
                && entity.distanceToSqr(x, y, z) > 24 * 24) {
            cir.setReturnValue(false);
        }
    }
}
