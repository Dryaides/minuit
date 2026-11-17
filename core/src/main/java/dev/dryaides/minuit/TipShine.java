package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Redraw;

/**
 * The light of {@link TipFrame#shine}: one sweep when the tip shows, as Legendary Tooltips' shine. First a band
 * {@link #BAND} px wide crosses the top and bottom edges left to right in {@link #PASS_MS} (white at alpha 0x77),
 * then the same band runs down the left and right edges in {@link #PASS_MS} (alpha 0x55); after that nothing draws
 * and no redraw is asked. The band starts just outside the frame and leaves just past it, so at half a pass it is
 * centred on the frame. It lights the outer {@link #EDGE} px of each edge, clear of the corners.
 */
final class TipShine {
    static final int PASS_MS = 500;
    static final int BAND = 8;
    static final int EDGE = 2;
    static final int ACROSS = 0x77FFFFFF;
    static final int DOWN = 0x55FFFFFF;

    private TipShine() {
    }

    /** Whether the player's motion setting lets the shine play. */
    static boolean allowed() {
        return MotionStyle.resolve(BaseComponent.reducedMotion(), BaseComponent.playerMotion(), null,
            BaseComponent.screenMotion()) != MotionStyle.NONE;
    }

    /** The band's leading offset from the start of an edge {@code span} px long, {@code t} ms into a pass. */
    static int bandAt(int span, long t) {
        return (int) (-BAND + (span + BAND) * t / PASS_MS);
    }

    /**
     * The shine over the frame whose outer box is {@code ox, oy, ow, oh}, {@code elapsed} ms after the tip showed,
     * keeping {@code inset} px clear at each corner; asks a redraw while it moves.
     */
    static void draw(Draw d, int ox, int oy, int ow, int oh, int inset, long elapsed) {
        if (elapsed < 0 || elapsed >= 2L * PASS_MS || !allowed()) {
            return;
        }
        Redraw.ask();
        if (elapsed < PASS_MS) {
            int a = ox + bandAt(ow, elapsed);
            int x0 = Math.max(ox + inset, a);
            int x1 = Math.min(ox + ow - inset, a + BAND);
            if (x1 > x0) {
                d.fill(x0, oy, x1, oy + EDGE, ACROSS);
                d.fill(x0, oy + oh - EDGE, x1, oy + oh, ACROSS);
            }
            return;
        }
        int a = oy + bandAt(oh, elapsed - PASS_MS);
        int y0 = Math.max(oy + inset, a);
        int y1 = Math.min(oy + oh - inset, a + BAND);
        if (y1 > y0) {
            d.fill(ox, y0, ox + EDGE, y1, DOWN);
            d.fill(ox + ow - EDGE, y0, ox + ow, y1, DOWN);
        }
    }
}
