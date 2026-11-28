package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Themes;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A 66 x 66 radar: the middle is pixel 33, the rim 32 px out, blips stay 2 px inside it, so range 1 is 30 px and
 * range 0.5 is 15 px. A blip is a 4 x 3 cross, one pixel left of and above its place.
 */
class RadarComponentTest {
    private static final int BLIP = 0xFF00FF00;

    private static final class Rects extends Draw {
        final List<int[]> fills = new ArrayList<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            this.fills.add(new int[] {x0, y0, x1, y1, argb});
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

    private static int[] blipCorner(double bearing, double range, double heading) {
        RadarComponent radar = new RadarComponent(new Box("r", 0, 0, 66, 66)).heading(heading)
                .blip(0, bearing, range, Mark.BUG, BLIP);
        Rects d = new Rects();
        radar.draw(d, Themes.MINIMALIST, 0, 0, 1F);
        int x = Integer.MAX_VALUE;
        int y = Integer.MAX_VALUE;
        for (int[] r : d.fills) {
            if (r[4] == BLIP) {
                x = Math.min(x, r[0]);
                y = Math.min(y, r[1]);
            }
        }
        return new int[] {x, y};
    }

    /** East at heading 0 is right of the middle: 33 + 15 = 48 for the place, so the cross starts at 47, on the middle row. */
    @Test
    void bearingEastIsRightOfTheMiddleAtHeadingNorth() {
        assertEquals(47, blipCorner(90, 0.5, 0)[0]);
        assertEquals(32, blipCorner(90, 0.5, 0)[1]);
    }

    /** Facing south, east is on the left: 33 - 15 = 18, so the cross starts at 17. */
    @Test
    void bearingEastIsLeftOfTheMiddleAtHeadingSouth() {
        assertEquals(17, blipCorner(90, 0.5, 180)[0]);
    }

    /** Range 5 is past the rim: it sits where range 1 does, 33 + 30 = 63, the cross starting at 62. */
    @Test
    void blipPastTheRimIsPinnedToIt() {
        assertEquals(62, blipCorner(90, 1, 0)[0]);
        assertEquals(62, blipCorner(90, 5, 0)[0]);
    }
}
