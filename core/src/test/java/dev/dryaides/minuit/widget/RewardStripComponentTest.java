package dev.dryaides.minuit.widget;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** How many 18 px slots a reward strip shows before it counts the rest in a "+N", worked by hand. */
class RewardStripComponentTest {

    @Test
    void allSlotsShowWhenTheyFitExactly() {
        // Two slots and one 2 px gap: 38 px.
        assertEquals(2, RewardStripComponent.slotsShown(38, 2, 12));
    }

    @Test
    void theRestMakesRoomForThePlusCount() {
        // Seven slots need 7 * 18 + 6 * 2 = 138 px; in 123 px, 12 px of "+2" and its gap leave 109: five slots of 20.
        assertEquals(5, RewardStripComponent.slotsShown(123, 7, 12));
        // Three slots need 58 px; in 50 px the "+N" leaves 36: one slot.
        assertEquals(1, RewardStripComponent.slotsShown(50, 3, 12));
        assertEquals(0, RewardStripComponent.slotsShown(14, 3, 12));
    }
}
