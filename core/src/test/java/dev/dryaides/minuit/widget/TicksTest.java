package dev.dryaides.minuit.widget;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TicksTest {
    /** minorEvery(4).labelEvery(4) labels every 16th unit; units 0 and 64 shared a slot of the old 64-entry ring. */
    @Test
    void labelsAtStrideSixteenAreFormattedOncePerUnit() {
        Ticks ticks = new Ticks();
        int[] calls = {0};
        for (int frame = 0; frame < 3; frame++) {
            for (long unit = 0; unit <= 112; unit += 16) {
                String s = ticks.label(unit, unit, v -> {
                    calls[0]++;
                    return Long.toString((long) v);
                });
                assertEquals(Long.toString(unit), s);
            }
        }
        assertEquals(8, calls[0]);
    }

    @Test
    void nullLabelIsEmptyAndNotFormattedAgain() {
        Ticks ticks = new Ticks();
        int[] calls = {0};
        assertEquals("", ticks.label(5, 5, v -> {
            calls[0]++;
            return null;
        }));
        ticks.label(5, 5, v -> {
            calls[0]++;
            return null;
        });
        assertEquals(1, calls[0]);
    }

    /** North reached from below, by a hair of rounding or exactly at -360, reads 0: not 360, not -0. */
    @Test
    void headingAtNorthWrapsToPlainZero() {
        assertEquals(0D, Ticks.wrapped(-1e-13D, 360D));
        assertEquals(0D, Ticks.wrapped(-360D, 360D));
    }
}
