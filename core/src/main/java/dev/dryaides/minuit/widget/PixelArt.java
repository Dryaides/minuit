package dev.dryaides.minuit.widget;

public final class PixelArt {
    private PixelArt() {
    }

    public static int span(double r, int k) {
        return span(r, k, false);
    }

    public static int span(double r, int k, boolean odd) {
        int s = centresIn(r, k, odd);
        // A diagonal cell barely inside sticks out of the stair as an L corner; pixel art leaves it out.
        return s == k + 1 && centresIn(r, k + 1, odd) < k ? k : s;
    }

    private static int centresIn(double r, int k, boolean odd) {
        double o = odd ? 0D : 0.5D;
        double h = k + o;
        double room = r * r - h * h;
        if (room < 0D) {
            return 0;
        }
        return Math.max(0, (int) Math.floor(Math.sqrt(room) - o + 1e-9D) + 1);
    }

    public static int span(double r, int k, int t) {
        return span(r, k, t, false);
    }

    public static int span(double r, int k, int t, boolean odd) {
        if (t <= 0) {
            return span(r, k, odd);
        }
        return Math.max(0, Math.min(span(r, k, odd) - t, span(r, k + t, odd)));
    }

    public static int fromMiddle(int index, int side) {
        int half = side / 2;
        if ((side & 1) != 0) {
            return Math.abs(index - half);
        }
        return index < half ? half - 1 - index : index - half;
    }

    static boolean onRay(double turn, double dx, double dy) {
        double angle = 2D * Math.PI * turn;
        double sx = Math.sin(angle);
        double sy = -Math.cos(angle);
        if (sx * dx + sy * dy < 0D) {
            return false;
        }
        double across = Math.abs(sx * dy - sy * dx) / Math.max(Math.abs(sx), Math.abs(sy));
        return across <= 0.5D + 1e-9D;
    }

    static int lineTop(double left, double middle, double right, double high) {
        int top = (int) Math.round(middle);
        top = Math.min(top, edgeTop(left, middle));
        top = Math.min(top, edgeTop(right, middle));
        if (high == high) {
            top = Math.min(top, (int) Math.round(high));
        }
        return top;
    }

    static int lineBottom(double left, double middle, double right, double low) {
        int bottom = (int) Math.round(middle);
        bottom = Math.max(bottom, edgeBottom(left, middle));
        bottom = Math.max(bottom, edgeBottom(right, middle));
        if (low == low) {
            bottom = Math.max(bottom, (int) Math.round(low));
        }
        return bottom + 1;
    }

    private static int edgeTop(double edge, double middle) {
        return edge == edge && edge < middle ? (int) Math.floor(edge) + 1 : Integer.MAX_VALUE;
    }

    private static int edgeBottom(double edge, double middle) {
        return edge == edge && edge > middle ? (int) Math.floor(edge) : Integer.MIN_VALUE;
    }
}
