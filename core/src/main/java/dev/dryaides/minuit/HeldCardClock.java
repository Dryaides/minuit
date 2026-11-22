package dev.dryaides.minuit;

/**
 * When the held item's card shows and how opaque it is: shown when the held item changes (another item, or the
 * same item under another name, the game's own test), whole for the game's 2 seconds, then faded over the
 * toasts' {@link Effect#VISIBLE_MS}; gone at once under reduced motion. The first item seen, and the first after
 * the HUD was not drawn for a while (a world joined, F1), only sets the start: nothing shows on joining.
 */
final class HeldCardClock {

    /** The game's 40 ticks of {@code toolHighlightTimer}. */
    static final long HOLD_MS = 2000L;
    /** Longer than this without a frame, the next item seen is a new start. */
    static final long GAP_MS = 1000L;

    private static final long NEVER = Long.MIN_VALUE;

    private String key;
    private boolean started;
    private long shownAt = NEVER;
    private long lastSeen = NEVER;

    /** The held item's key on this frame; null for an empty hand, which hides the card at once. */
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

    /** True from the frame the card shows until it has faded. */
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

    /** Hides the card now, keeping the item seen: a switch turned off. */
    void hide() {
        this.shownAt = NEVER;
    }
}
