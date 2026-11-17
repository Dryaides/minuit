package dev.dryaides.minuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A health bar hit from full to half at t = 1000: the lost half holds 400 ms, then drains over 500 ms. */
class BarTrailTest {

    @Test
    void lostPartHoldsThenDrains() {
        BarTrail bar = new BarTrail(1F);
        bar.set(0.5F, 1000, MotionStyle.SUBTLE);
        assertEquals(1F, bar.at(1399, MotionStyle.SUBTLE), 1e-6);
        assertEquals(0.75F, bar.at(1650, MotionStyle.SUBTLE), 1e-6);
        assertEquals(0.5F, bar.at(1900, MotionStyle.SUBTLE), 1e-6);
    }

    @Test
    void secondHitWhileDrainingStartsFromWhereTheTrailIs() {
        BarTrail bar = new BarTrail(1F);
        bar.set(0.5F, 1000, MotionStyle.SUBTLE);
        bar.set(0.25F, 1650, MotionStyle.SUBTLE);
        assertEquals(0.75F, bar.at(2000, MotionStyle.SUBTLE), 1e-6);
    }

    @Test
    void motionNoneShowsTheNewValueAtOnce() {
        BarTrail bar = new BarTrail(1F);
        bar.set(0.5F, 1000, MotionStyle.NONE);
        assertEquals(0.5F, bar.at(1000, MotionStyle.SUBTLE), 1e-6);
    }

    @Test
    void healPastTheTrailClearsIt() {
        BarTrail bar = new BarTrail(1F);
        bar.set(0.5F, 1000, MotionStyle.SUBTLE);
        bar.set(1F, 1100, MotionStyle.SUBTLE);
        assertEquals(1F, bar.at(1200, MotionStyle.SUBTLE), 1e-6);
        bar.set(0.9F, 1200, MotionStyle.SUBTLE);
        assertEquals(1F, bar.at(1300, MotionStyle.SUBTLE), 1e-6);
    }
}
