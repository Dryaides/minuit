package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Glide;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.Redraw;

public final class Peek {
    static final float REST = 0.15F;
    static final int IN_MS = 120;
    static final int OUT_MS = 200;
    static final int KEY_HOLD_MS = 700;

    private static BaseComponent source;
    private static Boolean own;
    private static boolean held;
    private static long keyUntil;
    private static PanelComponent drawnBy;
    private static float from;
    private static float to;
    private static long changedAt;

    static PanelComponent drawing;
    static float base = 1F;
    static boolean fading;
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

    static void clear() {
        source = null;
        own = null;
        held = false;
        drawnBy = null;
        from = 0F;
        to = 0F;
        keyUntil = 0L;
    }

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

    static boolean on(PanelComponent panel) {
        return source != null && panel == drawnBy && (own != null ? own : panel.peekOnDrag())
            && HostState.peekOnDrag();
    }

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

    static float rest(float level) {
        return 1F - level * (1F - REST);
    }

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
