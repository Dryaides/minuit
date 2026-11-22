package dev.dryaides.minuit;

/**
 * A sprite of one of the game's texture atlases. The game maps the sprite onto the box whatever its
 * pixel size, so a resource pack at 32 or 128 pixels still fills the same 16 GUI pixels, and an
 * animated texture animates. An unknown sprite shows the game's missing texture.
 *
 * @param atlas  {@code minecraft:items}, {@code minecraft:blocks} or {@code minecraft:gui}
 * @param sprite   {@code namespace:path} inside the atlas, such as {@code minecraft:item/diamond}
 * @param fallback drawn instead where the game has no file for the sprite, such as a GUI sprite before 1.20.2 (no
 *                 GUI atlas yet); null draws the sprite anyway
 */
public record SpriteIcon(String atlas, String sprite, int width, int height, IconArt fallback) implements IconArt {

    public static final String ITEMS = "minecraft:items";
    public static final String BLOCKS = "minecraft:blocks";
    public static final String GUI = "minecraft:gui";

    public SpriteIcon(String atlas, String sprite, int width, int height) {
        this(atlas, sprite, width, height, null);
    }

    public static SpriteIcon item(String sprite) {
        return new SpriteIcon(ITEMS, sprite, 16, 16);
    }

    public static SpriteIcon block(String sprite) {
        return new SpriteIcon(BLOCKS, sprite, 16, 16);
    }

    /** A GUI sprite, such as {@code minecraft:icon/checkmark}, at its own size. */
    public static SpriteIcon gui(String sprite, int width, int height) {
        return new SpriteIcon(GUI, sprite, width, height);
    }

    /**
     * The same sprite, drawing {@code older} where the game lacks its file: the game's region of an older sheet,
     * {@code SpriteIcon.gui("icon/ping_5", 10, 8).orElse(new AtlasIcon("minecraft:textures/gui/icons.png", 0, 176, 10, 8, 256, 256))}.
     */
    @Incubating
    public SpriteIcon orElse(IconArt older) {
        return new SpriteIcon(this.atlas, this.sprite, this.width, this.height, older);
    }

    /** The sprite's own file, {@code namespace:textures/gui/sprites/path.png} for a GUI sprite, else {@code namespace:textures/path.png}. */
    static String file(String atlas, String sprite) {
        int colon = sprite.indexOf(':');
        String ns = colon < 0 ? "minecraft" : sprite.substring(0, colon);
        String folder = GUI.equals(atlas) ? "textures/gui/sprites/" : "textures/";
        return ns + ":" + folder + sprite.substring(colon + 1) + ".png";
    }

    @Override
    public void draw(Draw d, int x, int y, int color, float alpha) {
        if (this.fallback != null && !d.hasTexture(file(this.atlas, this.sprite))) {
            this.fallback.draw(d, x, y, color, alpha);
            return;
        }
        d.sprite(this.atlas, this.sprite, x, y, this.width, this.height, alpha);
    }
}
