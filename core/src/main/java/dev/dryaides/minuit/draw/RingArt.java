package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.widget.PixelArt;
import java.util.Arrays;

// Render thread only; a frame with a warm grid table allocates nothing.
final class RingArt {
    private static final int TURN = 3600;
    private static final int KEEP = 64;
    private static final int KEEP_MAX_RADIUS = 256;
    private static final int MAX_RADIUS = 2048;

    private static final int[] radii = new int[KEEP];
    private static final int[] thick = new int[KEEP];
    private static final int[][] grids = new int[KEEP][];
    private static final long[] stamps = new long[KEEP];
    private static long clock;
    private static int[] rects = new int[5 * 256];
    private static int[] scratch = new int[0];

    private RingArt() {
    }

    static int[] rects() {
        return rects;
    }

    static void draw(Draw d, int cx, int cy, int radius, int thickness, double startDeg, double sweepDeg, int on,
            int off, int argb) {
        int n = build(cx, cy, radius, thickness, startDeg, sweepDeg, on, off, argb);
        if (n > 0) {
            d.fills(rects, n);
        }
    }

    static int build(int cx, int cy, int radius, int thickness, double startDeg, double sweepDeg, int on, int off,
            int argb) {
        if (radius <= 0 || radius > MAX_RADIUS || thickness <= 0 || sweepDeg == 0D || Double.isNaN(sweepDeg) || Double.isNaN(startDeg)
                || (argb >>> 24) == 0 || (off > 0 && on <= 0)) {
            return 0;
        }
        int t = Math.min(thickness, radius);
        int[] grid = grid(radius, t);
        int side = 2 * radius;
        int from = (int) Math.round(startDeg * 10D);
        int span = (int) Math.round(Math.max(-360D, Math.min(360D, sweepDeg)) * 10D);
        if (span < 0) {
            from += span;
            span = -span;
        }
        boolean whole = span >= TURN;
        from = Math.floorMod(from, TURN);
        boolean dashed = on > 0 && off > 0;
        double period = on + off;
        double perTenth = 2D * Math.PI * (radius - t / 2D) / TURN;
        int left = cx - radius;
        int top = cy - radius;
        int n = 0;
        for (int row = 0; row < side; row++) {
            int runFrom = -1;
            for (int col = 0; col <= side; col++) {
                boolean in = false;
                if (col < side) {
                    int a = grid[row * side + col];
                    if (a >= 0) {
                        int along = Math.floorMod(a - from, TURN);
                        in = (whole || along <= span) && (!dashed || (along * perTenth) % period < on);
                    }
                }
                if (in) {
                    if (runFrom < 0) {
                        runFrom = col;
                    }
                } else if (runFrom >= 0) {
                    if ((n + 1) * 5 > rects.length) {
                        rects = Arrays.copyOf(rects, rects.length * 2);
                    }
                    int at = n++ * 5;
                    rects[at] = left + runFrom;
                    rects[at + 1] = top + row;
                    rects[at + 2] = left + col;
                    rects[at + 3] = top + row + 1;
                    rects[at + 4] = argb;
                    runFrom = -1;
                }
            }
        }
        return n;
    }

    private static int[] grid(int radius, int t) {
        if (radius > KEEP_MAX_RADIUS) {
            int cells = 4 * radius * radius;
            if (scratch.length < cells) {
                scratch = new int[cells];
            }
            raster(radius, t, scratch);
            return scratch;
        }
        int oldest = 0;
        for (int i = 0; i < KEEP; i++) {
            if (grids[i] != null && radii[i] == radius && thick[i] == t) {
                stamps[i] = ++clock;
                return grids[i];
            }
            if (stamps[i] < stamps[oldest]) {
                oldest = i;
            }
        }
        int side = 2 * radius;
        int[] g = raster(radius, t, new int[side * side]);
        radii[oldest] = radius;
        thick[oldest] = t;
        grids[oldest] = g;
        stamps[oldest] = ++clock;
        return g;
    }

    private static int[] raster(int radius, int t, int[] g) {
        int side = 2 * radius;
        for (int row = 0; row < side; row++) {
            int k = PixelArt.fromMiddle(row, side);
            int rim = PixelArt.span(radius, k);
            int hole = PixelArt.span(radius, k, t);
            double dy = row + 0.5D - radius;
            for (int col = 0; col < side; col++) {
                int i = PixelArt.fromMiddle(col, side);
                int a = -1;
                if (i < rim && i >= hole) {
                    double dx = col + 0.5D - radius;
                    int q = (int) Math.round(Math.toDegrees(Math.atan2(Math.abs(dx), Math.abs(dy))) * 10D);
                    if (dy < 0D) {
                        a = dx > 0D ? q : TURN - q;
                    } else {
                        a = dx > 0D ? TURN / 2 - q : TURN / 2 + q;
                    }
                    a %= TURN;
                }
                g[row * side + col] = a;
            }
        }
        return g;
    }
}
