package dev.dryaides.minuit.internal;

public final class Bounce {

    public static final long KNOB_TRAVEL_MS = 120;
    public static final long KNOB_STEP_MS = 50;
    public static final long KNOB_MS = KNOB_TRAVEL_MS + 2 * KNOB_STEP_MS;
    public static final long POP_MS = 60;
    public static volatile boolean popStyle;

    private Bounce() {
    }

    public static int knob(long ms, int run) {
        if (ms <= 0) {
            return 0;
        }
        if (ms < KNOB_TRAVEL_MS) {
            double u = 1.0 - ms / (double) KNOB_TRAVEL_MS;
            return (int) Math.round(run * (1.0 - u * u * u));
        }
        if (ms < KNOB_TRAVEL_MS + KNOB_STEP_MS) {
            return run + 2;
        }
        if (ms < KNOB_MS) {
            return run - 1;
        }
        return run;
    }

    public static int pop(long ms) {
        if (ms < 0) {
            return 0;
        }
        if (ms < POP_MS) {
            return -1;
        }
        return popStyle && ms < 2 * POP_MS ? 1 : 0;
    }
}
