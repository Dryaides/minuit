package dev.dryaides.minuit.widget;

final class HeldCardClock {

    /** The game's 40 ticks of {@code toolHighlightTimer}. */
    static final long HOLD_MS = 2000L;
    static final long GAP_MS = 1000L;

    private static final long NEVER = Long.MIN_VALUE;

    private String key;
    private boolean started;
    private long shownAt = NEVER;
    private long lastSeen = NEVER;

    void offer(String held, long now) {
        if (this.lastSeen != NEVER && now - this.lastSeen > GAP_MS) {
            this.started = false;
        }
        this.lastSeen = now;
        if (held == null) {
            this.key = null;
            this.shownAt = NEVER;
            this.started = true;
            return;
        }
        if (!this.started) {
            this.started = true;
            this.key = held;
            return;
        }
        if (!held.equals(this.key)) {
            this.key = held;
            this.shownAt = now;
        }
    }

    boolean alive(long now, boolean reducedMotion) {
        return alpha(now, reducedMotion) > 0F;
    }

    float alpha(long now, boolean reducedMotion) {
        if (this.shownAt == NEVER || now < this.shownAt) {
            return 0F;
        }
        long t = now - this.shownAt;
        if (t < HOLD_MS) {
            return 1F;
        }
        if (reducedMotion) {
            return 0F;
        }
        long left = HOLD_MS + Effect.VISIBLE_MS - t;
        return left <= 0 ? 0F : ToastArt.leaveAlpha(left);
    }

    void hide() {
        this.shownAt = NEVER;
    }
}
