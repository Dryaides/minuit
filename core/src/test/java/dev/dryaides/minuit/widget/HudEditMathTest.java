package dev.dryaides.minuit.widget;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudEditMathTest {

    @Test
    void aDropCentredAtSeventyPercentAcrossAndTwentyDownAnchorsTopRight() {
        assertEquals(HudAnchor.TOP_RIGHT, HudEditMath.anchorAt(448, 72, 640, 360));
    }

    /** The 26.1.2 hotbar at 640x360 spans x 229..411, y 338..360; a 20x10 part beside its right end. */
    @Test
    void anEdgeThreePixelsFromAVanillaBoxSnapsGapClearAndFivePixelsDoesNot() {
        int[] hotbar = {229, 338, 411, 360};
        int[] out = new int[4];
        HudEditMath.snap(411 + 3, 344, 20, 10, 640, 360, hotbar, 1, out);
        assertEquals(411 + HudLayer.GAP, out[0]);
        assertEquals(411, out[2]);
        HudEditMath.snap(411 + 5, 344, 20, 10, 640, 360, hotbar, 1, out);
        assertEquals(411 + 5, out[0]);
        assertEquals(HudEditMath.NONE, out[2]);
    }

    /** 640x360 layer: the 9 tall name stays on screen and clear of its box whenever the screen has room for both. */
    @Test
    void theNameOfABoxStaysOnScreenAndOffTheBox() {
        int[][] boxes = {{338, 22}, {300, 20}, {0, 360}};
        for (int[] b : boxes) {
            int ty = HudEditMath.labelY(b[0], b[1], 360);
            assertTrue(ty >= 0 && ty + 9 <= 360, "label of box at " + b[0]);
            if (b[1] + 11 <= 360) {
                assertTrue(ty + 9 <= b[0] || ty >= b[0] + b[1], "label overlaps box at " + b[0]);
            }
        }
    }
}
