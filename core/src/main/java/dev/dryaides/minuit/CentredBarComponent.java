package dev.dryaides.minuit;

import java.util.function.DoubleUnaryOperator;

/**
 * A bar with zero in the middle that fills up for a positive value and down for a negative one, as a vertical speed
 * indicator or a balance. A box wider than tall lays it on its side: positive fills to the right.
 *
 * <pre>{@code
 * CentredBarComponent climb = add(new CentredBarComponent(at(new Box("vs", 10, 10, 9, 60)), 40)
 *         .warnBelow(-12).marker(-12));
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
    private double marker = Double.NaN;
    private double warnBelow = Double.NEGATIVE_INFINITY;
    private double warnAbove = Double.POSITIVE_INFINITY;
    private int fillColor;
    private DoubleUnaryOperator curve;

    /** @param range the value that fills one half */
    @Incubating
    public CentredBarComponent(Box box, double range) {
        super(box);
        range(range);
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

    /** The fill colour; the theme's accent when 0. */
    @Incubating
    public CentredBarComponent fill(int argb) {
        this.fillColor = argb;
        return this;
    }

    /** A line across the bar at this value, a limit; NaN takes it away. */
    @Incubating
    public CentredBarComponent marker(double value) {
        this.marker = value;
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

    /** Pixels from zero for a value: positive up (or right), negative down (or left). */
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

    /** The fill in pixels from zero, signed as {@link #along}. */
    int filled() {
        return along(this.value);
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (this.w < 3 || this.h < 3) {
            return;
        }
        Palette p = theme.palette();
        theme.frame().well(d, p, this.x, this.y, this.w, this.h, false);
        boolean v = vertical();
        int ix = this.x + 1;
        int iy = this.y + 1;
        int iw = this.w - 2;
        int ih = this.h - 2;
        int zero = v ? iy + ih / 2 : ix + iw / 2;
        int n = filled();
        boolean warn = this.value < this.warnBelow || this.value > this.warnAbove;
        int ink = !active() ? p.disabledText() : warn ? p.warn() : this.fillColor != 0 ? this.fillColor : p.accent();
        if (n != 0) {
            if (v) {
                d.fill(ix, n > 0 ? zero - n : zero + 1, ix + iw, n > 0 ? zero : zero + 1 - n, ink);
            } else {
                d.fill(n > 0 ? zero + 1 : zero + n, iy, n > 0 ? zero + 1 + n : zero, iy + ih, ink);
            }
        }
        int soft = active() ? Ink.soft(p, p.well()) : p.disabledText();
        if (v) {
            d.fill(ix, zero, ix + iw, zero + 1, soft);
        } else {
            d.fill(zero, iy, zero + 1, iy + ih, soft);
        }
        if (Double.isFinite(this.marker)) {
            int m = along(this.marker);
            int mark = active() ? Ink.on(p, p.well()) : p.disabledText();
            if (v) {
                d.fill(ix, zero - m, ix + iw, zero - m + 1, mark);
            } else {
                d.fill(zero + m, iy, zero + m + 1, iy + ih, mark);
            }
        }
    }
}
