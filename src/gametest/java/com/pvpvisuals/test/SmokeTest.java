package com.pvpvisuals.test;

import com.pvpvisuals.HudEditorScreen;
import com.pvpvisuals.MenuScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Starts a world with the mod and opens its screens, to catch crashes. */
public class SmokeTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            world.getServer().runCommand("item replace entity @a armor.head with diamond_helmet");
            world.getServer().runCommand("item replace entity @a armor.chest with netherite_chestplate");
            world.getServer().runCommand("item replace entity @a weapon.mainhand with diamond_sword");
            world.getServer().runCommand("effect give @a speed 120 1");
            context.waitTicks(40);
            context.takeScreenshot("hud");
            context.setScreen(MenuScreen::new);
            context.waitTicks(5);
            context.takeScreenshot("menu");
            context.setScreen(HudEditorScreen::new);
            context.waitTicks(5);
            context.setScreen(() -> null);
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(20);
            context.takeScreenshot("third");
        }
    }
}
