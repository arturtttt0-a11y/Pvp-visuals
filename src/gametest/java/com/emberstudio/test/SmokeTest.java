package com.emberstudio.test;

import com.emberstudio.Catalog;
import com.emberstudio.Config;
import com.emberstudio.Sky;
import com.emberstudio.StudioScreen;
import com.emberstudio.Style;
import com.emberstudio.Textures;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;

/** Opens every page, applies looks and a sky, and takes screenshots. */
public class SmokeTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            context.getInput().resizeWindow(1280, 720);
            world.getServer().runCommand("item replace entity @a weapon.mainhand with netherite_sword");
            world.getServer().runCommand("item replace entity @a weapon.offhand with totem_of_undying");
            world.getServer().runCommand("tp @a ~ ~ ~ 0 -12");
            context.waitTicks(40);

            for (int i = 0; i < Catalog.ALL.size(); i++) {
                int page = i;
                context.setScreen(() -> {
                    StudioScreen screen = new StudioScreen();
                    screen.open(page, false);
                    return screen;
                });
                context.waitTicks(3);
                String name = Catalog.ALL.get(i).label();
                if (name.equals("Weapons") || name.equals("Sky") || name.equals("Armor")) {
                    context.takeScreenshot("menu-" + name.toLowerCase());
                }
            }
            context.setScreen(() -> null);

            context.runOnClient(mc -> {
                var sword = Catalog.ALL.get(0).items().get(0).tiers().get(0);
                Textures.apply(sword, Style.byName("Cosmos violet"));
            });
            settle(context);
            context.takeScreenshot("sword");

            context.runOnClient(mc -> {
                BufferedImage picture = new BufferedImage(200, 200, BufferedImage.TYPE_INT_ARGB);
                var g = picture.createGraphics();
                g.setColor(java.awt.Color.WHITE);
                g.fillOval(10, 10, 180, 180);
                g.setColor(java.awt.Color.RED);
                g.fillRect(20, 20, 60, 60);
                g.dispose();
                try {
                    ImageIO.write(picture, "png", Sky.pictureFolder().resolve("test.png").toFile());
                } catch (IOException e) {
                    throw new AssertionError(e);
                }
                Config.set("sky", "Sunset");
                Config.set("picture", "test.png");
            });
            context.waitTicks(20);
            context.takeScreenshot("sky-sunset");

            context.runOnClient(mc -> Config.set("sky", "Moon night"));
            context.waitTicks(20);
            context.takeScreenshot("sky-moon");

            context.setScreen(() -> {
                StudioScreen screen = new StudioScreen();
                screen.open(7, true);
                return screen;
            });
            context.waitTicks(3);
            context.takeScreenshot("menu-picture");
            context.setScreen(() -> null);

            context.runOnClient(mc -> {
                Config.set("skyOn", "false");
                for (var category : Catalog.ALL) {
                    for (var item : category.items()) {
                        var target = item.tiers().get(0);
                        String look = switch (category.label()) {
                            case "Armor" -> "Rainbow";
                            case "Hotbar" -> "Sakura";
                            case "Hearts" -> "Aqua";
                            case "Fire" -> "Toxic";
                            case "Glint" -> "Lime";
                            default -> null;
                        };
                        if (look != null) Textures.apply(target, Style.byName(look));
                    }
                }
            });
            settle(context);
            world.getServer().runCommand("item replace entity @a armor.head with netherite_helmet");
            world.getServer().runCommand("item replace entity @a armor.chest with netherite_chestplate");
            world.getServer().runCommand("item replace entity @a armor.legs with netherite_leggings");
            world.getServer().runCommand("item replace entity @a armor.feet with netherite_boots");
            context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(30);
            context.takeScreenshot("looks");
        }
    }

    private static void settle(ClientGameTestContext context) {
        context.waitTicks(10);
        context.waitFor(mc -> mc.getOverlay() == null, 1200);
        context.waitTicks(30);
    }
}
