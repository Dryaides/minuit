package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;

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

    static int shade(Palette p, int color) {
        return Shapes.mix(color, p.track(), 0.5F);
    }

    float value() {
        return value;
    }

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
