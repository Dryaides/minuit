package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.internal.TipDelay;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TipPlaceTest {

    @Test
    void tipNearRightEdgeOfAreaFlipsLeftAndStaysInside() {
        Box area = new Box("canvas", 0, 0, 200, 150);
        int[] at = TipDelay.place(190, 50, 60, 20, area, 0, 0);
        assertTrue(at[0] + 60 <= 200, "right edge inside the 200 px area");
        assertTrue(at[0] < 190, "left of the pointer");
    }

    @Test
    void noAreaAndNoScreenLeavesTheTipWhereItWas() {
        int[] at = TipDelay.place(190, 50, 60, 20, null, 0, 0);
        assertEquals(202, at[0]);
    }

    /** As the game does for an item: the tip goes down, here 2 px under the row it explains. */
    @Test
    void theTipSitsTwoPixelsUnderTheRowItExplains() {
        Box row = new Box("row", 20, 100, 300, 20);
        int[] at = TipDelay.place(60, 105, 80, 30, null, 400, 300, row);
        assertEquals(122, at[1]);
    }

    /** A row too low for a tip under it: the tip flips above, its bottom 2 px over the row. */
    @Test
    void nearTheBottomOfTheScreenTheTipGoesAboveTheRow() {
        Box row = new Box("row", 20, 270, 300, 20);
        int[] at = TipDelay.place(60, 275, 80, 30, null, 400, 300, row);
        assertEquals(238, at[1]);
    }

    @Test
    void atTheTopOfTheScreenTheTipGoesUnderTheRow() {
        Box row = new Box("row", 20, 10, 300, 20);
        int[] at = TipDelay.place(60, 15, 80, 30, null, 400, 300, row);
        assertEquals(32, at[1]);
    }

    /** Round Earth: with no room under or above, a tip that fits in the empty cell beside the row sits there, at the row's top. */
    @Test
    void withNoRoomUnderOrAboveTheTipSitsInTheEmptyCellBesideTheRow() {
        Box row = new Box("row", 20, 10, 300, 20);
        Box cell = new Box("room", 332, 10, 300, 40);
        int[] at = TipDelay.place(60, 15, 80, 30, null, 700, 50, row, cell);
        assertEquals(332, at[0]);
        assertEquals(10, at[1]);
    }

    @Test
    void aTipWiderThanTheEmptyCellStillGoesUnderTheRow() {
        Box row = new Box("row", 20, 10, 300, 20);
        Box cell = new Box("room", 332, 10, 60, 40);
        int[] at = TipDelay.place(60, 15, 80, 30, null, 700, 50, row, cell);
        assertEquals(32, at[1]);
    }
}
