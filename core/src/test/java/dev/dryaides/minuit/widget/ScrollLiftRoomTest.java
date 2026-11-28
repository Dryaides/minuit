package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The f9f98cc2 measure: three 20 px cards stacked from the top of a 60 px scroll fill it, nothing to scroll. */
class ScrollLiftRoomTest {

    @Test
    void cardsThatLiftOnHoverAddNothingToTheContentHeight() {
        ScrollComponent scroll = new ScrollComponent(new Box("list", 0, 0, 100, 60));
        for (int i = 0; i < 3; i++) {
            scroll.add(new CardComponent(new Box("card" + i, 0, i * 20, 100, 20)));
        }
        assertEquals(60, scroll.contentHeight());
    }
}
