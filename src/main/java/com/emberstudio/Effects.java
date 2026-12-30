package com.emberstudio;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Hit sounds and hit particles, both only on your screen. */
public final class Effects {
    public static final String[] SOUNDS = {"Off", "Orb", "Bell", "Anvil", "Pling", "Pop", "Crystal", "Bone"};
    public static final String[] PARTICLES = {"Off", "Hearts", "Petals", "Sparks", "Magic", "Flames", "Notes"};

    public static SoundEvent sound(String name) {
        return switch (name) {
            case "Orb" -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            case "Bell" -> SoundEvents.BELL_BLOCK;
            case "Anvil" -> SoundEvents.ANVIL_LAND;
            case "Pling" -> SoundEvents.NOTE_BLOCK_PLING.value();
            case "Pop" -> SoundEvents.ITEM_PICKUP;
            case "Crystal" -> SoundEvents.AMETHYST_BLOCK_HIT;
            case "Bone" -> SoundEvents.SKELETON_HURT;
            default -> null;
        };
    }

    public static SimpleParticleType particle(String name) {
        return switch (name) {
            case "Hearts" -> ParticleTypes.HEART;
            case "Petals" -> ParticleTypes.CHERRY_LEAVES;
            case "Sparks" -> ParticleTypes.END_ROD;
            case "Magic" -> ParticleTypes.ENCHANTED_HIT;
            case "Flames" -> ParticleTypes.FLAME;
            case "Notes" -> ParticleTypes.NOTE;
            default -> null;
        };
    }
}
