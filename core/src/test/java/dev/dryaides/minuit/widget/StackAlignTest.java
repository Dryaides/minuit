package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StackAlignTest {

    @Test
    void paddedCentredColumnPlacesChildrenInTheMiddleOfTheInnerWidth() {
        StackComponent column = new StackComponent(new Box("col", 0, 0, 100, 0)).padding(6).align(StackComponent.Align.CENTER);
        StackComponent a = column.add(new StackComponent(new Box("a", 0, 0, 20, 20)));
        StackComponent b = column.add(new StackComponent(new Box("b", 0, 0, 20, 20)));
        // inner width 100 - 6 - 6 = 88; centred: 6 + (88 - 20) / 2 = 40
        assertEquals(40, a.box().x());
        assertEquals(40, b.box().x());
        assertEquals(20, a.box().w());
        // first at the top padding, the second one height and the default gap of 4 below
        assertEquals(6, a.box().y());
        assertEquals(6 + 20 + 4, b.box().y());
        assertEquals(6 + 20 + 4 + 20 + 6, column.box().h());
    }
}
