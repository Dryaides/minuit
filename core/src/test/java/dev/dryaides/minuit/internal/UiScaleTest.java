package dev.dryaides.minuit.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class UiScaleTest {

    @Test
    void largestScaleFollowsTheGamesAutoRule() {
        assertEquals(4, UiScale.maxScale(1920, 1080));
        assertEquals(3, UiScale.maxScale(1366, 768));
    }

    @Test
    void stepsClampBetweenOneAndTheLargestScale() {
        assertEquals(1, UiScale.effective(2, -5, 960, 540));
        assertEquals(4, UiScale.effective(3, 5, 640, 360));
        assertEquals(4, UiScale.effective(3, 1, 640, 360));
        assertEquals(3, UiScale.effective(3, 0, 640, 360));
    }

    /** The GUI size the game gives a window: the framebuffer over the GUI Scale, rounded up. */
    private static int auto(int windowW, int windowH, int g) {
        return UiScale.effective(g, UiScale.AUTO, (windowW + g - 1) / g, (windowH + g - 1) / g);
    }

    /** The automatic UI scale: window in real pixels, game GUI Scale 2, 3, 4. */
    @Test
    void autoFitsTheWindowWithinThePickersSteps() {
        int[][] rows = {
                {1280, 720, 2, 2, 2},
                {1920, 1080, 3, 3, 3},
                {2560, 1440, 4, 4, 4},
                {3840, 2160, 5, 6, 6},
        };
        for (int[] r : rows) {
            for (int g = 2; g <= 4; g++) {
                assertEquals(r[g], auto(r[0], r[1], g), r[0] + "x" + r[1] + " at " + g);
            }
        }
    }

    /** A window four pixels short of 1920 wide or 1080 tall does not reach 3 at any GUI Scale. */
    @Test
    void autoStaysBelowAThresholdTheWindowMissesByAFewPixels() {
        for (int g = 2; g <= 4; g++) {
            assertEquals(2, auto(1916, 1080, g), "1916x1080 at " + g);
            assertEquals(2, auto(1920, 1076, g), "1920x1076 at " + g);
        }
    }

    /** The real window, when the port gives it, settles what the rounded GUI size cannot. */
    @Test
    void autoReadsTheRealWindowWhenKnown() {
        // 1919x1080 at 2: GUI 960 rebuilds 1920 (3); real 1919 / 640 = 2, 1080 / 360 = 3, so 2.
        assertEquals(2, real(1919, 1080, 2));
        assertEquals(3, real(1920, 1080, 2));
        // 1279x720 at 3: 1279 / 640 = 1, 720 / 360 = 2, auto 1; floor max(1, 0) = 1. Rebuilt 1281 / 640 = 2.
        assertEquals(1, real(1279, 720, 3));
        assertEquals(2, auto(1279, 720, 3));
    }

    private static int real(int windowW, int windowH, int g) {
        return UiScale.effective(g, UiScale.AUTO, (windowW + g - 1) / g, (windowH + g - 1) / g, windowW, windowH);
    }
}
