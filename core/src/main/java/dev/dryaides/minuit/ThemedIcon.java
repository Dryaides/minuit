package dev.dryaides.minuit;

/**
 * A Tip line icon chosen by the theme the tip is laid out in: {@link Span#mark} and {@link Span#amount}. The theme's
 * own art for {@code icon} when it has one, else the 16x16 glyph, placed at {@link TipLayout#INLINE_ICON}; a
 * currency with its own icon keeps it.
 */
record ThemedIcon(Icon icon, Currency currency) implements IconArt {

    IconArt in(Theme theme) {
        IconArt art;
        if (this.currency != null && this.currency.icon() != null) {
            art = this.currency.icon();
        } else if (theme != null && theme.icons().containsKey(this.icon)) {
            art = theme.icon(this.icon);
        } else {
            art = this.icon.glyph16();
        }
        return new PlacedIcon(art, TipLayout.INLINE_ICON);
    }

    @Override
    public int width() {
        return TipLayout.INLINE_ICON;
    }

    @Override
    public int height() {
        return TipLayout.INLINE_ICON;
    }

    @Override
    public void draw(Draw d, int x, int y, int color, float alpha) {
        in(null).draw(d, x, y, color, alpha);
    }
}
