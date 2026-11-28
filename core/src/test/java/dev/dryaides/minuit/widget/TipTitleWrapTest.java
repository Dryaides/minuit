package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.internal.TipLayout;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** idle-mc round 3: a card title longer than the card wraps like body lines instead of ending in "...". */
class TipTitleWrapTest {
    /** A font of 6 px per character, so a 60 px box holds 10 characters. */
    private static final class Font extends Draw {
        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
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
            return text.substring(0, Math.min(text.length(), maxWidth / 6));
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

    @Test
    void longTitleWrapsToTwoRowsKeepingEveryWord() {
        String title = "Enchanted Golden Apple Orchard";
        // Bold at 6 px a glyph plus 1: 210 px, wider than the 160 px row.
        List<String> rows = TipLayout.titleRows(new Font(), title, 160, Tip.TITLE_LINES);
        assertEquals(2, rows.size());
        assertEquals(title, String.join(" ", rows));
    }
}
