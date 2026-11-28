package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextComponentTest {

    /**
     * At the default 6 px per character in a 50 px box: "alpha beta" is 60 px, so each word of
     * "alpha beta gamma delta" takes its own line; four lines of 10 px.
     */
    @Test
    void wrappedTextIsAsTallAsItsLines() {
        TextComponent t = new TextComponent(new Box("t", 0, 0, 50, 0), "alpha beta gamma delta").wrap(true);
        assertEquals(4 * 10, t.preferredHeight());
        assertEquals(4 * 10, t.box().h());
    }
}
