package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.internal.ItemTipLook;
import dev.dryaides.minuit.widget.SeriesColors;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * A server's chat colour on a dark card is lifted less and stays itself, red reads as red and blue
 * as blue. Checked on the sixteen colours of the game's chat (the section-sign codes 0 to f).
 */
class ChatInkLiftTest {
    private static final int[] CHAT = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

    @Test
    void chatColoursKeepTheirHueReadTheFloorAndBlackStaysBlack() {
        ItemTipLook look = new ItemTipLook(new Theme("light", dev.dryaides.minuit.internal.ThemeFiles.builtIn("cream", ThemeChoice.Variant.LIGHT), FrameStyles.BUBBLY));
        int face = look.face();
        for (int rgb : CHAT) {
            int ink = look.inkOf(rgb);
            if (rgb == 0) {
                assertEquals(0xFF000000, ink, "pure black is drawn as it is");
                continue;
            }
            // 3:1; 2:1 for dark red and dark blue, and down to 2:1 for the dark half of a pair held under its light half
            assertTrue(Shapes.contrast(ink, face) >= 2D - 0.02D, String.format("%06X reads 2:1", rgb));
            double[] before = SeriesColors.oklab(0xFF000000 | rgb);
            if (Math.hypot(before[1], before[2]) < 0.02D) {
                continue;
            }
            double[] after = SeriesColors.oklab(ink);
            double turn = Math.toDegrees(Math.atan2(after[2], after[1]) - Math.atan2(before[2], before[1]));
            turn = ((turn % 360D) + 540D) % 360D - 180D;
            assertEquals(0D, turn, 4D, String.format("%06X keeps its hue", rgb));
        }
        // under the 4.5:1 lift the game's red came out as a pink 252,173,167
        int red = look.inkOf(0xFF5555);
        assertTrue(SeriesColors.distance(red, 0xFFFF5555) < SeriesColors.distance(0xFFFCADA7, 0xFFFF5555),
                String.format("red %06X stays nearer its source than the old pink", red & 0xFFFFFF));
    }

    /** After the lift dark red must not look like red; the same for every dark and light pair. */
    @Test
    void darkAndLightPairsStayApart() {
        ItemTipLook look = new ItemTipLook(new Theme("light", dev.dryaides.minuit.internal.ThemeFiles.builtIn("cream", ThemeChoice.Variant.LIGHT), FrameStyles.BUBBLY));
        int[][] pairs = {{0xAA0000, 0xFF5555}, {0x0000AA, 0x5555FF}, {0x00AA00, 0x55FF55}, {0x00AAAA, 0x55FFFF},
                {0xAA00AA, 0xFF55FF}, {0x555555, 0xAAAAAA}, {0xFFAA00, 0xFFFF55}};
        for (int[] pair : pairs) {
            double dark = SeriesColors.oklab(look.inkOf(pair[0]))[0];
            double light = SeriesColors.oklab(look.inkOf(pair[1]))[0];
            // 0.06 OKLab lightness: a step the eye tells apart on small text; the rule aims at 0.07, less 8-bit rounding
            assertTrue(light - dark >= 0.06D, String.format("%06X and %06X: lightness %.3f and %.3f", pair[0], pair[1], dark, light));
        }
    }
}
