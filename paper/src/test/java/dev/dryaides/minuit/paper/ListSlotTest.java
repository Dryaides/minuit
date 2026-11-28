package dev.dryaides.minuit.paper;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ListSlotTest {

    @Test
    void takesAnEmptySlotOrItsOwnButNeverAnotherPluginsObjective() {
        assertTrue(ListSlot.mayTake(null, PaperPlayerList.OBJECTIVE));
        assertTrue(ListSlot.mayTake(PaperPlayerList.OBJECTIVE, PaperPlayerList.OBJECTIVE));
        assertFalse(ListSlot.mayTake("health", PaperPlayerList.OBJECTIVE));
    }
}
