package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BarListTest {

    /** A quarter of a 40 px bar is 10 px; past full stops at 40 and NaN shows an empty bar. */
    @Test
    void fillIsTheFractionOfTheBarWidth() {
        BarListComponent list = new BarListComponent(new Box("t", 0, 0, 96, 20)).row("THR");
        list.set(0, 0.25);
        assertEquals(10, list.filled(0, 40));
        list.set(0, 1.5);
        assertEquals(40, list.filled(0, 40));
        list.set(0, Double.NaN);
        assertEquals(0, list.filled(0, 40));
    }

    /** Four segments in 43 px are 10 px each with a 1 px gap, so 0.625 lights two and a half: 10 + 10 + 5. */
    @Test
    void segmentedFillLightsWholeSegmentsThenAPartOne() {
        BarListComponent list = new BarListComponent(new Box("t", 0, 0, 96, 20)).row("LOX").segments(0, 4);
        list.set(0, 0.625);
        assertEquals(25, list.filled(0, 43));
    }

    /** A vertical bar of 40 px from y 10 to 50 at 0.25 fills its bottom 10 px: y 40 to 50. */
    @Test
    void verticalFillGrowsFromTheBottom() {
        BarListComponent list = new BarListComponent(new Box("t", 0, 0, 40, 80)).row("THR").vertical(true);
        list.set(0, 0.25);
        assertEquals(40, list.fillTop(0, 10, 40));
        assertEquals(10, list.filled(0, 40));
    }
}
