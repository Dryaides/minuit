package dev.dryaides.minuit.internal;

import java.util.List;
import java.util.Random;

/**
 * The motion of {@link dev.dryaides.minuit.widget.ReelComponent}, after Meccha Crafteleon's map roulette: a strip
 * that eases out over 3200 ms onto its target card, one tick each time a new card reaches the marker.
 */
public final class ReelMath {

    public static final long SPIN_MS = 3200;
    public static final int LEAD_MIN = 30;
    public static final int LEAD_SPREAD = 8;
    public static final int TRAIL = 10;

    private ReelMath() {
    }

    public static double ease(double t) {
        double u = 1.0 - t;
        return 1.0 - u * u * u;
    }

    public static double progress(long elapsed, boolean reduced) {
        return reduced ? 1.0 : Maths.clamp(elapsed / (double) SPIN_MS, 0.0, 1.0);
    }

    public static double offset(double t, int target, int step) {
        return ease(t) * target * (double) step;
    }

    public static int under(double offset, int step) {
        return (int) Math.round(offset / step);
    }

    public static final int NO_REPEAT = 3;

    public static Strip strip(int size, int target, Random rng) {
        return strip(size, target, rng, NO_REPEAT);
    }

    public static Strip strip(int size, int target, Random rng, int window) {
        int w = Maths.clamp(window, 1, size);
        int lead = LEAD_MIN + rng.nextInt(LEAD_SPREAD);
        int[] cards = new int[lead + 1 + TRAIL];
        cards[lead] = target;
        // The lead is drawn backwards from the target, so each card only has to avoid the w - 1 after it
        // and a pick always exists.
        for (int i = lead - 1; i >= 0; i--) {
            cards[i] = pick(size, rng, cards, i + 1, Math.min(cards.length, i + w));
        }
        for (int i = lead + 1; i < cards.length; i++) {
            cards[i] = pick(size, rng, cards, Math.max(0, i - w + 1), i);
        }
        return new Strip(java.util.Arrays.stream(cards).boxed().toList(), lead);
    }

    private static int pick(int size, Random rng, int[] cards, int from, int to) {
        int n = rng.nextInt(size - (to - from));
        for (int c = 0; c < size; c++) {
            boolean taken = false;
            for (int j = from; j < to; j++) {
                taken |= cards[j] == c;
            }
            if (!taken && n-- == 0) {
                return c;
            }
        }
        throw new IllegalStateException();
    }

    public record Strip(List<Integer> cards, int landing) {
    }
}
