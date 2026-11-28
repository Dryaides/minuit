package dev.dryaides.minuit.draw;

public final class CutScroll {
    static final int SPEED = 30;
    static final int START_PAUSE_MS = 1000;
    static final int END_PAUSE_MS = 1500;
    private static final long LEFT_MS = 150;

    private static String hovered;
    private static final long[] HOVER = new long[2];

    private CutScroll() {
    }

    public static float offset(long ms, int travel) {
        if (travel <= 0 || ms < START_PAUSE_MS) {
            return 0F;
        }
        long moving = travel * 1000L / SPEED;
        long t = ms % (START_PAUSE_MS + moving + END_PAUSE_MS);
        if (t < START_PAUSE_MS) {
            return 0F;
        }
        return Math.min(travel, (t - START_PAUSE_MS) * SPEED / 1000F);
    }

    static float offsetOf(String full, int travel, long now) {
        synchronized (HOVER) {
            if (!full.equals(hovered) || now - HOVER[1] > LEFT_MS) {
                hovered = full;
                HOVER[0] = now;
            }
            HOVER[1] = now;
            return offset(now - HOVER[0], travel);
        }
    }
}
