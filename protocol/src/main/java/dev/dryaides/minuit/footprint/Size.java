package dev.dryaides.minuit.footprint;

/** A footprint in cells, columns by rows, each 1 to 8. */
public record Size(int w, int h) {
    public static final int MAX = 8;
    public static final Size ONE = new Size(1, 1);

    public Size {
        if (w < 1 || w > MAX || h < 1 || h > MAX) throw new IllegalArgumentException("size " + w + "x" + h + " outside 1.." + MAX);
    }

    /** The size after a quarter turn. */
    public Size turned() { return new Size(h, w); }

    /** Where a grab cell (gx, gy) of this size lands after a quarter turn clockwise, in the turned size: (h-1-gy, gx). */
    public int[] turnGrab(int gx, int gy) { return new int[] {h - 1 - gy, gx}; }
}
