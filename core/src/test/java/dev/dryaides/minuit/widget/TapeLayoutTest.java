package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tick geometry of a 40 x 90 tape: the inside is 38 x 88, its middle at y 45, 0.88 px per unit of a 100 span. */
class TapeLayoutTest {
    private static final class Rects extends Draw {
        final List<int[]> fills = new ArrayList<>();
        final List<String> texts = new ArrayList<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            this.fills.add(new int[] {x0, y0, x1, y1, argb});
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
            this.texts.add(text);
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

    private static List<int[]> ticks(TapeComponent tape, int width) {
        Rects d = new Rects();
        Theme theme = Themes.MINIMALIST;
        int ink = Ink.soft(theme.palette(), theme.palette().well());
        tape.draw(d, theme, 0, 0, 1F);
        List<int[]> out = new ArrayList<>();
        for (int[] r : d.fills) {
            if (r[4] == ink && r[3] - r[1] == 1 && r[2] - r[0] == width) {
                out.add(new int[] {r[0], r[2], r[1]});
            }
        }
        return out;
    }

    private static TapeComponent tape(double value) {
        TapeComponent t = new TapeComponent(new Box("t", 0, 0, 40, 90), 100, 10).labelEvery(0);
        t.setValue(value);
        return t;
    }

    /** Mirrored about the box's vertical axis (x to 40 - x), the left ticks stand where the right ticks do, row for row. */
    @Test
    void leftScaleMirrorsRightScale() {
        List<int[]> right = ticks(tape(50), 2);
        List<int[]> left = ticks(tape(50).scaleSide(SurfaceSide.LEFT), 2);
        assertEquals(11, right.size());
        assertEquals(right.size(), left.size());
        assertEquals(37, right.get(0)[0]);
        assertEquals(1, left.get(0)[0]);
        for (int i = 0; i < right.size(); i++) {
            assertEquals(40 - right.get(i)[1], left.get(i)[0]);
            assertEquals(right.get(i)[2], left.get(i)[2]);
        }
    }

    /** At 47 the 60 tick sits 13 x 0.88 = 11.44 px above the middle (y 34) and the 40 tick 6.16 px below (y 51); inverted swaps the sides. */
    @Test
    void invertedPutsHigherValuesBelowTheMiddle() {
        List<Integer> up = rows(ticks(tape(47), 2));
        List<Integer> down = rows(ticks(tape(47).inverted(true), 2));
        assertTrue(up.contains(34) && up.contains(51));
        assertTrue(down.contains(56) && down.contains(39));
        assertFalse(down.contains(34));
    }

    /** Value 50 on 0 to 100, a tick every 10 and a minor between: 11 step ticks (3 px) and 10 minor ticks (2 px). */
    @Test
    void minorTicksFallBetweenSteps() {
        TapeComponent t = tape(50).minorEvery(2);
        assertEquals(11, ticks(t, 3).size());
        assertEquals(10, ticks(t, 2).size());
    }

    /**
     * A heading of 359.7 is 0.3 short of a full turn; shown to whole degrees it is 360, which is the same direction as 0.
     * The readout uses the built-in number, which pads nothing, so it reads "0".
     */
    @Test
    void headingJustUnderFullTurnReadsZero() {
        TapeComponent t = new TapeComponent(new Box("t", 0, 0, 40, 90), 100, 10).labelEvery(0).wrap(360);
        t.setValue(359.7);
        Rects d = new Rects();
        t.draw(d, Themes.MINIMALIST, 0, 0, 1F);
        assertTrue(d.texts.contains("0"), d.texts.toString());
        assertFalse(d.texts.contains("360"), d.texts.toString());
    }

    private static List<Integer> rows(List<int[]> ticks) {
        List<Integer> out = new ArrayList<>();
        for (int[] t : ticks) {
            out.add(t[2]);
        }
        return out;
    }
}
