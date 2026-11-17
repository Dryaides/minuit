package dev.dryaides.minuit.port.mc;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.Tag;
import net.minecraft.world.item.Item;

/** Ids from text with the generation's id type ({@code ResourceLocation} on 1.16.5). Not API. */
public final class GameIds {

    /** The item registry, typed as the {@code Registry} every generation has, so shared code can iterate and key it. */
    public static final Registry<Item> ITEMS = Registry.ITEM;

    private GameIds() {
    }

    /** Null when the text is no valid id. */
    public static ResourceLocation id(String text) {
        return ResourceLocation.tryParse(oldSkin(text));
    }

    /** {@code namespace:path}; tryParse, as the two-string constructor throws on a bad path. */
    public static ResourceLocation of(String namespace, String path) {
        return ResourceLocation.tryParse(namespace + ":" + path);
    }

    /** Null when the id is malformed or names no registered item. */
    public static Item item(String id) {
        ResourceLocation parsed = id(id);
        return parsed == null ? null : ITEMS.getOptional(parsed).orElse(null);
    }

    /** Null when the id is malformed or names no registered sound. */
    public static SoundEvent sound(String id) {
        ResourceLocation parsed = id(id);
        return parsed == null ? null : Registry.SOUND_EVENT.getOptional(parsed).orElse(null);
    }

    /** Null when the tag id is malformed or names no loaded tag (1.16.5 has no tag keys, only the loaded tags). */
    public static Tag<Item> itemTag(String tag) {
        ResourceLocation parsed = id(tag);
        return parsed == null ? null : ItemTags.getAllTags().getTag(parsed);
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
