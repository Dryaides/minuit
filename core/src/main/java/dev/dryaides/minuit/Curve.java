package dev.dryaides.minuit;

/**
 * A monotone cubic through evenly spaced samples (Fritsch-Carlson, as d3's curveMonotoneX): it passes through every
 * sample, never goes past one, and stays flat between equal ones. A NaN sample is a gap; the run on each side of it
 * ends as d3 ends a line, so two samples alone give a straight segment.
 */
final class Curve {

    interface Samples {
        double at(long number);
    }

    private Curve() {
    }

    /** The curve at {@code first + at}, NaN where either neighbouring sample is missing. */
    static double place(Samples s, long first, double at) {
        long index = (long) Math.floor(at);
        double t = at - index;
        long n = first + index;
        double a = s.at(n);
        if (t < 1e-9D) {
            return a;
        }
        double b = s.at(n + 1L);
        if (a != a || b != b) {
            return Double.NaN;
        }
        double m0 = tangent(s, n, a);
        double m1 = tangent(s, n + 1L, b);
        double t2 = t * t;
        double t3 = t2 * t;
        return (2D * t3 - 3D * t2 + 1D) * a + (t3 - 2D * t2 + t) * m0 + (3D * t2 - 2D * t3) * b + (t3 - t2) * m1;
    }

    private static double tangent(Samples s, long n, double v) {
        double before = s.at(n - 1L);
        double after = s.at(n + 1L);
        boolean back = before == before;
        boolean ahead = after == after;
        if (back && ahead) {
            return inner(v - before, after - v);
        }
        if (ahead) {
            double slope = after - v;
            double next = s.at(n + 2L);
            return end(slope, next == next ? inner(slope, next - after) : slope);
        }
        if (back) {
            double slope = v - before;
            double prev = s.at(n - 2L);
            return end(slope, prev == prev ? inner(before - prev, slope) : slope);
        }
        return 0D;
    }

    private static double inner(double s0, double s1) {
        double limit = Math.min(Math.min(Math.abs(s0), Math.abs(s1)), 0.25D * Math.abs(s0 + s1));
        return (Math.signum(s0) + Math.signum(s1)) * limit;
    }

    private static double end(double slope, double neighbour) {
        return (3D * slope - neighbour) / 2D;
    }
}
