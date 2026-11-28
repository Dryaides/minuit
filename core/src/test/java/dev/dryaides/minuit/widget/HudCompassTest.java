package dev.dryaides.minuit.widget;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Compass geometry in the game's axes: north is -Z, east +X, yaw 0 faces south and yaw 90 faces west. */
class HudCompassTest {

    @Test
    void bearingFollowsTheGameAxes() {
        assertEquals(0F, HudCompass.bearing(0, 0, 0, -10), 1e-4);
        assertEquals(90F, HudCompass.bearing(0, 0, 10, 0), 1e-4);
        assertEquals(225F, HudCompass.bearing(5, 5, 0, 10), 1e-4);
    }

    @Test
    void yawTurnsIntoAHeading() {
        assertEquals(180F, HudCompass.headingOfYaw(0F), 1e-4);
        assertEquals(270F, HudCompass.headingOfYaw(90F), 1e-4);
        assertEquals(90F, HudCompass.headingOfYaw(-90F), 1e-4);
    }

    /** 180 degrees over 180 px is a pixel a degree; a target 20 degrees right across north sits 20 px right. */
    @Test
    void markerTakesTheShortWayAcrossNorth() {
        assertEquals(20F, HudCompass.offset(350F, 10F, 180F, 180), 1e-4);
        assertEquals(-20F, HudCompass.offset(10F, 350F, 180F, 180), 1e-4);
        assertEquals(45F, HudCompass.offset(0F, 90F, 180F, 90), 1e-4);
    }

    /** The demo's sheet: facing 30 the caret sits 15 degrees left of NE; facing the label's own heading it sits on it. */
    @Test
    void headingLabelSitsUnderTheCaret() {
        assertEquals(0F, HudCompass.offset(45F, 45F, 180F, 212), 1e-4);
        assertEquals(212F * 15F / 180F, HudCompass.offset(30F, 45F, 180F, 212), 1e-4);
    }
}
