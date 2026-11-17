package dev.dryaides.minuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/** Five segments with 2 px gaps in a 100 px bar: 92 px of bar, so two segments of 19 then three of 18, ending at the bar's end. */
class ProgressSegmentsTest {

    @Test
    void segmentsFillTheBarFromEdgeToEdge() {
        assertArrayEquals(new int[] {10, 19}, ProgressComponent.segment(10, 100, 5, 2, 0));
        assertArrayEquals(new int[] {31, 19}, ProgressComponent.segment(10, 100, 5, 2, 1));
        assertArrayEquals(new int[] {92, 18}, ProgressComponent.segment(10, 100, 5, 2, 4));
    }
}
