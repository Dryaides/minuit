package dev.dryaides.minuit.internal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The green and orange accents take white text; a pale fill keeps dark text. */
class AccentInkTest {
    @Test
    void greenAndOrangeAccentsTakeWhite() {
        // The shipped accents/green.json and accents/orange.json, light and dark variants.
        assertTrue(Accent.whiteOn(0xFF16A34A));
        assertTrue(Accent.whiteOn(0xFF22C55E));
        assertTrue(Accent.whiteOn(0xFFEA580C));
        assertTrue(Accent.whiteOn(0xFFF97316));
    }

    @Test
    void paleYellowKeepsDarkText() {
        assertFalse(Accent.whiteOn(0xFFFDE047));
        assertFalse(Accent.whiteOn(0xFFFEF08A));
    }
}
