package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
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

    @Test
    void trackColorReplacesThePaletteTrackInTheDrawLayer() {
        Theme base = Themes.MINIMALIST;
        // Minimalist's outline has the track's own colour, so give it another one to tell the face from the rim.
        Theme theme = new Theme(base.id(), base.palette().with(Palette.Role.LINE, 0xFF654321), base.frame());
        int own = theme.palette().track();
        int custom = 0xFF123456;
        Pixels plain = new Pixels();
        new ProgressComponent(new Box("a", 0, 0, 100, 8)).fraction(0F).draw(plain, theme, -1, -1, 0F);
        Pixels dark = new Pixels();
        new ProgressComponent(new Box("b", 0, 0, 100, 8)).fraction(0F).trackColor(custom).draw(dark, theme, -1, -1, 0F);
        assertTrue(plain.colors.contains(own));
        assertFalse(dark.colors.contains(own));
        assertTrue(dark.colors.contains(custom));
    }

    private static final class Pixels extends Draw {
        final Set<Long> lit = new HashSet<>();
        final Set<Integer> colors = new HashSet<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            colors.add(argb);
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
