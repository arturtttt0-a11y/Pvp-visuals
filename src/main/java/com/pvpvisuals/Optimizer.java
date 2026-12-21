package com.pvpvisuals;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;

/** One click that lowers costly video settings. They can be changed back in the game's options. */
final class Optimizer {
    static void apply() {
        var options = Minecraft.getInstance().options;
        options.cloudStatus().set(CloudStatus.OFF);
        options.entityShadows().set(false);
        options.biomeBlendRadius().set(0);
        options.entityDistanceScaling().set(0.75);
        options.enableVsync().set(false);
        options.save();
        PvpVisuals.notify("FPS settings applied");
    }
}
