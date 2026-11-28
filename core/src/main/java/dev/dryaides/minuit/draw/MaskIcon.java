package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.Incubating;

/**
 * A greyscale square PNG drawn in the ink it is given, as levels: each texel's grey multiplies the ink, so white
 * is the ink and grey a darker step of it. {@code pixels} is the PNG's side, {@code size} the side in GUI pixels; a
 * 32 px PNG at size 16 is placed so each texel lands on whole screen pixels. Built by {@link IconArt#mask}.
 */
@Incubating
public record MaskIcon(String texture, int pixels, int size) implements IconArt {

    /** The same PNG shown {@code gui} GUI pixels wide; {@code pixels} should be a whole multiple of it. */
    public MaskIcon size(int gui) {
        return new MaskIcon(this.texture, this.pixels, Math.max(1, gui));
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
        int ca = color >>> 24;
        int a = Math.round(Math.max(0F, Math.min(1F, alpha)) * (ca == 0 ? 0xFF : ca));
        d.imageTinted(this.texture, x, y, this.size, this.size, this.pixels, this.pixels, a << 24 | (color & 0xFFFFFF));
    }
}
