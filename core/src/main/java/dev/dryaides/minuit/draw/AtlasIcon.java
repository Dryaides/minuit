package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.Incubating;

/**
 * One cell of a texture atlas, for a mod that draws its icons rather than using the kit's glyphs.
 * Not HD-safe: {@code u, v} count pixels of a fixed-size sheet, so a resource pack that doubles the
 * sheet breaks the cells. For the game's item, block and GUI textures use {@link SpriteIcon}.
 *
 * @param texture {@code namespace:textures/gui/icons.png}
 * @param mask    draw the cell as a silhouette in the colour the icon is given, see {@link #tinted()}
 */
public record AtlasIcon(String texture, int u, int v, int width, int height, int texW, int texH, boolean mask)
        implements IconArt {

    @Incubating
    public AtlasIcon {
    }

    public AtlasIcon(String texture, int u, int v, int width, int height, int texW, int texH) {
        this(texture, u, v, width, height, texW, texH, false);
    }

    /** Cell {@code index} of a 256 by 256 atlas of 16 pixel cells, filled row by row. */
    public static AtlasIcon cell16(String texture, int index) {
        return new AtlasIcon(texture, (index % 16) * 16, (index / 16) * 16, 16, 16, 256, 256);
    }

    /** A whole PNG of {@code size} by {@code size} pixels as one icon, such as {@code mymod:textures/gui/tab_home.png}. */
    public static AtlasIcon whole(String texture, int size) {
        return new AtlasIcon(texture, 0, 0, size, size, size, size);
    }

    /**
     * The same cell drawn as a flat silhouette: every texel takes the colour the icon is drawn with (the
     * text colour, the disabled colour, the ink on an accent) and keeps its own alpha. A renderer that cannot
     * tint shows the cell as it is drawn in the file. For shading inside a tinted icon, use
     * {@link Picture#texture(String, int, int)} with {@code region} and {@code tint} instead.
     */
    @Incubating
    public AtlasIcon tinted() {
        return new AtlasIcon(this.texture, this.u, this.v, this.width, this.height, this.texW, this.texH, true);
    }

    /** True when the cell draws as a silhouette in the colour it is given. */
    @Incubating
    @Override
    public boolean mask() {
        return this.mask;
    }

    @Override
    public void draw(Draw d, int x, int y, int color, float alpha) {
        if (this.mask && d.tints()) {
            String white = d.maskOf(this.texture);
            if (white != null) {
                int ca = color >>> 24;
                int a = Math.round(Math.max(0F, Math.min(1F, alpha)) * (ca == 0 ? 0xFF : ca));
                d.blitTinted(white, x, y, this.width, this.height, this.u, this.v, this.width, this.height,
                        this.texW, this.texH, a << 24 | (color & 0x00FFFFFF));
                return;
            }
        }
        d.blit(this.texture, x, y, this.u, this.v, this.width, this.height, this.texW, this.texH, alpha);
    }
}
