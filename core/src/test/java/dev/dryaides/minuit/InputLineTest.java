package dev.dryaides.minuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class InputLineTest {

    @Test
    void mouseTokensResolveAndOrdinaryKeysDoNot() {
        assertEquals(MouseGlyph.SCROLL_UP, MouseGlyph.of("mouse:scroll-up"));
        assertEquals(MouseGlyph.LEFT, MouseGlyph.of("mouse:Left"));
        assertNull(MouseGlyph.of("E"));
        assertNull(MouseGlyph.of("mouse:thumb"));
    }

    @Test
    void aPlusThatStartsAKeyIsThePlusKey() {
        assertEquals(new InputLine().keys("Ctrl", "+"), InputLine.parse("{Ctrl++}"));
        assertEquals(new InputLine().keys("+"), InputLine.parse("{+}"));
        assertEquals(new InputLine().keys("Ctrl", "F"), InputLine.parse("{Ctrl + F}"));
        assertEquals(new InputLine().keys("Ctrl", "+").words(" zoom"), InputLine.parse("{Ctrl++} zoom"));
    }
}
