package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Glide;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.Slide;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Bounce;
import dev.dryaides.minuit.internal.Redraw;

final class EffectSet {
    private static final int STATES = On.values().length;

    private final Effect[][] declared = new Effect[STATES][];
    private final Runner[][] runners = new Runner[STATES][];
    int lift;
    float tint;
    int grow;
    Effect outline;
    int outlinePx;
    float outlineIn;
    Effect glow;
    int glowPx;
    float glowIn;
    private Insets bleed;
    private Effect[] fired;
    private long firedAt;
    int shakeDx;
    Effect pulse;
    int pulsePx;
    float pulseIn;
    private static final Effect SHAKE_STILL = Effects.outline(1).color(Palette.Role.BAD);
    private Glide transit;
    boolean leaving;
    float alpha = 1F;
    int dx;
    int dy;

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

    boolean leavingOn() {
        return transit != null && leaving && !transit.away();
    }

    boolean transitOn() {
        return transit != null;
    }

    boolean inTransit() {
        return transit != null && (!transit.shown() || transit.moving());
    }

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
        this.bleed = null;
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
        if (this.fired != null) {
            return false;
        }
        for (Effect[] e : declared) {
            if (e != null) {
                return false;
            }
        }
        return true;
    }

    Insets bleed() {
        if (this.bleed == null) {
            int top = 0;
            int left = 0;
            int right = 0;
            int bottom = 0;
            for (int s = 0; s <= STATES; s++) {
                Effect[] list = s < STATES ? declared[s] : this.fired;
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
            this.bleed = new Insets(top, left, right, bottom);
        }
        return this.bleed;
    }

    int bleedTop() {
        return bleed().top();
    }

    int bleedBottom() {
        return bleed().bottom();
    }

    int outward() {
        int rings = Math.max(this.outline == null ? 0 : this.outlinePx, this.glow == null ? 0 : this.glowPx);
        return Math.max(Math.max(this.grow, Math.abs(this.shakeDx)), Math.max(rings, this.pulse == null ? 0 : this.pulsePx));
    }

    boolean step(FrameStyle frame, int held, boolean jump, boolean bouncy, long now) {
        boolean pressed = (held & 1 << On.PRESS.ordinal()) != 0;
        int liftNow = 0;
        int growNow = 0;
        float tintNow = 0F;
        Effect outlineNow = null;
        int outlinePxNow = 0;
        float outlineInNow = 0F;
        Effect glowNow = null;
        int glowPxNow = 0;
        float glowInNow = 0F;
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
                switch (e.kind()) {
                    case LIFT: {
                        boolean on = holds && !(s == On.HOVER.ordinal() && pressed);
                        float v = r.tween(on ? e.amount() : 0F, e, jump, bouncy, now);
                        liftNow = Math.max(liftNow, Math.round(v));
                        moving |= r.moving;
                        break;
                    }
                    case GROW: {
                        float v = r.tween(holds ? e.amount() : 0F, e, jump, bouncy, now);
                        growNow = Math.max(growNow, Math.round(v));
                        moving |= r.moving;
                        break;
                    }
                    case OUTLINE:
                    case GLOW: {
                        float v = r.tween(holds ? 1F : 0F, e, jump, false, now);
                        moving |= r.moving;
                        int px = Math.round(e.amount());
                        if (v > 0F && px > 0) {
                            if (e.kind() == Effect.Kind.OUTLINE && (outlineNow == null || px > outlinePxNow
                                    || px == outlinePxNow && v > outlineInNow)) {
                                outlineNow = e;
                                outlinePxNow = px;
                                outlineInNow = v;
                            } else if (e.kind() == Effect.Kind.GLOW && (glowNow == null || px > glowPxNow
                                    || px == glowPxNow && v > glowInNow)) {
                                glowNow = e;
                                glowPxNow = px;
                                glowInNow = v;
                            }
                        }
                        break;
                    }
                    case TINT: {
                        float f = r.fade(holds, e.ms(), jump, now);
                        if (holds) {
                            tintNow = Math.max(tintNow, e.amount() * e.easing().apply(f));
                            moving |= f < 1F;
                        }
                        break;
                    }
                    default:
                        break;
                }
            }
        }
        lift = liftNow;
        grow = growNow;
        tint = tintNow;
        outline = outlineNow;
        outlinePx = outlinePxNow;
        outlineIn = outlineInNow;
        glow = glowNow;
        glowPx = glowPxNow;
        glowIn = glowInNow;
        if (moving) {
            Redraw.ask();
        }
        return moving;
    }

    void fire(Effect[] effects, long now) {
        int n = 0;
        for (Effect e : effects) {
            if (e != null) {
                n++;
            }
        }
        Effect[] kept = new Effect[n];
        int k = 0;
        for (Effect e : effects) {
            if (e != null) {
                kept[k++] = e;
            }
        }
        this.fired = n == 0 ? null : kept;
        this.firedAt = now;
        this.bleed = null;
    }

    boolean stepFired(FrameStyle frame, boolean still, long now) {
        shakeDx = 0;
        pulse = null;
        if (fired == null) {
            return false;
        }
        long age = Math.max(0L, now - firedAt);
        boolean running = false;
        for (Effect asked : fired) {
            Effect e = frame.effectFor(asked);
            if (e == null || age >= e.ms()) {
                continue;
            }
            running = true;
            float t = age / (float) e.ms();
            int px = Math.round(e.amount());
            switch (e.kind()) {
                case SHAKE:
                    if (still) {
                        if (outline == null || outlinePx <= 1) {
                            outline = SHAKE_STILL;
                            outlinePx = 1;
                            outlineIn = 1F;
                        }
                    } else {
                        int step = Math.min(3, (int) (t * 4F));
                        shakeDx = step == 0 ? px : step == 1 ? -px : step == 2 ? 1 : 0;
                    }
                    break;
                case PULSE:
                    if (!still) {
                        pulse = e;
                        pulsePx = 1 + Math.round((px - 1) * e.easing().apply(t));
                        pulseIn = 1F - t;
                    }
                    break;
                case GLOW: {
                    float in = still ? 1F : 1F - e.easing().apply(t);
                    if (glow == null || px > glowPx || px == glowPx && in > glowIn) {
                        glow = e;
                        glowPx = px;
                        glowIn = in;
                    }
                    break;
                }
                default:
                    break;
            }
        }
        if (!running) {
            fired = null;
            bleed = null;
            return false;
        }
        Redraw.ask();
        return true;
    }

    boolean shows() {
        return lift != 0 || grow != 0 || tint != 0F || outline != null || glow != null || shakeDx != 0 || pulse != null;
    }

    static void drawRings(Draw d, Theme theme, EffectSet s, int x, int y, int w, int h) {
        if (s.glow == null && s.outline == null && s.pulse == null) {
            return;
        }
        FrameStyle frame = theme.frame();
        Palette p = theme.palette();
        if (s.glow != null) {
            int each = Math.round(GLOW_ALPHA * s.glowIn);
            int color = s.glow.color(p);
            for (int k = s.glowPx; k >= 1; k--) {
                frame.ringAround(d, p, x, y, w, h, k, Shapes.alpha(color, each));
            }
        }
        if (s.outline != null) {
            frame.ringAround(d, p, x, y, w, h, s.outlinePx,
                    Shapes.alpha(s.outline.color(p), Math.round(255 * s.outlineIn)));
        }
        if (s.pulse != null) {
            int r = s.pulsePx - 1;
            frame.ringAround(d, p, x - r, y - r, w + 2 * r, h + 2 * r, 1,
                    Shapes.alpha(s.pulse.color(p), Math.round(255 * s.pulseIn)));
        }
    }

    private static final int GLOW_ALPHA = 0x48;

    static final class Runner {
        private float from;
        private float to;
        private long start;
        boolean moving;
        private boolean on;
        private float fade;
        private long lastFrame = -1L;
        private boolean swing;

        float tween(float target, Effect e, boolean jump, boolean bouncy, long now) {
            if (target != to) {
                float was = value(e, jump, now);
                to = target;
                if (was == to || jump || e.ms() == 0) {
                    moving = false;
                    swing = false;
                    from = to;
                } else {
                    from = was;
                    start = now;
                    moving = true;
                    swing = bouncy && to > from;
                }
            }
            return value(e, jump, now);
        }

        private float value(Effect e, boolean jump, long now) {
            if (!moving) {
                return to;
            }
            float t = (now - start) / (float) e.ms();
            if (jump) {
                moving = false;
                return to;
            }
            if (t >= 1F) {
                if (swing && now - start - e.ms() < Bounce.POP_MS) {
                    return to + 1F;
                }
                moving = false;
                return to;
            }
            float inv = 1F - Math.max(0F, t);
            float rest = e.easing() == Glide.Easing.OUT_CUBIC ? inv * inv * inv : 1F - e.easing().apply(Math.max(0F, t));
            return to + (from - to) * rest;
        }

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
