package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.CentredBarComponent;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A 42 x 9 centred bar: frame at x 0 and 41, inside x 1 to 40 (40 px, even), zero line at x 21. */
class CentredBarTest {
    private static final class Rects extends Draw {
        final List<int[]> fills = new ArrayList<>();
        final List<String> texts = new ArrayList<>();
        int clipRight = Integer.MAX_VALUE;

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
            this.clipRight = x1;
        }

        @Override
        public void endScissor() {
        }

        @Override
        public void tooltip(List<String> lines, int x, int y) {
        }
    }

    /**
     * Inside 40 px, zero line at x 21, half = 20 as in 2.3.0: a full positive fill asks for x 22 to 41, but only 19
     * inner pixels lie right of zero, so x 41 is the frame. Clipped, the last painted pixel is x 40.
     */
    @Test
    void fullFillEndsOnLastInnerPixel() {
        CentredBarComponent bar = new CentredBarComponent(new Box("b", 0, 0, 42, 9), 40);
        bar.setValue(40);
        Rects d = new Rects();
        Theme theme = Themes.MINIMALIST;
        bar.draw(d, theme, 0, 0, 1F);
        int accent = theme.palette().accent();
        int[] fill = null;
        for (int[] r : d.fills) {
            if (r[4] == accent && r[1] == 1 && r[3] == 8) {
                fill = r;
            }
        }
        assertEquals(22, fill[0]);
        assertEquals(42, fill[2]);
        assertEquals(41, Math.min(fill[2], d.clipRight));
    }
}
