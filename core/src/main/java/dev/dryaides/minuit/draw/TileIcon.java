package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.Incubating;

/**
 * A glyph in white on a rounded tile of a fixed colour, as in the slot reference: flat fill, a 1 px lighter
 * top-left bevel, a 2 px darker bottom band, a 1 px dark border with cut corners. Built by {@link IconArt#tile}.
 */
@Incubating
public record TileIcon(int rgb, IconArt glyph) implements IconArt {

    private static final int MARGIN = 3;

    @Override
    public int width() {
        return this.glyph.width() + 2 * MARGIN;
    }

    @Override
    public int height() {
        return this.glyph.height() + 2 * MARGIN;
    }

    @Override
    public void draw(Draw d, int x, int y, int color, float alpha) {
        int a = Math.round(255 * Math.max(0F, Math.min(1F, alpha))) << 24;
        int w = width();
        int h = height();
        int x1 = x + w;
        int y1 = y + h;
        int border = a | Glyph.shade(this.rgb, 3);
        d.fill(x + 1, y, x1 - 1, y + 1, border);
        d.fill(x + 1, y1 - 1, x1 - 1, y1, border);
        d.fill(x, y + 1, x + 1, y1 - 1, border);
        d.fill(x1 - 1, y + 1, x1, y1 - 1, border);
        d.fill(x + 1, y + 1, x1 - 1, y1 - 1, a | (this.rgb & 0xFFFFFF));
        int light = a | lighter(this.rgb);
        d.fill(x + 1, y + 1, x1 - 1, y + 2, light);
        d.fill(x + 1, y + 2, x + 2, y1 - 1, light);
        d.fill(x + 1, y1 - 3, x1 - 1, y1 - 1, a | Glyph.shade(this.rgb, 1));
        this.glyph.draw(d, x + MARGIN, y + MARGIN - 1, 0xFFFFFFFF, alpha);
    }

    private static int lighter(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return ((r + (255 - r) / 3) << 16) | ((g + (255 - g) / 3) << 8) | (b + (255 - b) / 3);
    }
}
