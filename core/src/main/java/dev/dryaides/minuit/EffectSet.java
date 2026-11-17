package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Redraw;

/** The effects one widget declared, each with its own runner, stepped once a frame by {@link BaseComponent#draw}. */
final class EffectSet {
    private static final int STATES = On.values().length;

    private final Effect[][] declared = new Effect[STATES][];
    private final Runner[][] runners = new Runner[STATES][];
    /** Whole pixels the face is lifted now. */
    int lift;
    /** The strongest tint now, 0 for none. */
    float tint;
    /** The appear or disappear on screen now, or null. */
    private Glide transit;
    /** True while the transit on screen is a disappear. */
    boolean leaving;
    /** The transit's opacity and whole-pixel offset at the last {@link #stepTransit}. */
    float alpha = 1F;
    int dx;
    int dy;

    /** A set with the same declarations and runners of its own: one cell of a grid. */
    EffectSet fresh() {
        EffectSet copy = new EffectSet();
        for (int s = 0; s < STATES; s++) {
            if (declared[s] != null) {
                copy.declared[s] = declared[s];
                copy.runners[s] = new Runner[declared[s].length];
                for (int i = 0; i < declared[s].length; i++) {
                    copy.runners[s][i] = new Runner();
                }
            }
        }
        return copy;
    }

    boolean has(On on) {
        return declared[on.ordinal()] != null;
    }

    /**
     * Starts the appear ({@code in}) or the disappear with its declared effects; one already on screen turns back from
     * where it is. Nothing declared for it ends any transit at once.
     */
    void start(boolean in) {
        Effect[] list = declared[(in ? On.APPEAR : On.DISAPPEAR).ordinal()];
        if (list == null) {
            endTransit();
            return;
        }
        if (transit != null) {
            if (in) {
                transit.show();
            } else {
                transit.hide();
            }
            leaving = !in;
            return;
        }
        int ms = 0;
        Slide side = Slide.DOWN;
        for (Effect e : list) {
            ms = Math.max(ms, e.ms());
            if (e.kind() == Effect.Kind.SLIDE) {
                side = e.side();
            }
        }
        if (ms == 0) {
            endTransit();
            return;
        }
        transit = new Glide(side, ms).easing(list[0].easing());
        if (in) {
            transit.replay();
        } else {
            transit.hide();
        }
        leaving = !in;
    }

    /** True while a disappear still has something to show. */
    boolean leavingOn() {
        return transit != null && leaving && !transit.away();
    }

    boolean transitOn() {
        return transit != null;
    }

    /** True while an appear or a disappear moves or keeps the widget away: it takes no input. */
    boolean inTransit() {
        return transit != null && (!transit.shown() || transit.moving());
    }

    /** Reads the transit for this frame into {@link #alpha}, {@link #dx}, {@link #dy}; ends it once it is over. */
    void stepTransit(boolean jump) {
        Glide g = transit;
        if (jump || !g.moving()) {
            endTransit();
            return;
        }
        float p = g.progress();
        Effect[] list = declared[(g.shown() ? On.APPEAR : On.DISAPPEAR).ordinal()];
        alpha = 1F;
        dx = 0;
        dy = 0;
        if (list != null) {
            for (Effect e : list) {
                if (e.kind() == Effect.Kind.FADE) {
                    alpha = p;
                } else if (e.kind() == Effect.Kind.SLIDE) {
                    float off = e.amount() * (1F - p);
                    dx = Math.round(e.side().dirX() * off);
                    dy = Math.round(e.side().dirY() * off);
                }
            }
        }
    }

    private void endTransit() {
        transit = null;
        leaving = false;
        alpha = 1F;
        dx = 0;
        dy = 0;
    }

    void set(On on, Effect[] effects) {
        int i = on.ordinal();
        int n = 0;
        for (Effect e : effects) {
            if (e != null) {
                n++;
            }
        }
        if (n == 0) {
            declared[i] = null;
            runners[i] = null;
            return;
        }
        Effect[] kept = new Effect[n];
        Runner[] run = new Runner[n];
        int k = 0;
        for (Effect e : effects) {
            if (e != null) {
                kept[k] = e;
                run[k++] = new Runner();
            }
        }
        declared[i] = kept;
        runners[i] = run;
    }

    boolean empty() {
        for (Effect[] e : declared) {
            if (e != null) {
                return false;
            }
        }
        return true;
    }

    Insets bleed() {
        int top = 0;
        int left = 0;
        int right = 0;
        int bottom = 0;
        for (Effect[] list : declared) {
            if (list == null) {
                continue;
            }
            for (Effect e : list) {
                Insets b = e.bleed();
                top = Math.max(top, b.top());
                left = Math.max(left, b.left());
                right = Math.max(right, b.right());
                bottom = Math.max(bottom, b.bottom());
            }
        }
        return new Insets(top, left, right, bottom);
    }

    int bleedTop() {
        int top = 0;
        for (Effect[] list : declared) {
            if (list != null) {
                for (Effect e : list) {
                    top = Math.max(top, e.bleedTop());
                }
            }
        }
        return top;
    }

    int bleedBottom() {
        int bottom = 0;
        for (Effect[] list : declared) {
            if (list != null) {
                for (Effect e : list) {
                    bottom = Math.max(bottom, e.bleedBottom());
                }
            }
        }
        return bottom;
    }

    /**
     * Steps every held-state runner to {@code now}; bit {@link On#ordinal} of {@code held} is set while that state
     * holds. True while one still moves.
     */
    boolean step(FrameStyle frame, int held, boolean jump, long now) {
        boolean pressed = (held & 1 << On.PRESS.ordinal()) != 0;
        int liftNow = 0;
        float tintNow = 0F;
        boolean moving = false;
        for (int s = 0; s < STATES; s++) {
            Effect[] list = declared[s];
            if (list == null || s >= On.APPEAR.ordinal()) {
                continue;
            }
            boolean holds = (held & 1 << s) != 0;
            for (int i = 0; i < list.length; i++) {
                Effect e = frame.effectFor(list[i]);
                if (e == null) {
                    continue;
                }
                Runner r = runners[s][i];
                if (e.kind() == Effect.Kind.LIFT) {
                    boolean on = holds && !(s == On.HOVER.ordinal() && pressed);
                    float v = r.tween(on ? e.amount() : 0F, e, jump, now);
                    liftNow = Math.max(liftNow, Math.round(v));
                    moving |= r.moving;
                } else if (e.kind() == Effect.Kind.TINT) {
                    float f = r.fade(holds, e.ms(), jump, now);
                    if (holds) {
                        tintNow = Math.max(tintNow, e.amount() * e.easing().apply(f));
                        moving |= f < 1F;
                    }
                }
            }
        }
        lift = liftNow;
        tint = tintNow;
        if (moving) {
            Redraw.ask();
        }
        return moving;
    }

    /** One effect's clock: a tween that starts from wherever it is (lift), or a fade in restarted on each start (tint). */
    static final class Runner {
        private float from;
        private float to;
        private long start;
        boolean moving;
        private boolean on;
        private float fade;
        private long lastFrame = -1L;

        float tween(float target, Effect e, boolean jump, long now) {
            if (target != to) {
                float was = value(e, jump, now);
                to = target;
                if (was == to || jump || e.ms() == 0) {
                    moving = false;
                    from = to;
                } else {
                    from = was;
                    start = now;
                    moving = true;
                }
            }
            return value(e, jump, now);
        }

        private float value(Effect e, boolean jump, long now) {
            if (!moving) {
                return to;
            }
            float t = (now - start) / (float) e.ms();
            if (t >= 1F || jump) {
                moving = false;
                return to;
            }
            float inv = 1F - Math.max(0F, t);
            float rest = e.easing() == Glide.Easing.OUT_CUBIC ? inv * inv * inv : 1F - e.easing().apply(Math.max(0F, t));
            return to + (from - to) * rest;
        }

        /** Linear 0 to 1 over {@code ms} on the time between frames, back to 0 on each change: {@link RowLook.HoverFade}. */
        float fade(boolean held, int ms, boolean jump, long now) {
            long elapsed = lastFrame < 0L ? 0L : Math.max(0L, now - lastFrame);
            lastFrame = now;
            if (held != on) {
                on = held;
                fade = 0F;
            }
            fade = jump || ms == 0 ? 1F : Math.min(1F, fade + elapsed / (float) ms);
            return fade;
        }
    }
}
