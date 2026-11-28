package dev.dryaides.minuit.widget;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeldCardClockTest {

    /**
     * Joining with a sword in hand shows nothing; taking a pickaxe shows the card whole for the game's 40 ticks
     * (2 s), fading over the toasts' 300 ms after; gone at 2.3 s, and at 2 s under reduced motion.
     */
    @Test
    void showsOnAChangeAndIsGoneAfterHoldAndFade() {
        HeldCardClock c = new HeldCardClock();
        c.offer("minecraft:iron_sword", 0);
        assertFalse(c.alive(16, false));
        c.offer("minecraft:iron_pickaxe", 1000);
        assertEquals(1F, c.alpha(1000 + 1999, false));
        assertTrue(c.alive(1000 + 2150, false));
        assertFalse(c.alive(1000 + 2000, true));
        assertFalse(c.alive(1000 + 2300, false));
    }
}
