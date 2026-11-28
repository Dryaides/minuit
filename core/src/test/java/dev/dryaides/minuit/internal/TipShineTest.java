package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.draw.Draw;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.Redraw;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The frame shine as {@link TipShine} states it: two passes of 500 ms, a band 8 px wide that enters just outside
 * the frame and leaves just past it, so half way through a pass it sits centred on the frame.
 */
class TipShineTest {

    /** A frame 100 by 40 at (10, 20), one pixel kept clear at each corner. */
    private static final int OX = 10;
    private static final int OY = 20;
    private static final int OW = 100;
    private static final int OH = 40;

    private static List<int[]> shine(long elapsed) {
        List<int[]> fills = new ArrayList<>();
        Draw d = new Draw() {
            @Override
            protected void rect(int x0, int y0, int x1, int y1, int argb) {
                fills.add(new int[] {x0, y0, x1, y1, argb >>> 24});
            }

            @Override
            protected void string(String text, int x, int y, int argb) {
            }

            @Override
            public int width(String text) {
                return 6 * text.length();
            }

            @Override
            public String cut(String text, int maxWidth) {
                return text;
            }

            @Override
            public void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH, float alpha) {
            }

            @Override
            protected void pushPose(float x, float y, float scale) {
            }

            @Override
            protected void popPose() {
            }

            @Override
            public void scissor(int x0, int y0, int x1, int y1) {
            }

            @Override
            public void endScissor() {
            }

            @Override
            public void tooltip(List<String> lines, int x, int y) {
            }
        };
        Redraw.take();
        TipShine.draw(d, OX, OY, OW, OH, 1, elapsed);
        return fills;
    }

    @Test
    void halfWayAcrossTheBandIsCentredOnTopAndBottomEdges() {
        List<int[]> fills = shine(250);
        assertTrue(Redraw.take());
        assertEquals(2, fills.size());
        // centre of a 100 px frame is 50 px in; the 8 px band spans 46 to 54
        assertArrayEquals(new int[] {OX + 46, OY, OX + 54, OY + 2, 0x77}, fills.get(0));
        assertArrayEquals(new int[] {OX + 46, OY + OH - 2, OX + 54, OY + OH, 0x77}, fills.get(1));
    }

    @Test
    void halfWayDownTheBandIsCentredOnTheSides() {
        List<int[]> fills = shine(750);
        assertEquals(2, fills.size());
        // centre of a 40 px frame is 20 px down; the band spans 16 to 24, at the second pass's alpha
        assertArrayEquals(new int[] {OX, OY + 16, OX + 2, OY + 24, 0x55}, fills.get(0));
        assertArrayEquals(new int[] {OX + OW - 2, OY + 16, OX + OW, OY + 24, 0x55}, fills.get(1));
    }

    @Test
    void atTheStartTheBandIsStillOutsideButMoving() {
        assertTrue(shine(0).isEmpty());
        assertTrue(Redraw.take());
    }

    @Test
    void afterBothPassesNothingDrawsAndNoRedrawIsAsked() {
        assertTrue(shine(1000).isEmpty());
        assertFalse(Redraw.take());
    }

    @Test
    void reducedMotionDrawsNone() {
        HostState.reducedMotion(true);
        try {
            assertTrue(shine(250).isEmpty());
            assertFalse(Redraw.take());
        } finally {
            HostState.reducedMotion(false);
        }
    }
}
