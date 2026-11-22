package dev.dryaides.minuit;

import java.util.function.DoubleFunction;

/**
 * A vertical tape, as an altimeter or an airspeed indicator: a scale of ticks and numbers scrolls past a fixed
 * readout in the middle, which shows the current value. Higher values are up.
 *
 * <pre>{@code
 * TapeComponent altitude = add(new TapeComponent(at(new Box("alt", 10, 10, 40, 90)), 200, 20).unit(" m"));
 * altitude.setValue(currentHeight); // each tick
 * }</pre>
 *
 * <p>{@code span} is the value from the bottom edge to the top edge, {@code step} the value between two ticks;
 * every {@link #labelEvery(int)}th tick carries its number. {@link #marker(double)} draws a line at one value (a
 * floor, a limit) when it is in view. The tape sits in the theme's well, the readout on a section; NaN or an
 * infinity shows a dash and an empty scale. It only shows: no focus, no keys.
 */
@Incubating
public class TapeComponent extends BaseComponent {
    private static final int TICK = 2;
    private static final int TICK_LONG = 4;
    private static final int READOUT_H = 11;
    private static final int LABEL_CLEAR = 9;
    private static final int MAX_TICKS = 200;

    private double span;
    private double step;
    private int labelEvery = 2;
    private double value;
    private double marker = Double.NaN;
    private int markerColor;
    private String unit = "";
    private DoubleFunction<String> valueFormat;
    private String readout;

    /** @param span the value from bottom edge to top edge; @param step the value between two ticks */
    @Incubating
    public TapeComponent(Box box, double span, double step) {
        super(box);
        scale(span, step);
    }

    /** Changes the scale while it shows: the value from bottom edge to top edge, and between two ticks. */
    @Incubating
    public TapeComponent scale(double span, double step) {
        this.span = Double.isFinite(span) && span > 0D ? span : 1D;
        this.step = Double.isFinite(step) && step > 0D ? step : this.span / 10D;
        return this;
    }

    /** Every {@code n}th tick carries its number; 2 by default, 0 for no numbers. */
    @Incubating
    public TapeComponent labelEvery(int n) {
        this.labelEvery = Math.max(0, n);
        return this;
    }

    @Incubating
    public TapeComponent unit(String unit) {
        this.unit = unit == null ? "" : unit;
        this.readout = null;
        return this;
    }

    /** Writes the readout in place of the built-in number and unit. */
    @Incubating
    public TapeComponent valueFormat(DoubleFunction<String> format) {
        this.valueFormat = format;
        this.readout = null;
        return this;
    }

    /** A line across the tape at this value, in {@code argb} or the theme's good colour when 0; NaN takes it away. */
    @Incubating
    public TapeComponent marker(double value, int argb) {
        this.marker = value;
        this.markerColor = argb;
        return this;
    }

    @Incubating
    public TapeComponent marker(double value) {
        return marker(value, 0);
    }

    @Incubating
    public void setValue(double value) {
        if (Double.compare(value, this.value) != 0) {
            this.value = value;
            this.readout = null;
        }
    }

    @Incubating
    public double value() {
        return this.value;
    }

    /** The first tick at or above the bottom edge, as a whole count of steps. */
    private long firstTick() {
        return (long) Math.ceil((this.value - this.span / 2D) / this.step - 1e-9D);
    }

    private boolean labelled(long tick) {
        return this.labelEvery > 0 && Math.floorMod(tick, (long) this.labelEvery) == 0L;
    }

    /** Pixels from the middle of the inside, up being negative, for a value. */
    private int offset(double v, int inside) {
        return (int) Math.round((this.value - v) * inside / this.span);
    }

    /** The numbered ticks in view, from the bottom up, readout or not. */
    double[] labelsInView() {
        if (!Double.isFinite(this.value)) {
            return new double[0];
        }
        double[] out = new double[MAX_TICKS];
        int n = 0;
        long top = (long) Math.floor((this.value + this.span / 2D) / this.step + 1e-9D);
        for (long t = firstTick(); t <= top && n < MAX_TICKS; t++) {
            if (labelled(t)) {
                out[n++] = t * this.step;
            }
        }
        return java.util.Arrays.copyOf(out, n);
    }

    private String readout() {
        if (this.readout == null) {
            this.readout = !Double.isFinite(this.value) ? "-"
                    : this.valueFormat != null ? this.valueFormat.apply(this.value) : DataLook.number(this.value) + this.unit;
        }
        return this.readout;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (this.w < 8 || this.h < READOUT_H + 2) {
            return;
        }
        Palette p = theme.palette();
        FrameStyle frame = theme.frame();
        frame.well(d, p, this.x, this.y, this.w, this.h, false);
        int ix = this.x + 1;
        int iy = this.y + 1;
        int iw = this.w - 2;
        int ih = this.h - 2;
        int mid = iy + ih / 2;
        int right = ix + iw;
        int soft = active() ? Ink.soft(p, p.well()) : p.disabledText();
        if (Double.isFinite(this.value)) {
            d.scissor(ix, iy, right, iy + ih);
            long top = (long) Math.floor((this.value + this.span / 2D) / this.step + 1e-9D);
            int drawn = 0;
            for (long t = firstTick(); t <= top && drawn < MAX_TICKS; t++, drawn++) {
                double v = t * this.step;
                int ty = mid + offset(v, ih);
                boolean big = labelled(t);
                d.fill(right - (big ? TICK_LONG : TICK), ty, right, ty + 1, soft);
                if (big && Math.abs(ty - mid) >= LABEL_CLEAR) {
                    String s = DataLook.number(v);
                    d.text(s, right - TICK_LONG - 1 - d.width(s), ty - 4, soft);
                }
            }
            if (Double.isFinite(this.marker) && Math.abs(this.marker - this.value) <= this.span / 2D) {
                int my0 = mid + offset(this.marker, ih);
                int ink = !active() ? p.disabledText() : this.markerColor != 0 ? this.markerColor : p.good();
                d.fill(ix, my0, right, my0 + 1, ink);
            }
            d.endScissor();
        }
        int ry = mid - READOUT_H / 2;
        frame.section(d, p, this.x, ry, this.w, READOUT_H);
        String text = d.ellipsize(readout(), this.w - 4);
        int ink = active() ? Ink.on(p, p.section()) : p.disabledText();
        d.text(text, this.x + 2, ry + 2, ink);
    }
}
