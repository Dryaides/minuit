package dev.dryaides.minuit.internal;

/**
 * The time of one toast in the game's stack, read from the stack's own clock (how long the toast has
 * been fully visible). A replaced text starts its time again. Not API.
 */
public final class ToastTimer {

    private long startMs;
    private boolean restart;
    private long leftMs = Long.MAX_VALUE;

    public void restart() {
        this.restart = true;
    }

    public boolean visible(long fullyVisibleForMs, int millis, double multiplier) {
        if (this.restart) {
            this.startMs = fullyVisibleForMs;
            this.restart = false;
            this.leftMs = Long.MAX_VALUE;
        }
        // Once gone it stays gone: the stack's clock may stop or reset while it slides the toast out.
        if (this.leftMs > 0) {
            this.leftMs = Math.max(0, (long) (millis * multiplier) - (fullyVisibleForMs - this.startMs));
        }
        return this.leftMs > 0;
    }

    public long leftMs() {
        return this.leftMs;
    }

    public long age(long fullyVisibleForMs) {
        return Math.max(0, fullyVisibleForMs - this.startMs);
    }
}
