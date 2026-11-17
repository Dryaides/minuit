package dev.dryaides.minuit;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hatching stays in its box, lines up across boxes that share an origin, and a locked range stops the fill. */
class FillPatternTest {

    @Test
    void hatchStaysInsideItsBox() {
        Pixels d = new Pixels();
        FillPattern.HATCH.paint(d, 10, 20, 30, 26, 10, 20, 0xFF808080);
        assertFalse(d.lit.isEmpty());
        for (long px : d.lit) {
            int x = (int) (px >> 32);
            int y = (int) px;
            assertTrue(x >= 10 && x < 30 && y >= 20 && y < 26, "pixel " + x + "," + y);
        }
    }

    @Test
    void adjacentBoxesWithOneOriginMatchTheirUnion() {
        for (FillPattern pattern : new FillPattern[] {FillPattern.HATCH, FillPattern.CROSS_HATCH, FillPattern.DOTS, FillPattern.CHECKER}) {
            Pixels split = new Pixels();
            pattern.paint(split, 0, 0, 13, 6, 0, 0, -1);
            pattern.paint(split, 13, 0, 40, 6, 0, 0, -1);
            Pixels whole = new Pixels();
            pattern.paint(whole, 0, 0, 40, 6, 0, 0, -1);
            assertEquals(whole.lit, split.lit, pattern.kind().name());
        }
    }

    @Test
    void fillStopsAtTheLockedRange() {
        ProgressComponent bar = new ProgressComponent(new Box("bar", 0, 0, 100, 6)).locked(0.7F, 1F);
        assertEquals(0.7F, bar.reach(0.9F));
        assertEquals(0.4F, bar.reach(0.4F));
    }

    /** Records every pixel a fill covers. */
    private static final class Pixels extends Draw {
        final Set<Long> lit = new HashSet<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    lit.add(((long) x << 32) | (y & 0xFFFFFFFFL));
                }
            }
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
    }
}
