package com.pvpvisuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Cartoon animations where something you hit dies. Drawn only on your screen. */
public final class KillEffects {
    private static final int LENGTH = 50; // ticks

    private static final class Scene {
        final Vec3 pos;
        final float yaw; // turns the scene towards the player
        final int style;
        int age;

        Scene(Vec3 pos, float yaw, int style) {
            this.pos = pos;
            this.yaw = yaw;
            this.style = style;
        }
    }

    private record Hit(LivingEntity target, long until) {
    }

    private static final Map<Integer, Hit> HITS = new HashMap<>();
    private static final List<Scene> SCENES = new ArrayList<>();

    static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(KillEffects::render);
    }

    static void hit(LivingEntity target) {
        HITS.put(target.getId(), new Hit(target, System.currentTimeMillis() + 3000));
    }

    static void clear() {
        HITS.clear();
        SCENES.clear();
    }

    static void tick(Minecraft mc) {
        HITS.values().removeIf(h -> {
            if (h.target.isDeadOrDying()) {
                if (Config.kill > 0) play(h.target.position(), Config.kill);
                return true;
            }
            return h.target.isRemoved() || System.currentTimeMillis() > h.until;
        });
        SCENES.removeIf(s -> {
            s.age++;
            effects(mc, s);
            return s.age >= LENGTH;
        });
    }

    /** style is an index into Config.KILLS; 0 is off and the last one is random. */
    public static void play(Vec3 pos, int style) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || style <= 0) return;
        if (style == Config.KILLS.length - 1) style = 1 + mc.level.random.nextInt(Config.KILLS.length - 2);
        Vec3 to = mc.player.position().subtract(pos);
        float yaw = (float) Math.atan2(to.x, to.z);
        if (style == 1) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(mc.level, EntitySpawnReason.TRIGGERED);
            if (bolt == null) return;
            bolt.setPos(pos);
            bolt.setVisualOnly(true);
            mc.level.addEntity(bolt);
        }
        SCENES.add(new Scene(pos, yaw, style));
    }

    private static void sound(Minecraft mc, Vec3 p, SoundEvent sound, float volume, float pitch) {
        mc.level.playLocalSound(p.x, p.y, p.z, sound, SoundSource.PLAYERS, volume, pitch, false);
    }

    private static void effects(Minecraft mc, Scene s) {
        Vec3 p = s.pos;
        var random = mc.level.random;
        switch (s.style) {
            case 2 -> {
                if (s.age < 20 && s.age % 4 == 0) sound(mc, p, SoundEvents.BEE_LOOP_AGGRESSIVE, 1f, 0.6f);
                if (s.age == 20) {
                    mc.level.addParticle(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y + 1, p.z, 0, 0, 0);
                    sound(mc, p, SoundEvents.GENERIC_EXPLODE.value(), 1f, 1f);
                }
            }
            case 3 -> {
                if (s.age % 10 == 2) {
                    mc.level.addParticle(ParticleTypes.HEART, p.x, p.y + 2.3, p.z, 0, 0, 0);
                    sound(mc, p, SoundEvents.CAT_PURREOW, 0.8f, 1.1f);
                }
            }
            case 4 -> {
                if (s.age == 14) sound(mc, p, SoundEvents.PLAYER_ATTACK_CRIT, 1f, 0.9f);
                if (s.age >= 14 && s.age < 22) {
                    for (int i = 0; i < 4; i++) {
                        mc.level.addParticle(ParticleTypes.CRIT, p.x, p.y + 1.1, p.z,
                                random.nextDouble() - 0.5, random.nextDouble() * 0.5, random.nextDouble() - 0.5);
                    }
                }
            }
            case 5 -> {
                if (s.age % 2 == 0) {
                    mc.level.addParticle(ParticleTypes.CLOUD, p.x + random.nextDouble() - 0.5, p.y + 0.1,
                            p.z + random.nextDouble() - 0.5, 0, 0.04, 0);
                }
                if (s.age % 10 == 5) sound(mc, p, SoundEvents.GRASS_HIT, 1.5f, 0.8f);
            }
            default -> {
            }
        }
    }

    private static void render(WorldRenderContext context) {
        if (SCENES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = mc.gameRenderer.getMainCamera().position();
        PoseStack m = context.matrices();
        VertexConsumer v = context.consumers().getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.debugQuads());
        for (Scene s : SCENES) {
            if (s.style == 1) continue;
            float t = s.age + delta;
            m.pushPose();
            m.translate(s.pos.x - camera.x, s.pos.y - camera.y, s.pos.z - camera.z);
            m.mulPose(Axis.YP.rotation(s.yaw)); // +z now points at the player
            if (s.style != 2 || t < 20) dummy(m, v, t, s.style);
            switch (s.style) {
                case 2 -> drone(m, v, t);
                case 3 -> pet(m, v, t);
                case 4 -> sword(m, v, t);
                case 5 -> broom(m, v, t);
                default -> {
                }
            }
            m.popPose();
        }
    }

    /** A blocky stand-in for the victim, so there is something to act on. */
    private static void dummy(PoseStack m, VertexConsumer v, float t, int style) {
        float shake = style == 5 && (t % 10) > 5 && (t % 10) < 8 ? 0.08f : 0f;
        m.pushPose();
        m.translate(shake, 0, 0);
        int body = 0xC0B8B8D8;
        box(m, v, -0.24f, 0f, -0.12f, -0.02f, 0.72f, 0.12f, body);
        box(m, v, 0.02f, 0f, -0.12f, 0.24f, 0.72f, 0.12f, body);
        box(m, v, -0.25f, 0.72f, -0.13f, 0.25f, 1.44f, 0.13f, 0xD0C8C8E8);
        box(m, v, -0.25f, 1.44f, -0.25f, 0.25f, 1.94f, 0.25f, 0xE0E8D8D0);
        box(m, v, -0.14f, 1.70f, 0.25f, -0.06f, 1.74f, 0.27f, 0xFF202028);
        box(m, v, 0.06f, 1.70f, 0.25f, 0.14f, 1.74f, 0.27f, 0xFF202028);
        m.popPose();
    }

    private static void drone(PoseStack m, VertexConsumer v, float t) {
        if (t >= 20) return;
        float k = t / 20f;
        m.pushPose();
        m.translate((1 - k) * 6f, 1.2f + (1 - k * k) * 2.5f, 0);
        m.mulPose(Axis.YP.rotationDegrees(90f)); // flies in from the side
        m.mulPose(Axis.XP.rotationDegrees(15f + 40f * k)); // dives nose first
        int gray = 0xFF8A8F86, dark = 0xFF4A4E48;
        box(m, v, -0.12f, -0.1f, -0.9f, 0.12f, 0.1f, 0.7f, gray);
        for (int i = 0; i < 6; i++) { // stepped delta wing
            float w = 0.95f - i * 0.15f, z = 0.6f - i * 0.18f;
            box(m, v, -w, -0.02f, z - 0.18f, w, 0.02f, z, gray);
        }
        box(m, v, -0.97f, -0.1f, 0.42f, -0.92f, 0.22f, 0.66f, dark);
        box(m, v, 0.92f, -0.1f, 0.42f, 0.97f, 0.22f, 0.66f, dark);
        float spin = t * 140f;
        m.translate(0, 0, 0.74f);
        m.mulPose(Axis.ZP.rotationDegrees(spin));
        box(m, v, -0.32f, -0.03f, 0f, 0.32f, 0.03f, 0.03f, dark);
        m.popPose();
    }

    private static void pet(PoseStack m, VertexConsumer v, float t) {
        float stroke = (float) Math.sin(t * 0.45f);
        m.pushPose();
        m.mulPose(Axis.YP.rotationDegrees(70f));
        m.translate(stroke * 0.2f, 1.96f + Math.abs(stroke) * 0.05f, 0.05f);
        int skin = 0xFFD9A47E;
        box(m, v, -0.17f, 0f, -0.14f, 0.17f, 0.09f, 0.18f, skin);
        for (int i = 0; i < 4; i++) {
            float x = -0.17f + i * 0.09f;
            box(m, v, x, -0.02f, -0.30f, x + 0.07f, 0.07f, -0.14f, skin);
        }
        box(m, v, -0.10f, 0.01f, 0.18f, 0.10f, 0.13f, 0.75f, skin);
        box(m, v, -0.12f, -0.01f, 0.75f, 0.12f, 0.15f, 1.15f, 0xFF3A6EA5);
        m.popPose();
    }

    private static void sword(PoseStack m, VertexConsumer v, float t) {
        float k = Math.min(1f, t / 14f);
        m.pushPose();
        m.mulPose(Axis.YP.rotationDegrees(65f)); // seen from the side
        m.translate(0, 1.12f, 0.13f + (1 - k * k) * 2.5f);
        box(m, v, -0.07f, -0.025f, -0.2f, 0.07f, 0.025f, 0.65f, 0xFF6FF0E8);
        box(m, v, -0.02f, -0.03f, -0.2f, 0.02f, 0.03f, 0.65f, 0xFFFFFFFF);
        box(m, v, -0.26f, -0.05f, 0.65f, 0.26f, 0.05f, 0.74f, 0xFF14808A);
        box(m, v, -0.05f, -0.04f, 0.74f, 0.05f, 0.04f, 1.05f, 0xFF74451D);
        box(m, v, -0.08f, -0.06f, 1.05f, 0.08f, 0.06f, 1.15f, 0xFF14808A);
        m.popPose();
    }

    /** A bath broom swatting from the side and a slipper kicking from the front. */
    private static void broom(PoseStack m, VertexConsumer v, float t) {
        float swing = (float) Math.sin(t * Math.PI / 5f);
        m.pushPose();
        m.translate(1.25f, 1.2f, 0.3f);
        m.mulPose(Axis.ZP.rotationDegrees(-25f + swing * 45f));
        box(m, v, -0.15f, -0.05f, -0.05f, 0.55f, 0.05f, 0.05f, 0xFF74451D);
        for (int i = 0; i < 14; i++) {
            float x = -0.75f + (i % 5) * 0.12f, y = -0.28f + (i % 4) * 0.15f, z = -0.15f + (i % 3) * 0.12f;
            box(m, v, x, y, z, x + 0.22f, y + 0.16f, z + 0.08f, i % 2 == 0 ? 0xFF3F8F2E : 0xFF62B83C);
        }
        m.popPose();
        float kick = Math.max(0f, (float) Math.sin(t * Math.PI / 5f + Math.PI));
        m.pushPose();
        m.translate(0, 0.55f, 1.1f - kick * 0.75f);
        box(m, v, -0.11f, -0.11f, 0.2f, 0.11f, 0.11f, 0.9f, 0xFFD9A47E);
        box(m, v, -0.13f, -0.14f, -0.12f, 0.13f, 0.06f, 0.22f, 0xFF2D4A7A);
        m.popPose();
    }

    private static void box(PoseStack m, VertexConsumer v, float x1, float y1, float z1,
                            float x2, float y2, float z2, int color) {
        PoseStack.Pose p = m.last();
        float[][] c = {{x1, y1, z1}, {x2, y1, z1}, {x2, y2, z1}, {x1, y2, z1},
                {x1, y1, z2}, {x2, y1, z2}, {x2, y2, z2}, {x1, y2, z2}};
        int[][] faces = {{0, 3, 2, 1}, {4, 5, 6, 7}, {0, 1, 5, 4}, {3, 7, 6, 2}, {0, 4, 7, 3}, {1, 2, 6, 5}};
        float[] shade = {0.8f, 0.9f, 0.55f, 1f, 0.7f, 0.7f};
        for (int f = 0; f < 6; f++) {
            int r = (int) ((color >> 16 & 0xFF) * shade[f]);
            int g = (int) ((color >> 8 & 0xFF) * shade[f]);
            int b = (int) ((color & 0xFF) * shade[f]);
            int argb = color & 0xFF000000 | r << 16 | g << 8 | b;
            for (int i : faces[f]) v.addVertex(p, c[i][0], c[i][1], c[i][2]).setColor(argb);
        }
    }
}
