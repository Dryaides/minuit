package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.widget.ItemArt;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Rule: an icon never draws outside the room it is given, and pixel art lands on whole screen
 * pixels. A 9 px room at (20, 20) is the screen box [20 gs, 29 gs) at GUI scale gs, whatever the art.
 */
class IconMarkRoomTest {
    private static final int AT = 20;
    private static final int ROOM = 9;

    private static final class Screen extends Draw {
        final int gs;
        final List<float[]> rects = new ArrayList<>();

        Screen(int gs) {
            this.gs = gs;
        }

        @Override
        public int guiScale() {
            return this.gs;
        }

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            float s = atScale() * this.gs;
            this.rects.add(new float[]{atX() * this.gs + x0 * s, atY() * this.gs + y0 * s,
                    atX() * this.gs + x1 * s, atY() * this.gs + y1 * s});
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

    private static void assertInRoom(IconArt art, int gs, String what) {
        Screen d = new Screen(gs);
        art.draw(d, AT + (ROOM - art.width()) / 2, AT + (ROOM - art.height()) / 2, 0xFFFFFFFF, 1F);
        assertFalse(d.rects.isEmpty(), what + " drew nothing at GUI scale " + gs);
        float lo = AT * gs;
        float hi = (AT + ROOM) * gs;
        for (float[] r : d.rects) {
            for (float v : r) {
                assertTrue(v >= lo - 1e-3F && v <= hi + 1e-3F, what + " at GUI scale " + gs + " reaches " + v + ", room " + lo + ".." + hi);
                assertTrue(Math.abs(v - Math.round(v)) < 1e-3F, what + " at GUI scale " + gs + " has an edge at " + v);
            }
        }
    }

    @Test
    void kitMarksStayInTheirRoomOnWholePixels() {
        for (int gs = 1; gs <= 4; gs++) {
            for (Icon icon : new Icon[]{Icon.CLOSE, Icon.NEXT, Icon.CHECK, Icon.SETTINGS, Icon.COIN}) {
                assertInRoom(Themes.MINIMALIST.mark(icon), gs, icon.toString());
            }
        }
    }

    @Test
    void wideArtStaysInTheRoomSideways() {
        IconArt wide = new IconArt() {
            @Override
            public int width() {
                return 20;
            }

            @Override
            public int height() {
                return 8;
            }

            @Override
            public void draw(Draw d, int x, int y, int color, float alpha) {
                d.fill(x, y, x + 20, y + 8, color);
            }
        };
        for (int gs = 2; gs <= 4; gs++) {
            Screen d = new Screen(gs);
            IconArt fitted = ItemArt.fitted(wide, ROOM);
            fitted.draw(d, AT, AT, 0xFFFFFFFF, 1F);
            for (float[] r : d.rects) {
                assertTrue(r[0] >= AT * gs - 1e-3F && r[2] <= (AT + ROOM) * gs + 1e-3F,
                        "20 px wide art at GUI scale " + gs + " spans " + r[0] + ".." + r[2]);
            }
        }
    }
}
