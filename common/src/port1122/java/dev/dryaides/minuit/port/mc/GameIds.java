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
     * Flattened vanilla ids to their 1.12.2 {@code name@meta}: logs, planks, saplings, leaves, stone
     * variants, wool, grass block and lapis. Other renamed ids (dyes, terracotta, concrete, glass colours,
     * slabs, flowers) are not here and stay unknown.
     */
    private static final Map<String, String> FLATTENED = new HashMap<>();

    static {
        String[] woods = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};
        for (int i = 0; i < woods.length; i++) {
            String log = i < 4 ? "minecraft:log@" + i : "minecraft:log2@" + (i - 4);
            String leaves = i < 4 ? "minecraft:leaves@" + i : "minecraft:leaves2@" + (i - 4);
            FLATTENED.put("minecraft:" + woods[i] + "_log", log);
            FLATTENED.put("minecraft:" + woods[i] + "_leaves", leaves);
            FLATTENED.put("minecraft:" + woods[i] + "_planks", "minecraft:planks@" + i);
            FLATTENED.put("minecraft:" + woods[i] + "_sapling", "minecraft:sapling@" + i);
        }
        String[] stones = {"granite", "polished_granite", "diorite", "polished_diorite", "andesite",
                "polished_andesite"};
        for (int i = 0; i < stones.length; i++) {
            FLATTENED.put("minecraft:" + stones[i], "minecraft:stone@" + (i + 1));
        }
        String[] colours = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
        for (int i = 0; i < colours.length; i++) {
            FLATTENED.put("minecraft:" + colours[i] + "_wool", "minecraft:wool@" + i);
        }
        FLATTENED.put("minecraft:grass_block", "minecraft:grass");
        FLATTENED.put("minecraft:lapis_lazuli", "minecraft:dye@4");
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
