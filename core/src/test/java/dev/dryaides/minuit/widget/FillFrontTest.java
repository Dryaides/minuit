package dev.dryaides.minuit.widget;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FillFrontTest {

    private static int covered(FillFront f, int w, int h, float value, int step, int[] rowsOut) {
        int hi = f.front(value, step);
        int count = 0;
        for (int row = 0; row < h; row++) {
            for (int col = 0; col < w; col++) {
                if (f.covers(col, row, -1, hi)) {
                    count++;
                    rowsOut[row]++;
                }
            }
        }
        return count;
    }

    /** 42 % of a 100 px wide face, left to right, is its first 42 columns, every row. */
    @Test
    void leftToRightFillsWholeColumns() {
        FillFront f = new FillFront(100, 20, 0F);
        assertArrayEquals(new int[]{0, 42}, f.span(7, 0, 100, -1, f.front(0.42F, 1)));
        assertEquals(42 * 20, covered(f, 100, 20, 0.42F, 1, new int[20]));
    }

    /** Half of a 20 px tall face, bottom to top, is its bottom 10 rows, whole. */
    @Test
    void bottomToTopFillsTheLowerRows() {
        FillFront f = new FillFront(100, 20, 90F);
        int[] rows = new int[20];
        covered(f, 100, 20, 0.5F, 1, rows);
        for (int row = 0; row < 20; row++) {
            assertEquals(row >= 10 ? 100 : 0, rows[row], "row " + row);
        }
    }

    /** With 10 px steps, 0.42 of 100 px rounds down to the 40 px step. */
    @Test
    void stepRoundsTheFrontDown() {
        FillFront f = new FillFront(100, 20, 0F);
        assertEquals(40 * 20, covered(f, 100, 20, 0.42F, 10, new int[20]));
    }
}
