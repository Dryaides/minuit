package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.widget.Tip;

/** Something the kit can draw as an icon: a pixel glyph, or a cell of a texture atlas. */
public interface IconArt {

    int width();

    int height();

    /**
     * @param color tint for a glyph, ignored by a texture
     * @param alpha 0 to 1
     */
    void draw(Draw d, int x, int y, int color, float alpha);

    /**
     * Source pixels per GUI pixel: 1 for glyphs, items and sprites; 2 for a 32x32 texture shown as a 16 px icon.
     * Slots place finer art so each source pixel lands on whole screen pixels.
     */
    @Incubating
    default int texels() {
        return 1;
    }

    /**
     * A whole square PNG of {@code pixels} by {@code pixels} as an untinted icon, {@code pixels} GUI px wide until
     * {@link TextureIcon#size(int)} says otherwise: {@code IconArt.texture("mymod:textures/gui/face.png", 32).size(16)}.
     */
    @Incubating
    static TextureIcon texture(String texture, int pixels) {
        return new TextureIcon(texture, pixels, pixels);
    }

    /**
     * A greyscale square PNG of {@code pixels} by {@code pixels} read as levels of the ink: white texels take the
     * colour the slot gives (hover, disabled, accent), grey ones a darker step of it, alpha kept. {@code pixels} GUI px
     * wide until {@link MaskIcon#size(int)} says otherwise. Where the renderer cannot tint, the PNG draws as it is.
     */
    @Incubating
    static MaskIcon mask(String texture, int pixels) {
        return new MaskIcon(texture, pixels, pixels);
    }

    /**
     * {@code glyph} in white on a rounded tile of colour {@code rgb}: flat fill, a lighter top-left bevel, a darker
     * bottom band and a dark border. The tile is the glyph's size plus 3 px on each side.
     */
    @Incubating
    static IconArt tile(int rgb, IconArt glyph) {
        return new TileIcon(rgb, glyph);
    }

    /**
     * An item as a 16 px icon, by id ({@code "minecraft:diamond"}): for a {@link Tip} header, a toast, a button.
     * A port's {@code ItemView} of a live stack works the same way.
     */
    @Incubating
    static IconArt item(String id) {
        return ItemView.of(id);
    }

    /** {@code view} as an icon; an {@link ItemView} already is one, this names the entry point. */
    @Incubating
    static IconArt item(ItemView view) {
        return view;
    }
}
