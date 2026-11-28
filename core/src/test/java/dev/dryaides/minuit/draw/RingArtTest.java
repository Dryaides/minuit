package dev.dryaides.minuit.draw;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class RingArtTest {
    private static boolean[][] draw(int size, int cx, int cy, int r, int t, double start, double sweep) {
        int n = RingArt.build(cx, cy, r, t, start, sweep, 0, 0, 0xFFFFFFFF);
        int[] rects = RingArt.rects();
        boolean[][] px = new boolean[size][size];
        for (int i = 0; i < n; i++) {
            for (int y = rects[i * 5 + 1]; y < rects[i * 5 + 3]; y++) {
                for (int x = rects[i * 5]; x < rects[i * 5 + 2]; x++) {
                    assertFalse(px[y][x], "runs overlap at " + x + "," + y);
                    px[y][x] = true;
                }
            }
        }
        return px;
    }

    private static String[] rows(boolean[][] px) {
        String[] out = new String[px.length];
        for (int y = 0; y < px.length; y++) {
            StringBuilder b = new StringBuilder();
            for (boolean on : px[y]) {
                b.append(on ? '#' : '.');
            }
            out[y] = b.toString();
        }
        return out;
    }

    @Test
    void ringOfRadiusThreeIsTheHandDrawnCircle() {
        String[] expected = {
                ".####.",
                "#....#",
                "#....#",
                "#....#",
                "#....#",
                ".####.",
        };
        assertArrayEquals(expected, rows(draw(6, 3, 3, 3, 1, 0, 360)));
    }

    @Test
    void wholeRingIsTheSameUnderBothMirrors() {
        int r = 11;
        boolean[][] px = draw(2 * r, r, r, r, 3, 0, 360);
        for (int y = 0; y < 2 * r; y++) {
            for (int x = 0; x < 2 * r; x++) {
                assertEquals(px[y][x], px[y][2 * r - 1 - x], "left-right at " + x + "," + y);
                assertEquals(px[y][x], px[2 * r - 1 - y][x], "top-bottom at " + x + "," + y);
            }
        }
    }

    @Test
    void quarterArcStaysInItsQuadrant() {
        int r = 12;
        boolean[][] px = draw(2 * r, r, r, r, 4, 0, 90);
        int lit = 0;
        for (int y = 0; y < 2 * r; y++) {
            for (int x = 0; x < 2 * r; x++) {
                if (px[y][x]) {
                    lit++;
                    assertEquals(true, x >= r && y < r, "outside the top right quadrant at " + x + "," + y);
                }
            }
        }
        assertEquals(true, lit > 0);
    }
}
