package dev.dryaides.minuit.widget;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AttitudeComponentTest {

    /** Hand values: tan 10 / tan 30 = 0.30540, times half of 120 px = 18.324 px above the middle. */
    @Test
    void conformalRungLiesOnItsWorldAngle() {
        assertEquals(-18.324F, AttitudeComponent.offset(10F, 0.5F, 60F, 120), 0.01F);
    }

    /** At 45 degrees off axis with a 90 degree field of view, tan 45 / tan 45 = 1: the top edge of the layer. */
    @Test
    void halfFieldOfViewReachesTheLayerEdge() {
        assertEquals(-50F, AttitudeComponent.offset(45F, 0.5F, 90F, 100), 0.01F);
    }
}
