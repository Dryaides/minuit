package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.Redraw;

/**
 * The fade a value widget asks for while the player moves it, so the world behind the screen shows: every widget
 * of the panel but the moved one's row drops to {@link #REST} opacity, then comes back once the drag ends (or
 * {@link #KEY_HOLD_MS} after the last key). One drag at a time across the game, so the state is shared.
 *
 * <p>A widget calls {@link #hold} on its press, {@link #release} on its release and {@link #nudge} on a key that
 * changed its value, with its own choice ({@code null} follows the panel's {@link PanelComponent#peekOnDrag}).
 */
final class Peek {
    /** The opacity of the rest of the panel at the bottom of the fade. */
    static final float REST = 0.15F;
    static final int IN_MS = 120;
    static final int OUT_MS = 200;
    /** How long the fade stays after the last key that changed a value. */
    static final int KEY_HOLD_MS = 700;

    private static BaseComponent source;
    private static Boolean own;
    private static boolean held;
    private static long keyUntil;
    /** The panel that drew the source in its last frame; the fade only ever applies there. */
    private static PanelComponent drawnBy;
    private static float from;
    private static float to;
    private static long changedAt;

    /** The root panel drawing now and the alpha its widgets drew at before the fade, for {@link #lifts}. */
    static PanelComponent drawing;
    static float base = 1F;
    static boolean fading;
    /** True once the panel drawing now has drawn the source this frame. */
    static boolean seen;

    private Peek() {
    }

    static void hold(BaseComponent widget, Boolean choice) {
        take(widget, choice);
        held = true;
        aim(1F);
    }

    static void release(BaseComponent widget) {
        if (widget == source) {
            held = false;
            if (now() >= keyUntil) {
                aim(0F);
            }
        }
    }

    static void nudge(BaseComponent widget, Boolean choice) {
        take(widget, choice);
        keyUntil = now() + KEY_HOLD_MS;
        aim(1F);
    }

    private static void take(BaseComponent widget, Boolean choice) {
        if (widget != source) {
            source = widget;
            drawnBy = null;
            from = 0F;
            to = 0F;
        }
        own = choice;
    }

    /** Forgets the source: its panel no longer draws it (closed screen, removed widget). */
    static void clear() {
        source = null;
        own = null;
        held = false;
        drawnBy = null;
        from = 0F;
        to = 0F;
        keyUntil = 0L;
    }

    /**
     * The end of one of panel's passes; at the end of its frame (the overlay pass), a source it drew before and not
     * in this frame is forgotten.
     */
    static void end(PanelComponent panel, boolean frameEnd) {
        if (frameEnd && panel == drawnBy && !seen) {
            clear();
        }
        drawing = null;
        fading = false;
        base = 1F;
    }

    static BaseComponent source() {
        return source;
    }

    /** True when panel draws the source and the source or panel asked for the fade. */
    static boolean on(PanelComponent panel) {
        return source != null && panel == drawnBy && (own != null ? own : panel.peekOnDrag())
            && HostState.peekOnDrag();
    }

    /** How far the fade has gone for panel, 0 (none) to 1 (the rest at {@link #REST}). */
    static float shown(PanelComponent panel) {
        if (!on(panel)) {
            return 0F;
        }
        long t = now();
        if (!held && to > 0F && keyUntil > 0L && t >= keyUntil) {
            keyUntil = 0L;
            aim(0F);
        }
        if (BaseComponent.reducedMotion()) {
            return to;
        }
        int ms = to > from ? IN_MS : OUT_MS;
        float k = Math.min(1F, Math.max(0F, (t - changedAt) / (float) ms));
        float level = from + (to - from) * Glide.Easing.OUT_CUBIC.apply(k);
        if (k < 1F) {
            Redraw.ask();
        } else if (to == 0F && !held) {
            from = 0F;
        }
        return level;
    }

    /** The opacity of everything but the row at fade level. */
    static float rest(float level) {
        return 1F - level * (1F - REST);
    }

    /** Called by BaseComponent#draw: notes which panel drew the source, true when widget must draw at full opacity. */
    static boolean lifts(BaseComponent widget) {
        if (source == null || drawing == null) {
            return false;
        }
        if (widget == source) {
            drawnBy = drawing;
            seen = true;
        }
        return fading && widget.peekRow(source);
    }

    private static void aim(float target) {
        long t = now();
        float at = to;
        if (!BaseComponent.reducedMotion() && changedAt > 0L) {
            int ms = to > from ? IN_MS : OUT_MS;
            float k = Math.min(1F, Math.max(0F, (t - changedAt) / (float) ms));
            at = from + (to - from) * Glide.Easing.OUT_CUBIC.apply(k);
        }
        from = at;
        to = target;
        changedAt = t;
        Redraw.ask();
    }

    private static long now() {
        return BaseComponent.clock().getAsLong();
    }
}
