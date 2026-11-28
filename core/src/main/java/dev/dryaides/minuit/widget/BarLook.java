package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;

final class BarLook {

    float lockFrom;
    float lockTo;
    FillPattern lockPattern = FillPattern.HATCH;
    int lockInk;
    int trackColor;
    float trackShade;

    void locked(float from, float to) {
        this.lockFrom = Math.max(0F, Math.min(1F, from));
        this.lockTo = Math.max(0F, Math.min(1F, to));
    }

    void pattern(FillPattern pattern) {
        this.lockPattern = pattern == null ? FillPattern.NONE : pattern;
    }

    void shade(float amount) {
        this.trackShade = Math.max(0F, Math.min(1F, amount));
    }

    Palette palette(Palette p) {
        if (this.trackColor == 0 && !(this.trackShade > 0F)) {
            return p;
        }
        if (p != this.from || this.trackColor != this.fromColor || this.trackShade != this.fromShade) {
            this.from = p;
            this.fromColor = this.trackColor;
            this.fromShade = this.trackShade;
            this.derived = derive(p);
        }
        return this.derived;
    }

    private Palette from;
    private int fromColor;
    private float fromShade;
    private Palette derived;

    private Palette derive(Palette p) {
        if (this.trackColor != 0) {
            return p.with(Palette.Role.TRACK, this.trackColor);
        }
        if (this.trackShade > 0F) {
            int track = p.track();
            int dark = Shapes.mix(track | 0xFF000000, 0xFF000000, this.trackShade) & 0xFFFFFF;
            return p.with(Palette.Role.TRACK, (track & 0xFF000000) | dark);
        }
        return p;
    }

    float reach(float value) {
        return this.lockTo > this.lockFrom && value > this.lockFrom ? this.lockFrom : value;
    }

    void paint(Draw d, Palette p, int bx, int by, int bw, int bh, int part, int parts, int ox, int oy) {
        if (!(this.lockTo > this.lockFrom) || bw <= 2 || bh <= 2) {
            return;
        }
        float from = Math.max(0F, Math.min(1F, this.lockFrom * parts - part));
        float to = Math.max(0F, Math.min(1F, this.lockTo * parts - part));
        int inner = bw - 2;
        int x0 = bx + 1 + Math.round(from * inner);
        int x1 = bx + 1 + Math.round(to * inner);
        if (x1 > x0) {
            this.lockPattern.paintFace(d, bx + 1, by + 1, inner, bh - 2, Math.max(0, Math.min(2, (bh - 2) / 2)),
                    x0, x1, ox + 1, oy + 1, this.lockInk != 0 ? this.lockInk : FillPattern.ink(p));
        }
    }
}
