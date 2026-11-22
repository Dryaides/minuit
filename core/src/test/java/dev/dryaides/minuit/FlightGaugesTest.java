package dev.dryaides.minuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FlightGaugesTest {

    /** An altimeter at 47 m showing 100 m with a tick every 10 m, numbered every 20 m: it sees -3 to 97 m. */
    @Test
    void tapeNumbersTheTicksAroundAValueBetweenTicks() {
        TapeComponent tape = new TapeComponent(new Box("alt", 0, 0, 40, 90), 100, 10);
        tape.setValue(47);
        assertArrayEquals(new double[] {0, 20, 40, 60, 80}, tape.labelsInView(), 1e-9);
        tape.setValue(-13);
        assertArrayEquals(new double[] {-60, -40, -20, 0, 20}, tape.labelsInView(), 1e-9);
    }

    /** A 42 px bar has 20 px each side of zero: a quarter of the range climbing fills 5 up, sinking 5 down. */
    @Test
    void centredBarFillsUpForClimbAndDownForSink() {
        CentredBarComponent bar = new CentredBarComponent(new Box("vs", 0, 0, 9, 42), 40);
        bar.setValue(10);
        assertEquals(5, bar.filled());
        bar.setValue(-10);
        assertEquals(-5, bar.filled());
        bar.setValue(-400);
        assertEquals(-20, bar.filled());
    }

    /** 50 on 0..100 sits half way; widening to 0..200 puts it at a quarter, narrowing to 0..40 pins it at the end. */
    @Test
    void gaugeRangeChangeKeepsTheNeedleProportional() {
        GaugeComponent gauge = new GaugeComponent(new Box("g", 0, 0, 60, 60), 0, 100, 50);
        assertEquals(0.5, gauge.needle(), 1e-9);
        gauge.range(0, 200);
        assertEquals(0.25, gauge.needle(), 1e-9);
        gauge.range(0, 40);
        assertEquals(1.0, gauge.needle(), 1e-9);
        assertEquals(50, gauge.value(), 1e-9);
    }
}
