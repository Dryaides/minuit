package dev.dryaides.minuit;

/**
 * The key caps and mouse glyphs of {@link Span#keys}: carried in a span's icon slot, laid out by {@link TipLayout} at
 * full size on a raised row, never scaled like an inline icon.
 */
final class InlineKeys implements IconArt {
    final InputLine line;

    InlineKeys(InputLine line) {
        this.line = line;
    }

    @Override
    public int width() {
        return this.line.width();
    }

    @Override
    public int height() {
        return this.line.height();
    }

    @Override
    public void draw(Draw d, int x, int y, int color, float alpha) {
        this.line.draw(d, Themes.VANILLA, x, y, color);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof InlineKeys k && k.line.equals(this.line);
    }

    @Override
    public int hashCode() {
        return this.line.hashCode();
    }
}
