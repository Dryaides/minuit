package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;

/**
 * A repeating pattern of whole GUI pixels painted in one ink over a face: diagonal hatching, cross hatching, dots, a
 * checker. Sizes are GUI pixels, so it stays crisp at any GUI scale. The pattern is anchored to an origin the caller
 * gives, not to the painted area, so areas painted apart with one origin line up and an area that grows or shrinks
 * does not make the pattern move. Each row goes out as runs in one {@link Draw#fills} call.
 */
@Incubating
public final class FillPattern {

    public enum Kind {
        NONE, HATCH, CROSS_HATCH, DOTS, CHECKER
    }

    /** Paints nothing. */
    public static final FillPattern NONE = new FillPattern(Kind.NONE, 1, 1, true);
    /** Rising lines ({@code ////}) every 4 pixels, 1 pixel wide. */
    public static final FillPattern HATCH = hatch(4, 1, true);
    /** Both diagonals every 4 pixels, 1 pixel wide. */
    public static final FillPattern CROSS_HATCH = crossHatch(4, 1);
    /** 1 pixel dots on a 3 pixel grid. */
    public static final FillPattern DOTS = dots(3, 1);
    /** 2 pixel squares, every other one painted. */
    public static final FillPattern CHECKER = checker(2);

    private final Kind kind;
    private final int spacing;
    private final int width;
    private final boolean rising;

    private FillPattern(Kind kind, int spacing, int width, boolean rising) {
        this.kind = kind;
        this.spacing = Math.max(1, spacing);
        this.width = Math.max(1, Math.min(width, this.spacing));
        this.rising = rising;
    }

    /** Diagonal lines {@code spacing} pixels apart along a row, {@code width} pixels wide; {@code rising} draws {@code /}, else {@code \}. */
    public static FillPattern hatch(int spacing, int width, boolean rising) {
        return new FillPattern(Kind.HATCH, spacing, width, rising);
    }

    /** Both diagonals, {@code spacing} pixels apart along a row, {@code width} pixels wide. */
    public static FillPattern crossHatch(int spacing, int width) {
        return new FillPattern(Kind.CROSS_HATCH, spacing, width, true);
    }

    /** Square dots {@code size} pixels wide on a grid of {@code spacing} pixels. */
    public static FillPattern dots(int spacing, int size) {
        return new FillPattern(Kind.DOTS, spacing, size, true);
    }

    /** Squares {@code cell} pixels wide, every other one painted. */
    public static FillPattern checker(int cell) {
        return new FillPattern(Kind.CHECKER, cell, cell, true);
    }

    public Kind kind() {
        return this.kind;
    }

    public int spacing() {
        return this.spacing;
    }

    public int width() {
        return this.width;
    }

    public boolean rising() {
        return this.rising;
    }

    static final float INK_STEP = 0.22F;

    /**
     * The default ink: the track's own colour moved {@link #INK_STEP} of the way towards white on a dark track,
     * towards black on a light one, so the pattern reads on the track it sits on in any palette and stays weaker
     * than a fill.
     */
    public static int ink(Palette p) {
        int track = p.track() | 0xFF000000;
        return Shapes.mix(track, Shapes.luminance(track) < 0.18 ? 0xFFFFFFFF : 0xFF000000, INK_STEP);
    }

    boolean on(int dx, int dy) {
        switch (this.kind) {
            case HATCH:
                return Math.floorMod(this.rising ? dx + dy : dx - dy, this.spacing) < this.width;
            case CROSS_HATCH:
                return Math.floorMod(dx + dy, this.spacing) < this.width || Math.floorMod(dx - dy, this.spacing) < this.width;
            case DOTS:
                return Math.floorMod(dx, this.spacing) < this.width && Math.floorMod(dy, this.spacing) < this.width;
            case CHECKER:
                return ((Math.floorDiv(dx, this.spacing) + Math.floorDiv(dy, this.spacing)) & 1) == 0;
            default:
                return false;
        }
    }

    /** Paints the pattern in {@code ink} over the box x0, y0 to x1, y1 and nowhere else, anchored at {@code ox}, {@code oy}. */
    public void paint(Draw d, int x0, int y0, int x1, int y1, int ox, int oy, int ink) {
        paint(d, x0, y0, x1, y1, 0, 0, 0, 0, 0, ox, oy, ink);
    }

    /**
     * As {@link #paint(Draw, int, int, int, int, int, int, int)} over the columns {@code x0} to {@code x1} of a face
     * {@code fw} by {@code fh} at fx, fy with corners of radius {@code r}, as {@link Shapes#rounded} draws it: the
     * pattern keeps inside the face's corners and is anchored at {@code ox}, {@code oy}: give faces cut from one
     * track the same anchor and their patterns line up.
     */
    public void paintFace(Draw d, int fx, int fy, int fw, int fh, int r, int x0, int x1, int ox, int oy, int ink) {
        paint(d, Math.max(x0, fx), fy, Math.min(x1, fx + fw), fy + fh, fx, fw, Math.max(0, Math.min(r, Math.min(fw, fh) / 2)),
                fh, 1, ox, oy, ink);
    }

    /** Render thread only; Draw.fills consumes it before returning and no backend keeps it. */
    private static int[] scratch = new int[64 * 5];

    private void paint(Draw d, int x0, int y0, int x1, int y1, int fx, int fw, int r, int fh, int rounded, int ox,
                       int oy, int ink) {
        if (this.kind == Kind.NONE || x1 <= x0 || y1 <= y0) {
            return;
        }
        int[] rects = scratch;
        int count = 0;
        for (int y = y0; y < y1; y++) {
            int from = x0;
            int to = x1;
            if (rounded != 0 && r > 0) {
                int inset = Shapes.rowInset(r, fh, y - y0);
                from = Math.max(from, fx + Shapes.left(inset));
                to = Math.min(to, fx + fw - Shapes.right(inset));
            }
            int run = Integer.MIN_VALUE;
            for (int x = from; x <= to; x++) {
                boolean paint = x < to && on(x - ox, y - oy);
                if (paint && run == Integer.MIN_VALUE) {
                    run = x;
                } else if (!paint && run != Integer.MIN_VALUE) {
                    if (count * 5 + 5 > rects.length) {
                        rects = scratch = java.util.Arrays.copyOf(rects, rects.length * 2);
                    }
                    int at = count++ * 5;
                    rects[at] = run;
                    rects[at + 1] = y;
                    rects[at + 2] = x;
                    rects[at + 3] = y + 1;
                    rects[at + 4] = ink;
                    run = Integer.MIN_VALUE;
                }
            }
        }
        if (count > 0) {
            d.fills(rects, count);
        }
    }
}
