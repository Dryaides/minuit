package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DecimalSliderTest {

    /** A gain at 0.5 in tenths: three steps right is 0.8 exactly, and a key past the end stays on 1.0. */
    @Test
    void stepsLandOnTheDeclaredTenths() {
        double[] seen = {Double.NaN};
        SliderComponent slider = SliderComponent.decimal(new Box("g", 0, 0, 120, 16), 0.0, 1.0, 0.1, 0.5,
                v -> seen[0] = v, null);
        for (int i = 0; i < 3; i++) {
            slider.keyPressed(InputKey.RIGHT, false);
        }
        assertEquals(0.8, seen[0]);
        for (int i = 0; i < 5; i++) {
            slider.keyPressed(InputKey.RIGHT, false);
        }
        assertEquals(1.0, seen[0]);
    }

    /** A saved 0.33 on a quarter-step slider rounds to the nearest quarter, 0.25: one step left reads 0. */
    @Test
    void offStepValueRoundsToNearestStep() {
        double[] seen = {Double.NaN};
        SliderComponent slider = SliderComponent.decimal(new Box("q", 0, 0, 120, 16), 0.0, 1.0, 0.25, 0.33,
                v -> seen[0] = v, null);
        slider.keyPressed(InputKey.RIGHT, false);
        assertEquals(0.5, seen[0]);
        slider.keyPressed(InputKey.LEFT, false);
        slider.keyPressed(InputKey.LEFT, false);
        assertEquals(0.0, seen[0]);
    }
}
