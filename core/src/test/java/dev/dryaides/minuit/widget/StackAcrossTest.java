package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StackAcrossTest {

    private static StackComponent child(int w) {
        return new StackComponent(new Box("c", 0, 0, w, 20));
    }

    @Test
    void fillChildTakesWidthLeftByFixedChildrenAndGaps() {
        StackComponent row = new StackComponent(new Box("row", 10, 5, 200, 0)).gap(6).vertical(false);
        StackComponent a = row.add(child(40));
        StackComponent b = row.add(child(0));
        StackComponent c = row.add(child(30));
        assertEquals(200 - 40 - 30 - 2 * 6, b.box().w());
        assertEquals(10, a.box().x());
        assertEquals(10 + 40 + 6 + b.box().w() + 6, c.box().x());
    }

    @Test
    void twoFillChildrenSplitTheLeftover() {
        StackComponent row = new StackComponent(new Box("row", 0, 0, 101, 0)).gap(1).vertical(false);
        StackComponent a = row.add(child(0));
        StackComponent b = row.add(child(0));
        assertEquals(101 - 1, a.box().w() + b.box().w());
        assertEquals(50, b.box().w());
    }
}
