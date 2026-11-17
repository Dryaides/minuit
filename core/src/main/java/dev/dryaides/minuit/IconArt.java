package dev.dryaides.minuit;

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
