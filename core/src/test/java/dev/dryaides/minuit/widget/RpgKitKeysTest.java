package dev.dryaides.minuit.widget;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Rarity pips, tab keys and party arrows, as a player reads and presses them. */
class RpgKitKeysTest {

    @Test
    void rarityPipsCountTheLevelSoColourIsNotNeeded() {
        assertEquals(List.of(0, 1, 2, 3, 4),
                java.util.Arrays.stream(Rarity.values()).map(Rarity::pips).toList());
    }

    @Test
    void typedKeyPicksItsTabInEitherCase() {
        String[] keys = {"1", "2", null, "Q"};
        assertEquals(1, TabsComponent.tabForKey(keys, '2'));
        assertEquals(3, TabsComponent.tabForKey(keys, 'q'));
        assertEquals(-1, TabsComponent.tabForKey(keys, 'x'));
    }

    @Test
    void cycleKeySkipsDisabledTabsAndWraps() {
        // Tabs 0, 2, 3 shown (1 hidden), tab 3 disabled: from 2 the next is 0.
        assertEquals(0, TabsComponent.nextTab(List.of(0, 2, 3), i -> i != 3, 2));
        assertEquals(2, TabsComponent.nextTab(List.of(0, 2, 3), i -> i != 3, 0));
    }

    @Test
    void arrowsMoveInAGridOfTwoAndStopAtItsEdges() {
        // Five members in two columns: 0 1 / 2 3 / 4.
        assertEquals(2, PartyListComponent.move(0, 5, 2, 0, 1));
        assertEquals(3, PartyListComponent.move(2, 5, 2, 1, 0));
        assertEquals(3, PartyListComponent.move(3, 5, 2, 1, 0));
        assertEquals(3, PartyListComponent.move(3, 5, 2, 0, 1));
        assertEquals(0, PartyListComponent.move(-1, 5, 2, 0, 1));
    }
}
