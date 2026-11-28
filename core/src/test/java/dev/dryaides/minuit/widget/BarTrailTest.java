package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.MotionStyle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    void lossWhileATrailShowsKeepsItsTimeline() {
        BarTrail bar = new BarTrail(1F);
        bar.set(0.5F, 1000, MotionStyle.SUBTLE);
        bar.set(0.25F, 1650, MotionStyle.SUBTLE);
        assertEquals(0.25F, bar.at(1900, MotionStyle.SUBTLE), 1e-6);
    }

    /** 1 percent every 50 ms is 20 percent a second: the trail peaks near rate * (D + R)^2 / (4R) = 8.1 percent. */
    @Test
    void steadyDrainKeepsAShortTrail() {
        BarTrail bar = new BarTrail(1F);
        float peak = 0F;
        for (int i = 1; i <= 60; i++) {
            long now = 1000 + 50L * i;
            bar.set(1F - 0.01F * i, now, MotionStyle.SUBTLE);
            peak = Math.max(peak, bar.at(now, MotionStyle.SUBTLE) - bar.value());
        }
        float d = BarTrail.DELAY_MS;
        float r = BarTrail.DRAIN_MS;
        float bound = 0.2F / 1000F * (d + r) * (d + r) / (4 * r) + 0.01F;
        assertTrue(peak <= bound, "peak " + peak + " bound " + bound);
        assertTrue(peak < 0.15F);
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
