package com.pvpvisuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

/** A cone above your own head, visible only to you in third person. */
final class ChinaHat {
    static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(ChinaHat::render);
    }

    private static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!Config.on("China Hat") || player == null || player.isInvisible()
                || mc.options.getCameraType().isFirstPerson()) return;

        float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 pos = player.getPosition(delta).subtract(mc.gameRenderer.getMainCamera().position());
        PoseStack matrices = context.matrices();
        matrices.pushPose();
        matrices.translate(pos.x, pos.y + player.getBbHeight() + 0.02, pos.z);
        PoseStack.Pose pose = matrices.last();
        VertexConsumer buffer = context.consumers().getBuffer(RenderTypes.debugQuads());
        int rim = PvpVisuals.accent() & 0x00FFFFFF | 0x90000000;
        int tip = 0xD0FFFFFF;
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40, b = Math.PI * 2 * (i + 1) / 40;
            buffer.addVertex(pose, 0f, 0.3f, 0f).setColor(tip);
            buffer.addVertex(pose, (float) Math.cos(a) * 0.55f, 0f, (float) Math.sin(a) * 0.55f).setColor(rim);
            buffer.addVertex(pose, (float) Math.cos(b) * 0.55f, 0f, (float) Math.sin(b) * 0.55f).setColor(rim);
            buffer.addVertex(pose, 0f, 0.3f, 0f).setColor(tip);
        }
        matrices.popPose();
    }
}
