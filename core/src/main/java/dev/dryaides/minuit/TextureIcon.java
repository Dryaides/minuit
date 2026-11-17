package dev.dryaides.minuit;

/**
 * A whole square PNG drawn as an icon, untinted. {@code pixels} is the PNG's side, {@code size} the side in GUI pixels:
 * a 32 px PNG at size 16 has two source pixels per GUI pixel, and slots place it so each lands on whole screen pixels.
 *
 * @param base a PNG {@code size} pixels square drawn instead where the screen has fewer pixels per GUI pixel than the
 *             source has texels (GUI scale 1 for a 32 px PNG at size 16); null draws the source there too
 */
@Incubating
public record TextureIcon(String texture, int pixels, int size, String base) implements IconArt {

    public TextureIcon(String texture, int pixels, int size) {
        this(texture, pixels, size, null);
    }

    /** The same PNG shown {@code gui} GUI pixels wide; {@code pixels} should be a whole multiple of it. */
    public TextureIcon size(int gui) {
        return new TextureIcon(this.texture, this.pixels, Math.max(1, gui), this.base);
    }

    /**
     * The author's own {@code size} by {@code size} PNG for GUI scale 1, where the finer source cannot land on whole
     * screen pixels: {@code IconArt.texture("mymod:textures/gui/face.png", 32).size(16).base("mymod:textures/gui/face_16.png")}.
     */
    public TextureIcon base(String png) {
        return new TextureIcon(this.texture, this.pixels, this.size, png);
    }

    /** True when {@code d} draws {@link #base} rather than the source. */
    boolean usesBase(Draw d) {
        return this.base != null && texels() > 1 && Math.max(1, d.pixelScale()) < texels();
    }

    @Override
    public int width() {
        return this.size;
    }

    @Override
    public int height() {
        return this.size;
    }

    @Override
    public int texels() {
        return Math.max(1, this.pixels / Math.max(1, this.size));
    }

    @Override
    public void draw(Draw d, int x, int y, int color, float alpha) {
        if (usesBase(d)) {
            d.image(this.base, x, y, this.size, this.size, this.size, this.size, alpha);
            return;
        }
        d.image(this.texture, x, y, this.size, this.size, this.pixels, this.pixels, alpha);
    }
}
