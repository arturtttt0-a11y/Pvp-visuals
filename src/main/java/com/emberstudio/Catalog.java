package com.emberstudio;

import java.util.ArrayList;
import java.util.List;

/** What can be restyled, grouped like the sidebar. */
public final class Catalog {
    /**
     * @param key    name used in the config
     * @param icon   texture shown in the menu
     * @param paths  textures under assets/minecraft/textures, without ".png"
     * @param handle keep wooden handles
     * @param light  additive texture
     */
    public record Target(String key, String label, String icon, List<String> paths, boolean handle, boolean light) {
        boolean takesDrawing() {
            return paths.stream().allMatch(p -> p.startsWith("item/") || p.startsWith("block/"));
        }
    }

    /** A tab in the icon row; several tiers when the item comes in materials. */
    public record Item(String label, List<Target> tiers) {
    }

    public enum Page { TEXTURES, SKY, SOUNDS, PARTICLES }

    public record Category(String label, String group, String icon, Page page, List<Item> items) {
    }

    public static final List<Category> ALL = new ArrayList<>();
    public static final String[] TIERS = {"Netherite", "Diamond", "Iron", "Gold", "Stone", "Wood"};
    private static final String[] TIER_IDS = {"netherite", "diamond", "iron", "golden", "stone", "wooden"};

    static {
        List<Item> weapons = new ArrayList<>();
        for (String tool : new String[]{"sword", "axe", "pickaxe", "shovel", "hoe"}) {
            List<Target> tiers = new ArrayList<>();
            for (int i = 0; i < TIERS.length; i++) {
                String id = TIER_IDS[i] + "_" + tool;
                tiers.add(new Target(id, TIERS[i] + " " + tool, "item/" + id, List.of("item/" + id), true, false));
            }
            weapons.add(new Item(capital(tool), tiers));
        }
        weapons.add(one("Mace", "item/mace", true, "item/mace"));
        weapons.add(one("Bow", "item/bow", false,
                "item/bow", "item/bow_pulling_0", "item/bow_pulling_1", "item/bow_pulling_2"));
        weapons.add(one("Crossbow", "item/crossbow_standby", false, "item/crossbow_standby",
                "item/crossbow_pulling_0", "item/crossbow_pulling_1", "item/crossbow_pulling_2",
                "item/crossbow_arrow", "item/crossbow_firework"));
        weapons.add(one("Trident", "item/trident", false, "item/trident", "entity/trident"));
        add("Weapons", "ITEMS", "item/netherite_sword", weapons);

        List<Item> armor = new ArrayList<>();
        for (String[] set : new String[][]{{"Netherite", "netherite", "netherite"}, {"Diamond", "diamond", "diamond"},
                {"Iron", "iron", "iron"}, {"Gold", "gold", "golden"}}) {
            String layer = set[1], item = set[2];
            armor.add(one(set[0], "item/" + item + "_chestplate", false,
                    "entity/equipment/humanoid/" + layer, "entity/equipment/humanoid_leggings/" + layer,
                    "item/" + item + "_helmet", "item/" + item + "_chestplate",
                    "item/" + item + "_leggings", "item/" + item + "_boots"));
        }
        armor.add(one("Elytra", "item/elytra", false, "item/elytra", "entity/equipment/wings/elytra"));
        add("Armor", "ITEMS", "item/diamond_chestplate", armor);

        add("Glint", "ITEMS", "item/enchanted_book", List.of(
                light("Item glint", "item/enchanted_book", "misc/enchanted_glint_item"),
                light("Armor glint", "item/diamond_helmet", "misc/enchanted_glint_armor")));
        add("Food", "ITEMS", "item/golden_apple", List.of(
                one("Golden apple", "item/golden_apple", false, "item/golden_apple"),
                one("Golden carrot", "item/golden_carrot", false, "item/golden_carrot"),
                one("Steak", "item/cooked_beef", false, "item/cooked_beef")));
        add("Other", "ITEMS", "item/totem_of_undying", List.of(
                one("Totem", "item/totem_of_undying", false, "item/totem_of_undying"),
                one("Ender pearl", "item/ender_pearl", false, "item/ender_pearl"),
                one("Firework", "item/firework_rocket", false, "item/firework_rocket")));

        add("Blocks", "WORLD", "block/tnt_side", List.of(
                one("TNT", "block/tnt_side", false, "block/tnt_side", "block/tnt_top", "block/tnt_bottom"),
                one("Obsidian", "block/obsidian", false, "block/obsidian"),
                one("Cobweb", "block/cobweb", false, "block/cobweb"),
                one("Glowstone", "block/glowstone", false, "block/glowstone")));
        add("Fire", "WORLD", "block/fire_0", List.of(
                one("Fire", "block/fire_0", false, "block/fire_0", "block/fire_1"),
                one("Soul fire", "block/soul_fire_0", false, "block/soul_fire_0", "block/soul_fire_1")));
        ALL.add(new Category("Sky", "WORLD", "item/clock_00", Page.SKY, List.of()));
        ALL.add(new Category("Hit sounds", "WORLD", "item/bell", Page.SOUNDS, List.of()));
        ALL.add(new Category("Particles", "WORLD", "item/nether_star", Page.PARTICLES, List.of()));

        add("Hotbar", "INTERFACE", "item/item_frame", List.of(
                one("Hotbar", "gui/sprites/hud/hotbar_selection", false,
                        "gui/sprites/hud/hotbar", "gui/sprites/hud/hotbar_selection")));
        add("Hearts", "INTERFACE", "gui/sprites/hud/heart/full", List.of(
                one("Hearts", "gui/sprites/hud/heart/full", false, "gui/sprites/hud/heart/full",
                        "gui/sprites/hud/heart/half", "gui/sprites/hud/heart/full_blinking",
                        "gui/sprites/hud/heart/half_blinking")));
    }

    private static String capital(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static Item one(String label, String icon, boolean handle, String... paths) {
        String key = label.toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
        return new Item(label, List.of(new Target(key, label, icon, List.of(paths), handle, false)));
    }

    private static Item light(String label, String icon, String path) {
        String key = label.toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
        return new Item(label, List.of(new Target(key, label, icon, List.of(path), false, true)));
    }

    private static void add(String label, String group, String icon, List<Item> items) {
        ALL.add(new Category(label, group, icon, Page.TEXTURES, items));
    }
}
