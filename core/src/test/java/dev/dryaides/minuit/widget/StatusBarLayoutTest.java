package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A status bar in a box 200 wide at x 40, every glyph of the font 6 px wide: left items run from 2 px inside the
 * left edge, right items end 2 px inside the right edge, items 4 px apart, the clock centred on the box.
 */
class StatusBarLayoutTest {
    private static final class Recorder extends Draw {
        final Map<String, Integer> textX = new HashMap<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
            textX.put(text, x);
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
    void itemsHugTheirEdgesAndTheClockIsCentred() {
        StatusBarComponent bar = new StatusBarComponent(new Box("status", 40, 0, 200, 12))
                .left(StatusBarComponent.text("AB"), StatusBarComponent.text("C"))
                .right(StatusBarComponent.text("DE"), StatusBarComponent.text("XYZ"))
                .center(() -> "14:00");
        Recorder d = new Recorder();
        bar.draw(d, Themes.MINIMALIST, -1, -1, 0F);

        // Box 40..240. "AB" 12 wide, "C" 6, "DE" 12, "XYZ" 18, "14:00" 30.
        assertEquals(42, d.textX.get("AB"));
        assertEquals(58, d.textX.get("C"));
        assertEquals(220, d.textX.get("XYZ"));
        assertEquals(204, d.textX.get("DE"));
        assertEquals(125, d.textX.get("14:00"));
    }
}
