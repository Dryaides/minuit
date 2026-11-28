package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.function.DoubleUnaryOperator;

/**
 * A bar with zero in the middle that fills up for a positive value and down for a negative one, as a vertical speed
 * indicator or a balance. A box wider than tall lays it on its side: positive fills to the right.
 *
 * <pre>{@code
 * CentredBarComponent climb = add(new CentredBarComponent(at(new Box("vs", 10, 10, 9, 60)), 40)
 *         .warnBelow(-12).mark(0, -12, Mark.LINE));
 * climb.setValue(verticalSpeed); // each tick
 * }</pre>
 *
 * <p>{@code range} is the value that fills one half. {@link #curve} reshapes the share of a half (a square root lets
 * small values still move the bar). The fill takes the theme's accent, and its warn colour past
 * {@link #warnBelow} or {@link #warnAbove}. NaN shows an empty bar. It only shows: no focus, no keys.
 */
@Incubating
public class CentredBarComponent extends BaseComponent {
    private double range;
    private double value;
    /** Slots for {@link #mark(int, double, Mark)}: 0 to 7. */
    @Incubating
    public static final int MARK_SLOTS = 8;

    private final double[] markValue = new double[MARK_SLOTS];
    private final Mark[] markKind = new Mark[MARK_SLOTS];
    private final int[] markColor = new int[MARK_SLOTS];
    private double warnBelow = Double.NEGATIVE_INFINITY;
    private double warnAbove = Double.POSITIVE_INFINITY;
    private int fillColor;
    private DoubleUnaryOperator curve;
    private boolean bare;

    /** @param range the value that fills one half */
    @Incubating
    public CentredBarComponent(Box box, double range) {
        super(box);
        range(range);
        java.util.Arrays.fill(this.markValue, Double.NaN);
    }

    /** Changes the value that fills one half, while it shows. */
    @Incubating
    public CentredBarComponent range(double range) {
        this.range = Double.isFinite(range) && range > 0D ? Math.abs(range) : 1D;
        return this;
    }

    /** Maps the share of a half, 0 to 1, to the share drawn; {@code Math::sqrt} for a slow start. Null for straight. */
    @Incubating
    public CentredBarComponent curve(DoubleUnaryOperator curve) {
        this.curve = curve;
        return this;
    }

    /** The fill turns to the theme's warn colour under this value. */
    @Incubating
    public CentredBarComponent warnBelow(double value) {
        this.warnBelow = Double.isNaN(value) ? Double.NEGATIVE_INFINITY : value;
        return this;
    }

    /** The fill turns to the theme's warn colour over this value. */
    @Incubating
    public CentredBarComponent warnAbove(double value) {
        this.warnAbove = Double.isNaN(value) ? Double.POSITIVE_INFINITY : value;
        return this;
    }

    /** Drops the well and the frame; the zero line turns white, and every part gets the palette's shadow. */
    @Incubating
    public CentredBarComponent bare(boolean bare) {
        this.bare = bare;
        return this;
    }

    /** The fill colour; the theme's accent when 0. */
    @Incubating
    public CentredBarComponent fill(int argb) {
        this.fillColor = argb;
        return this;
    }

    /**
     * Puts a mark at a value, in the kind's theme colour; NaN takes it away, and a value past the range hides it. {@code slot} is 0 to 7, so a frame that
     * moves a mark allocates nothing. A {@link Mark#LINE} crosses the bar; a {@link Mark#BUG} is a caret on its edges.
     */
    @Incubating
    public CentredBarComponent mark(int slot, double value, Mark kind) {
        return mark(slot, value, kind, 0);
    }

    /** {@link #mark(int, double, Mark)} in a colour of your own; 0 takes the theme's. */
    @Incubating
    public CentredBarComponent mark(int slot, double value, Mark kind, int argb) {
        if (slot < 0 || slot >= MARK_SLOTS) {
            throw new IllegalArgumentException("mark slot " + slot + " is outside 0.." + (MARK_SLOTS - 1));
        }
        this.markValue[slot] = value;
        this.markKind[slot] = kind == null ? Mark.LINE : kind;
        this.markColor[slot] = argb;
        return this;
    }

    @Incubating
    public void setValue(double value) {
        this.value = value;
    }

    @Incubating
    public double value() {
        return this.value;
    }

    private boolean vertical() {
        return this.h >= this.w;
    }

    private int half() {
        return ((vertical() ? this.h : this.w) - 2) / 2;
    }

    private int along(double v) {
        if (!Double.isFinite(v) || v == 0D) {
            return 0;
        }
        double share = Math.min(1D, Math.abs(v) / this.range);
        if (this.curve != null) {
            share = Math.max(0D, Math.min(1D, this.curve.applyAsDouble(share)));
        }
        return (int) Math.copySign(Math.round(share * half()), v);
    }

    int filled() {
        return along(this.value);
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (this.w < 3 || this.h < 3) {
            return;
        }
        Palette p = theme.palette();
        if (!this.bare) {
            theme.frame().well(d, p, this.x, this.y, this.w, this.h, false);
        }
        boolean v = vertical();
        int ix = this.x + 1;
        int iy = this.y + 1;
        int iw = this.w - 2;
        int ih = this.h - 2;
        int zero = v ? iy + ih / 2 : ix + iw / 2;
        int n = filled();
        boolean warn = this.value < this.warnBelow || this.value > this.warnAbove;
        d.scissor(ix, iy, ix + iw, iy + ih);
        int ink = !active() ? p.disabledText() : warn ? p.warn() : this.fillColor != 0 ? this.fillColor : p.accent();
        if (n != 0) {
            if (v) {
                rect(d, p, ix, n > 0 ? zero - n : zero + 1, ix + iw, n > 0 ? zero : zero + 1 - n, ink);
            } else {
                rect(d, p, n > 0 ? zero + 1 : zero + n, iy, n > 0 ? zero + 1 + n : zero, iy + ih, ink);
            }
        }
        int soft = !active() ? p.disabledText() : this.bare ? Ink.bare(d, p, true) : Ink.soft(p, p.well());
        if (v) {
            rect(d, p, ix, zero, ix + iw, zero + 1, soft);
        } else {
            rect(d, p, zero, iy, zero + 1, iy + ih, soft);
        }
        for (int i = 0; i < MARK_SLOTS; i++) {
            double mv = this.markValue[i];
            if (!Double.isFinite(mv) || Math.abs(mv) > this.range || this.markKind[i] == null) {
                continue;
            }
            int m = along(this.markValue[i]);
            boolean line = this.markKind[i] == Mark.LINE;
            int own = this.markColor[i];
            int mark = !active() ? p.disabledText() : own != 0 ? own : line ? p.warn() : p.accent();
            if (v) {
                int at = zero - m;
                if (line) {
                    rect(d, p, ix, at, ix + iw, at + 1, mark);
                } else {
                    caret(d, p, ix, at, 1, 0, mark);
                    caret(d, p, ix + iw - 1, at, -1, 0, mark);
                }
            } else {
                int at = zero + m;
                if (line) {
                    rect(d, p, at, iy, at + 1, iy + ih, mark);
                } else {
                    caret(d, p, at, iy, 0, 1, mark);
                    caret(d, p, at, iy + ih - 1, 0, -1, mark);
                }
            }
        }
        d.endScissor();
    }

    private void rect(Draw d, Palette p, int x0, int y0, int x1, int y1, int ink) {
        int shadow = this.bare ? Ink.bareShadow(d, p) : 0;
        if (shadow != 0) {
            d.fill(x0 + 1, y0 + 1, x1 + 1, y1 + 1, shadow);
        }
        d.fill(x0, y0, x1, y1, ink);
    }

    private void caret(Draw d, Palette p, int x, int y, int dx, int dy, int ink) {
        for (int k = 0; k < 3; k++) {
            int cx = x + dx * k;
            int cy = y + dy * k;
            int half = 2 - k;
            if (dx != 0) {
                rect(d, p, cx, cy - half, cx + 1, cy + half + 1, ink);
            } else {
                rect(d, p, cx - half, cy, cx + half + 1, cy + 1, ink);
            }
        }
    }
}
