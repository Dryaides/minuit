package dev.dryaides.minuit.internal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class MasksTest {

    /** A mask is the texture in white with its opacity: opaque red, half green, clear blue, faint black. */
    @Test
    void maskIsWhiteWithTheTexelsAlpha() {
        ImageSource.Pixels img = new ImageSource.Pixels(2, 2,
                new int[] {0xFFFF0000, 0x8000FF00, 0x000000FF, 0x10000000});
        assertArrayEquals(new int[] {0xFFFFFFFF, 0x80FFFFFF, 0x00FFFFFF, 0x10FFFFFF}, Masks.whiten(img).argb());
    }
}
