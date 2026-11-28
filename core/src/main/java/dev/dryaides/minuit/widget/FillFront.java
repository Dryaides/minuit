package dev.dryaides.minuit.widget;

final class FillFront {

    private final double ux;
    private final double uy;
    private final double start;
    final double length;

    FillFront(int w, int h, float angle) {
        double rad = Math.toRadians(angle);
        this.ux = snap(Math.cos(rad));
        this.uy = snap(-Math.sin(rad));
        double a = 0;
        double b = w * this.ux;
        double c = h * this.uy;
        double e = b + c;
        this.start = Math.min(Math.min(a, b), Math.min(c, e));
        this.length = Math.max(Math.max(a, b), Math.max(c, e)) - this.start;
    }

    private static double snap(double v) {
        return Math.abs(v) < 1e-9 ? 0 : v;
    }

    /**
     * The front's distance for a value 0 to 1: rounded down to a whole step, the full length at 1. The small slack
     * keeps a float such as 0.42F (0.41999998) on 42 of 100 pixels.
     */
    int front(float value, int step) {
        if (value >= 1F) {
            return (int) Math.ceil(this.length) + 1;
        }
        if (value <= 0F) {
            return 0;
        }
        int s = Math.max(1, step);
        return (int) Math.floor(value * this.length / s + 1e-4) * s;
    }

    boolean covers(int col, int row, double lo, double hi) {
        double d = (col + 0.5) * this.ux + (row + 0.5) * this.uy - this.start;
        return d >= lo && d < hi;
    }

    int[] span(int row, int from, int to, double lo, double hi) {
        int[] out = new int[2];
        spanInto(row, from, to, lo, hi, out);
        return out;
    }

    void spanInto(int row, int from, int to, double lo, double hi, int[] out) {
        int a = -1;
        int b = -1;
        for (int col = from; col < to; col++) {
            if (covers(col, row, lo, hi)) {
                if (a < 0) {
                    a = col;
                }
                b = col + 1;
            }
        }
        out[0] = a < 0 ? from : a;
        out[1] = a < 0 ? from : b;
    }

    static int cornerInset(int r, int row) {
        double dy = r - row - 0.5;
        double dx = Math.sqrt(Math.max(0, r * r - dy * dy));
        return (int) Math.round(r - dx);
    }

    static int faceInset(int r, int h, int row, int by) {
        int inset = 0;
        for (int k = row - by; k <= row + by; k++) {
            if (k < 0 || k >= h) {
                return Integer.MAX_VALUE / 2;
            }
            int edge = k < r ? cornerInset(r, k) : k >= h - r ? cornerInset(r, h - 1 - k) : 0;
            inset = Math.max(inset, edge);
        }
        return inset + by;
    }
}
