package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;

final class SurfaceLook {
    static final int FONT_H = 8;
    static final int LINE = 10;
    static final int DIM_ALPHA = 0xA0;

    private SurfaceLook() {
    }

    static void backing(Draw d, Theme t, int x, int y, int w, int h) {
        int surface = t.palette().surface();
        if (surface >>> 24 == 0xFF) {
            return;
        }
        int solid = surface | 0xFF000000;
        int corner = Math.max(1, t.frame().corner());
        if (w <= 2 * corner || h <= 2 * corner) {
            return;
        }
        d.fill(x + corner, y + 1, x + w - corner, y + h - 1, solid);
        d.fill(x + 1, y + corner, x + corner, y + h - corner, solid);
        d.fill(x + w - corner, y + corner, x + w - 1, y + h - corner, solid);
    }

    static void floating(Draw d, Theme t, int x, int y, int w, int h) {
        t.frame().popup(d, t.palette(), x, y, w, h);
    }

    static int bestInk(Palette p, int under) {
        return Ink.on(p, under);
    }

    static int textOn(Palette p, int under) {
        return Ink.on(p, under);
    }

    static final class Tween {
        private final int ms;
        private float from;
        private float to;
        private long start;
        private boolean moving;

        Tween(int ms, float value) {
            this.ms = ms;
            from = value;
            to = value;
        }

        float value() {
            if (!moving) {
                return to;
            }
            float t = (BaseComponent.clock().getAsLong() - start) / (float) ms;
            if (t >= 1F || BaseComponent.reducedMotion()) {
                moving = false;
                return to;
            }
            float inv = 1F - Math.max(0F, t);
            return to + (from - to) * inv * inv * inv;
        }

        void go(float target) {
            if (target == to) {
                return;
            }
            from = value();
            to = target;
            if (from == to || BaseComponent.reducedMotion()) {
                moving = false;
                from = to;
                return;
            }
            start = BaseComponent.clock().getAsLong();
            moving = true;
        }

        void snap(float value) {
            from = value;
            to = value;
            moving = false;
        }

        float target() {
            return to;
        }

        boolean moving() {
            value();
            return moving;
        }
    }
}
