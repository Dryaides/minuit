package dev.dryaides.minuit.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class UiScaleTest {

    @Test
    void largestScaleFollowsTheGamesAutoRule() {
        assertEquals(4, UiScale.maxScale(1920, 1080));
        assertEquals(3, UiScale.maxScale(1366, 768));
    }

    @Test
    void stepsClampBetweenOneAndTheLargestScale() {
        assertEquals(1, UiScale.effective(2, -5, 960, 540));
        assertEquals(4, UiScale.effective(3, 5, 640, 360));
        assertEquals(4, UiScale.effective(3, 1, 640, 360));
        assertEquals(3, UiScale.effective(3, 0, 640, 360));
    }
}
