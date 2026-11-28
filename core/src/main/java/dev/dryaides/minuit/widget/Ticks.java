package dev.dryaides.minuit.widget;

import java.util.Arrays;
import java.util.function.DoubleFunction;

final class Ticks {
    private static final int RING = 64;

    private final long[] keys = new long[RING];
    private final String[] labels = new String[RING];

    Ticks() {
        clear();
    }

    void clear() {
        Arrays.fill(this.keys, Long.MIN_VALUE);
        Arrays.fill(this.labels, null);
    }

    String label(long unit, double value, DoubleFunction<String> format) {
        // Fibonacci hash: labelled units sit at a fixed stride, which floorMod(unit, 64) folds onto a few slots.
        int slot = (int) ((unit * 0x9E3779B97F4A7C15L) >>> 58);
        if (this.keys[slot] != unit || this.labels[slot] == null) {
            String text = format.apply(value);
            this.keys[slot] = unit;
            this.labels[slot] = text == null ? "" : text;
        }
        return this.labels[slot];
    }

    static long first(double lo, double unit) {
        return (long) Math.ceil(lo / unit - 1e-9D);
    }

    static long last(double hi, double unit) {
        return (long) Math.floor(hi / unit + 1e-9D);
    }

    static boolean every(long unit, int n) {
        return n > 0 && Math.floorMod(unit, (long) n) == 0L;
    }

    static double wrapped(double v, double period) {
        if (!(period > 0D)) {
            return v;
        }
        double r = v % period;
        if (r < 0D) {
            r += period;
        }
        return r == 0D || period - r < 1e-9D * period ? 0D : r;
    }

    static double delta(double v, double centre, double period) {
        double d = v - centre;
        if (!(period > 0D)) {
            return d;
        }
        d = wrapped(d, period);
        return d >= period / 2D ? d - period : d;
    }
}
