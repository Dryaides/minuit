package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Equal whole-pixel widths and the wrap threshold, worked by hand. */
class LabeledButtonRowTest {

    @Test
    void remainderGoesToTheLastButtons() {
        // 102 px, 3 buttons, 2 gaps of 2: 98 px to share, 32 each and 2 left over for the last two.
        assertArrayEquals(new int[] {32, 33, 33}, LabeledButtonRowComponent.widths(102, 3, 2));
        assertArrayEquals(new int[] {33, 33, 33}, LabeledButtonRowComponent.widths(103, 3, 2));
    }

    @Test
    void wrapsWhenAButtonWouldGoUnderTheMinimum() {
        // 4 buttons at 40 px with 2 px gaps need 166 px.
        assertEquals(4, LabeledButtonRowComponent.perLine(166, 4, 2, 40));
        assertEquals(3, LabeledButtonRowComponent.perLine(165, 4, 2, 40));
        assertEquals(1, LabeledButtonRowComponent.perLine(10, 4, 2, 40));
    }

    @Test
    void narrowRowGrowsASecondLine() {
        LabeledButtonRowComponent row = new LabeledButtonRowComponent(new Box("row", 10, 50, 130, 0), "");
        for (int i = 0; i < 4; i++) {
            row.add("b" + i, () -> { });
        }
        // 130 px holds 3 buttons of 42 (126 + 4 gap = 130); the fourth starts the second line, 20 + 2 below.
        assertEquals(42, row.h);
        ButtonComponent fourth = row.buttons().get(3);
        assertEquals(10, fourth.x);
        assertEquals(72, fourth.y);
        assertEquals(42, fourth.w);
    }
}
