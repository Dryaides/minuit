package dev.dryaides.minuit.port.mc;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Ids from text on 1.12.2, where an item is a registry name plus a metadata value: core's item ids are
 * {@code namespace:path} for meta 0 and {@code namespace:path@meta} otherwise ({@code @} is illegal in
 * 1.13+ ids, so the two never collide). A flattened id that 1.13 gave a block or item variant
 * ({@code minecraft:oak_log}) reads as its 1.12.2 name and metadata ({@code minecraft:log@0}) when the
 * table below lists it. Not API.
 */
public final class GameIds {

    /**
     * Flattened vanilla ids to their 1.12.2 {@code name@meta}, checked against the 1.12.2 game sources
     * (EnumDyeColor, BlockPlanks, BlockStone and the other variant enums). Ids that are also a different
     * 1.12.2 id ({@code grass}, {@code snow}, {@code melon}, {@code nether_brick}) are left out on purpose:
     * mapping them would break the 1.12.2 meaning.
     */
    private static final Map<String, String> FLATTENED = new HashMap<>();

    static {
        String[] woods = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};
        for (int i = 0; i < woods.length; i++) {
            String log = i < 4 ? "log@" + i : "log2@" + (i - 4);
            String leaves = i < 4 ? "leaves@" + i : "leaves2@" + (i - 4);
            String wood = woods[i];
            put(wood + "_log", log);
            put(wood + "_leaves", leaves);
            put(wood + "_planks", "planks@" + i);
            put(wood + "_sapling", "sapling@" + i);
            put(wood + "_slab", "wooden_slab@" + i);
        }
        put("oak_fence", "fence");
        put("oak_fence_gate", "fence_gate");
        put("oak_door", "wooden_door");
        put("oak_trapdoor", "trapdoor");
        put("oak_button", "wooden_button");
        put("oak_pressure_plate", "wooden_pressure_plate");
        put("oak_boat", "boat");
        put("oak_sign", "sign");

        String[] stones = {"granite", "polished_granite", "diorite", "polished_diorite", "andesite",
                "polished_andesite"};
        for (int i = 0; i < stones.length; i++) {
            put(stones[i], "stone@" + (i + 1));
        }
        String[] slabs = {"smooth_stone_slab", "sandstone_slab", "petrified_oak_slab", "cobblestone_slab",
                "brick_slab", "stone_brick_slab", "nether_brick_slab", "quartz_slab"};
        for (int i = 0; i < slabs.length; i++) {
            put(slabs[i], "stone_slab@" + i);
        }
        put("red_sandstone_slab", "stone_slab2");
        String[] bricks = {"stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "chiseled_stone_bricks"};
        for (int i = 0; i < bricks.length; i++) {
            put(bricks[i], "stonebrick@" + i);
        }
        String[] infested = {"stone", "cobblestone", "stone_bricks", "mossy_stone_bricks",
                "cracked_stone_bricks", "chiseled_stone_bricks"};
        for (int i = 0; i < infested.length; i++) {
            put("infested_" + infested[i], "monster_egg@" + i);
        }
        put("mossy_cobblestone_wall", "cobblestone_wall@1");
        put("chiseled_sandstone", "sandstone@1");
        put("cut_sandstone", "sandstone@2");
        put("chiseled_red_sandstone", "red_sandstone@1");
        put("cut_red_sandstone", "red_sandstone@2");
        put("coarse_dirt", "dirt@1");
        put("podzol", "dirt@2");
        put("red_sand", "sand@1");
        put("wet_sponge", "sponge@1");
        put("prismarine_bricks", "prismarine@1");
        put("dark_prismarine", "prismarine@2");
        put("chiseled_quartz_block", "quartz_block@1");
        put("quartz_pillar", "quartz_block@2");

        String[] colours = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
        for (int i = 0; i < colours.length; i++) {
            String c = colours[i];
            put(c + "_wool", "wool@" + i);
            put(c + "_carpet", "carpet@" + i);
            put(c + "_stained_glass", "stained_glass@" + i);
            put(c + "_stained_glass_pane", "stained_glass_pane@" + i);
            put(c + "_terracotta", "stained_hardened_clay@" + i);
            put(c + "_concrete", "concrete@" + i);
            put(c + "_concrete_powder", "concrete_powder@" + i);
            put(c + "_bed", "bed@" + i);
            // Banners and dyes count colours backwards: their metadata is EnumDyeColor's dye damage.
            put(c + "_banner", "banner@" + (15 - i));
            put(c + "_dye", "dye@" + (15 - i));
        }
        put("light_gray_shulker_box", "silver_shulker_box");
        put("light_gray_glazed_terracotta", "silver_glazed_terracotta");
        put("terracotta", "hardened_clay");
        put("ink_sac", "dye");
        put("rose_red", "dye@1");
        put("cactus_green", "dye@2");
        put("cocoa_beans", "dye@3");
        put("lapis_lazuli", "dye@4");
        put("dandelion_yellow", "dye@11");
        put("bone_meal", "dye@15");

        put("dandelion", "yellow_flower");
        String[] flowers = {"poppy", "blue_orchid", "allium", "azure_bluet", "red_tulip", "orange_tulip",
                "white_tulip", "pink_tulip", "oxeye_daisy"};
        for (int i = 0; i < flowers.length; i++) {
            put(flowers[i], "red_flower@" + i);
        }
        String[] tall = {"sunflower", "lilac", "tall_grass", "large_fern", "rose_bush", "peony"};
        for (int i = 0; i < tall.length; i++) {
            put(tall[i], "double_plant@" + i);
        }
        put("dead_bush", "deadbush");
        put("short_grass", "tallgrass@1");
        put("fern", "tallgrass@2");

        String[] fish = {"cod", "salmon", "tropical_fish", "pufferfish"};
        for (int i = 0; i < fish.length; i++) {
            put(fish[i], "fish@" + i);
        }
        put("cooked_cod", "cooked_fish");
        put("cooked_salmon", "cooked_fish@1");
        put("charcoal", "coal@1");
        put("enchanted_golden_apple", "golden_apple@1");
        String[] heads = {"skeleton_skull", "wither_skeleton_skull", "zombie_head", "player_head",
                "creeper_head", "dragon_head"};
        for (int i = 0; i < heads.length; i++) {
            put(heads[i], "skull@" + i);
        }

        put("grass_block", "grass");
        put("snow_block", "snow");
        put("cobweb", "web");
        put("note_block", "noteblock");
        put("spawner", "mob_spawner");
        put("bricks", "brick_block");
        put("nether_bricks", "nether_brick");
        put("red_nether_bricks", "red_nether_brick");
        put("end_stone_bricks", "end_bricks");
        put("nether_quartz_ore", "quartz_ore");
        put("melon_slice", "melon");
        put("glistering_melon_slice", "speckled_melon");
        put("sugar_cane", "reeds");
        put("lily_pad", "waterlily");
        put("carved_pumpkin", "pumpkin");
        put("jack_o_lantern", "lit_pumpkin");
        put("magma_block", "magma");
        put("slime_block", "slime");
        put("powered_rail", "golden_rail");
        put("dirt_path", "grass_path");
        put("popped_chorus_fruit", "chorus_fruit_popped");
        put("firework_rocket", "fireworks");
        put("firework_star", "firework_charge");
        String[] discs = {"13", "cat", "blocks", "chirp", "far", "mall", "mellohi", "stal", "strad", "ward",
                "11", "wait"};
        for (String disc : discs) {
            put("music_disc_" + disc, "record_" + disc);
        }
    }

    private static void put(String flattened, String legacy) {
        FLATTENED.put("minecraft:" + flattened, "minecraft:" + legacy);
    }

    private GameIds() {
    }

    /** Null when the text is no valid id. */
    public static ResourceLocation id(String text) {
        if (text == null || text.isEmpty() || text.indexOf('@') >= 0) {
            return null;
        }
        try {
            return new ResourceLocation(oldSkin(text));
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static ResourceLocation of(String namespace, String path) {
        return id(namespace + ":" + path);
    }

    /** Null when the id is malformed or names no registered item; the {@code @meta} suffix is ignored. */
    public static Item item(String id) {
        ResourceLocation parsed = id(name(legacy(id)));
        return parsed == null ? null : Item.REGISTRY.getObject(parsed);
    }

    /** A one-item stack of {@code id}, with its {@code @meta}; empty for an unknown or malformed id. */
    public static ItemStack stack(String id) {
        Item item = item(id);
        if (item == null) {
            return ItemStack.EMPTY;
        }
        id = legacy(id);
        int at = id.indexOf('@');
        int meta = 0;
        if (at >= 0) {
            try {
                meta = Integer.parseInt(id.substring(at + 1));
            } catch (NumberFormatException e) {
                return ItemStack.EMPTY;
            }
        }
        return new ItemStack(item, 1, meta);
    }

    /** The id core uses for {@code stack}'s item and metadata. */
    public static String itemId(ItemStack stack) {
        ResourceLocation name = stack.getItem().getRegistryName();
        String base = name == null ? "minecraft:air" : name.toString();
        int meta = stack.getHasSubtypes() ? stack.getMetadata() : 0;
        return meta == 0 ? base : base + "@" + meta;
    }

    /**
     * Null when the id is malformed or names no registered sound. Core names the note block sounds as
     * 1.13 renamed them ({@code block.note_block.*}); 1.12.2 calls them {@code block.note.*}.
     */
    public static SoundEvent sound(String id) {
        ResourceLocation parsed = id(id == null ? null : id.replace("block.note_block.", "block.note."));
        return parsed == null ? null : SoundEvent.REGISTRY.getObject(parsed);
    }

    /** The 1.12.2 {@code name@meta} of a flattened id, else the id itself. */
    private static String legacy(String id) {
        String old = id == null ? null : FLATTENED.get(id);
        return old == null ? id : old;
    }

    private static String name(String id) {
        int at = id == null ? -1 : id.indexOf('@');
        return at < 0 ? id : id.substring(0, at);
    }

    /**
     * The 1.19.3+ default skin path ({@code textures/entity/player/wide|slim/<name>.png}) as this game has
     * it: only steve (wide) and alex (slim) exist, at {@code textures/entity/}, so a wide skin draws as steve
     * and a slim one as alex, as the old game picks a default skin. Other texts are returned unchanged.
     */
    private static String oldSkin(String text) {
        String prefix = "minecraft:textures/entity/player/";
        if (text == null || !text.startsWith(prefix)) {
            return text;
        }
        String rest = text.substring(prefix.length());
        boolean slim = rest.startsWith("slim/") || rest.equals("wide/alex.png");
        return "minecraft:textures/entity/" + (slim ? "alex" : "steve") + ".png";
    }
}
