package dev.dryaides.minuit;

/**
 * The trailing loss of a bar: when the value drops, the part just lost holds for {@link #DELAY_MS} then drains to
 * the new value over {@link #DRAIN_MS}. A drop while a trail still shows does not restart that timeline, so a bar
 * that loses a little every frame keeps a short trail that catches up instead of a trail that only grows. A gain past the trail clears it; {@link MotionStyle#NONE} never shows one.
 */
final class BarTrail {

    static final long DELAY_MS = 400;
    static final long DRAIN_MS = 500;
    private static final long NEVER = Long.MIN_VALUE;

    private float value;
    private float from;
    private long lostAt = NEVER;

    BarTrail(float value) {
        this.value = value;
        this.from = value;
    }

    /** The paler shade of {@code color} the lost part shows in: halfway to the bar's empty track. */
    static int shade(Palette p, int color) {
        return Shapes.mix(color, p.track(), 0.5F);
    }

    float value() {
        return value;
    }

    /** Moves the bar to {@code next} at {@code now}. */
    void set(float next, long now, MotionStyle motion) {
        if (next == value) {
            return;
        }
        float shown = at(now, motion);
        if (motion == MotionStyle.NONE || next >= shown) {
            value = next;
            from = next;
            lostAt = NEVER;
            return;
        }
        if (next < value && shown <= value) {
            from = shown;
            lostAt = now;
        }
        value = next;
    }

    /** Where the trail ends at {@code now}: from the value up to the start of the loss, never below the value. */
    float at(long now, MotionStyle motion) {
        if (motion == MotionStyle.NONE || lostAt == NEVER) {
            return value;
        }
        long elapsed = now - lostAt;
        if (elapsed < DELAY_MS) {
            return from;
        }
        float t = (elapsed - DELAY_MS) / (float) DRAIN_MS;
        return t >= 1F ? value : from + (value - from) * t;
    }
}
