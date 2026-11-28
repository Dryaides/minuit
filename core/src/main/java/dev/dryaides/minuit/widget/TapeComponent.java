package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.Arrays;
import java.util.function.DoubleFunction;

/**
 * A tape, as an altimeter, an airspeed indicator or a heading strip: a scale of ticks and numbers scrolls past a
 * fixed readout in the middle, which shows the current value. A box taller than wide gives a vertical tape with
 * higher values up; a box wider than tall lies it on its side, higher values to the right.
 *
 * <pre>{@code
 * TapeComponent altitude = add(new TapeComponent(at(new Box("alt", 10, 10, 40, 90)), 200, 20).unit(" m"));
 * altitude.setValue(currentHeight); // each tick
 *
 * TapeComponent speed = new TapeComponent(new Box("spd", 0, 0, 34, 90), 80, 10)
 *         .minorEvery(2).scaleSide(SurfaceSide.LEFT).readout(TapeComponent.Readout.BOX)
 *         .unit("m/s").unitBelow(true).bare(true);
 * speed.mark(0, cruise, Mark.BUG);
 * speed.mark(1, neverExceed, Mark.LINE);
 * TapeComponent heading = new TapeComponent(new Box("hdg", 0, 0, 160, 18), 90, 5).wrap(360).labelEvery(6);
 * }</pre>
 *
 * <p>{@code span} is the value across the whole scale, {@code step} the value between two ticks; every
 * {@link #labelEvery(int)}th tick carries its number. {@link #mark(int, double, Mark)} puts a limit line or a bug
 * at a value when it is in view. The tape sits in the theme's well and the readout on a section, unless
 * {@link #bare(boolean)} leaves only ticks and text: white with a shadow over the world, in the panel's text colours
 * on a panel. NaN or an infinity shows a
 * dash and an empty scale. It only shows: no focus, no keys.
 */
@Incubating
public class TapeComponent extends BaseComponent {
    /** How the current value is shown in the middle of the scale. */
    @Incubating
    public enum Readout {
        /** A section strip across the whole tape. */
        BAND,
        /** A section box sized to its text, with a notch pointing at the scale. */
        BOX
    }

    /** Slots for {@link #mark(int, double, Mark)}: 0 to 7. */
    @Incubating
    public static final int MARK_SLOTS = 8;

    private static final int TICK = 2;
    private static final int TICK_STEP = 3;
    private static final int TICK_LONG = 4;
    private static final int LINE_H = 9;
    private static final int LABEL_H = 8;
    private static final int PAD = 2;
    private static final int NOTCH = 5;
    private static final int MAX_TICKS = 200;

    private double span;
    private double step;
    private int labelEvery = 2;
    private int minorEvery = 1;
    private double value;
    private final double[] markValue = new double[MARK_SLOTS];
    private final Mark[] markKind = new Mark[MARK_SLOTS];
    private final int[] markColor = new int[MARK_SLOTS];
    private String unit = "";
    private DoubleFunction<String> valueFormat;
    private DoubleFunction<String> labelFormat = DataLook::number;
    private Readout readoutStyle = Readout.BAND;
    private int readoutScale = 1;
    private boolean unitBelow;
    private SurfaceSide scaleSide = SurfaceSide.RIGHT;
    private boolean inverted;
    private boolean bare;
    private double wrap;
    private String readout;
    private String readoutUnit = "";
    private int boxLen = -1;
    private int boxW;
    private int boxFont;
    private final Ticks ticks = new Ticks();

    /** @param span the value from one edge of the scale to the other; @param step the value between two ticks */
    @Incubating
    public TapeComponent(Box box, double span, double step) {
        super(box);
        Arrays.fill(this.markValue, Double.NaN);
        scale(span, step);
    }

    /** Changes the scale while it shows: the value across it, and between two ticks. */
    @Incubating
    public TapeComponent scale(double span, double step) {
        this.span = Double.isFinite(span) && span > 0D ? span : 1D;
        this.step = Double.isFinite(step) && step > 0D ? step : this.span / 10D;
        this.ticks.clear();
        return this;
    }

    /** Every {@code n}th tick carries its number; 2 by default, 0 for no numbers. */
    @Incubating
    public TapeComponent labelEvery(int n) {
        this.labelEvery = Math.max(0, n);
        return this;
    }

    /** Splits each step into {@code n} parts with a shorter tick between; 1 by default, which draws none. */
    @Incubating
    public TapeComponent minorEvery(int n) {
        this.minorEvery = Math.max(1, n);
        this.ticks.clear();
        return this;
    }

    @Incubating
    public TapeComponent unit(String unit) {
        this.unit = unit == null ? "" : unit;
        this.readout = null;
        this.boxLen = -1;
        return this;
    }

    /** Writes the readout in place of the built-in number. */
    @Incubating
    public TapeComponent valueFormat(DoubleFunction<String> format) {
        this.valueFormat = format;
        this.readout = null;
        this.boxLen = -1;
        return this;
    }

    /** Writes the numbers on the scale; {@link DataLook#number} by default. */
    @Incubating
    public TapeComponent labelFormat(DoubleFunction<String> format) {
        this.labelFormat = format == null ? DataLook::number : format;
        this.ticks.clear();
        return this;
    }

    /** {@link Readout#BAND} by default. */
    @Incubating
    public TapeComponent readout(Readout style) {
        this.readoutStyle = style == null ? Readout.BAND : style;
        return this;
    }

    /** 1 or 2: the readout's text drawn at a whole multiple of the font, never resampled. */
    @Incubating
    public TapeComponent readoutScale(int scale) {
        this.readoutScale = scale >= 2 ? 2 : 1;
        this.boxLen = -1;
        return this;
    }

    /** Puts the unit on a second line in the readout, in the soft text colour. */
    @Incubating
    public TapeComponent unitBelow(boolean below) {
        this.unitBelow = below;
        this.readout = null;
        this.boxLen = -1;
        return this;
    }

    /**
     * The edge the ticks stand on, the numbers on its inner side; RIGHT by default. LEFT mirrors a vertical tape.
     * On a tape lying on its side the default edge is the bottom; LEFT and RIGHT mean TOP and BOTTOM there.
     */
    @Incubating
    public TapeComponent scaleSide(SurfaceSide side) {
        this.scaleSide = side == null ? SurfaceSide.RIGHT : side;
        return this;
    }

    /** Higher values down (or to the left on a tape lying on its side), as a depth gauge. */
    @Incubating
    public TapeComponent inverted(boolean inverted) {
        this.inverted = inverted;
        return this;
    }

    /**
     * Drops the well, the readout fill and the frame; ticks and text are white with the palette's shadow over the
     * world, in the panel's text colours on a panel.
     */
    @Incubating
    public TapeComponent bare(boolean bare) {
        this.bare = bare;
        return this;
    }

    /** The value after which the scale starts over, 360 for a heading; 0 (the default) for none. */
    @Incubating
    public TapeComponent wrap(double period) {
        this.wrap = Double.isFinite(period) && period > 0D ? period : 0D;
        this.readout = null;
        this.ticks.clear();
        return this;
    }

    /**
     * Puts a mark at a value, in the kind's theme colour; NaN takes it away. {@code slot} is 0 to 7, so a frame
     * that moves a mark allocates nothing.
     */
    @Incubating
    public TapeComponent mark(int slot, double value, Mark kind) {
        return mark(slot, value, kind, 0);
    }

    /** The same in {@code argb}; 0 takes the theme's colour. */
    @Incubating
    public TapeComponent mark(int slot, double value, Mark kind, int argb) {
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
        if (Double.compare(value, this.value) != 0) {
            this.value = value;
            this.readout = null;
        }
    }

    @Incubating
    public double value() {
        return this.value;
    }

    private double unitStep() {
        return this.step / this.minorEvery;
    }

    private boolean horizontal() {
        return this.w > this.h;
    }

    private boolean scaleAtEnd() {
        return this.scaleSide == SurfaceSide.RIGHT || this.scaleSide == SurfaceSide.BOTTOM;
    }

    private int along(double delta, int length) {
        boolean flip = horizontal() == this.inverted;
        return (int) Math.round((flip ? -delta : delta) * length / this.span);
    }

    double[] labelsInView() {
        if (!Double.isFinite(this.value)) {
            return new double[0];
        }
        double[] out = new double[MAX_TICKS];
        int n = 0;
        double u = unitStep();
        long top = Ticks.last(this.value + this.span / 2D, u);
        long first = Ticks.first(this.value - this.span / 2D, u);
        if ((double) top - first > MAX_TICKS) {
            return new double[0];
        }
        for (long t = first; t <= top && n < MAX_TICKS; t++) {
            if (labelled(t)) {
                out[n++] = t * u;
            }
        }
        return Arrays.copyOf(out, n);
    }

    private boolean stepTick(long unit) {
        return Ticks.every(unit, this.minorEvery);
    }

    private boolean labelled(long unit) {
        return stepTick(unit) && Ticks.every(Math.floorDiv(unit, (long) this.minorEvery), this.labelEvery);
    }

    private String readout() {
        if (this.readout == null) {
            double shown = Ticks.wrapped(this.value, this.wrap);
            if (this.valueFormat == null && Double.isFinite(shown)) {
                // Round to what DataLook.number shows before the last wrap, so 359.7 reads 0 and not 360.
                double q = Math.abs(shown) >= 100D ? 1D : 10D;
                shown = Ticks.wrapped(Math.round(shown * q) / q, this.wrap);
            }
            String number = !Double.isFinite(this.value) ? "-"
                    : this.valueFormat != null ? this.valueFormat.apply(shown) : DataLook.number(shown);
            boolean below = this.unitBelow && !this.unit.trim().isEmpty();
            this.readoutUnit = below ? this.unit.trim() : "";
            this.readout = below || this.valueFormat != null || !Double.isFinite(this.value) ? number : number + this.unit;
        }
        return this.readout;
    }

    private void bar(Draw d, Palette p, int a0, int c0, int a1, int c1, int color) {
        boolean h = horizontal();
        int shadow = this.bare ? Ink.bareShadow(d, p) : 0;
        if (shadow != 0) {
            if (h) {
                d.fill(a0 + 1, c0 + 1, a1 + 1, c1 + 1, shadow);
            } else {
                d.fill(c0 + 1, a0 + 1, c1 + 1, a1 + 1, shadow);
            }
        }
        if (h) {
            d.fill(a0, c0, a1, c1, color);
        } else {
            d.fill(c0, a0, c1, a1, color);
        }
    }

    private void text(Draw d, Palette p, String s, int x, int y, int ink) {
        int shadow = this.bare ? Ink.bareShadow(d, p) : 0;
        if (shadow != 0) {
            d.text(s, x + 1, y + 1, shadow);
        }
        d.text(s, x, y, ink);
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        boolean horiz = horizontal();
        int alongLen = horiz ? this.w : this.h;
        int crossLen = horiz ? this.h : this.w;
        if (crossLen < 8 || alongLen < 13) {
            return;
        }
        Palette p = theme.palette();
        FrameStyle frame = theme.frame();
        if (!this.bare) {
            frame.well(d, p, this.x, this.y, this.w, this.h, false);
        }
        int inset = this.bare ? 0 : 1;
        int ix = this.x + inset;
        int iy = this.y + inset;
        int iw = this.w - 2 * inset;
        int ih = this.h - 2 * inset;
        int aStart = horiz ? ix : iy;
        int aLen = horiz ? iw : ih;
        int cStart = horiz ? iy : ix;
        int cEnd = cStart + (horiz ? ih : iw);
        int mid = aStart + aLen / 2;
        boolean atEnd = scaleAtEnd();
        boolean on = active();
        int soft = this.bare ? Ink.bare(d, p, on) : on ? Ink.soft(p, p.well()) : p.disabledText();

        String rd = readout();
        int sc = this.readoutScale;
        int lines = this.readoutUnit.isEmpty() ? 1 : 2;
        int textW = Math.max(d.width(rd), this.readoutUnit.isEmpty() ? 0 : d.width(this.readoutUnit)) * sc;
        int boxH = lines * LINE_H * sc + PAD;
        boolean box = this.readoutStyle == Readout.BOX;
        int boxW = heldWidth(textW + 2 * PAD, rd.length(), horiz ? aLen : crossLen - NOTCH - 1);
        int readA = horiz ? (box ? boxW : textW + 2 * PAD) : boxH;
        int clear = horiz ? readA / 2 + 1 : readA / 2 + 4;

        if (Double.isFinite(this.value)) {
            d.scissor(ix, iy, ix + iw, iy + ih);
            double u = unitStep();
            long top = Ticks.last(this.value + this.span / 2D, u);
            long first = Ticks.first(this.value - this.span / 2D, u);
            if ((double) top - first > MAX_TICKS) {
                first = top + 1;
            }
            for (long t = first; t <= top; t++) {
                int pos = mid + along(t * u - this.value, aLen);
                boolean big = labelled(t);
                int len = big ? TICK_LONG : this.minorEvery > 1 && stepTick(t) ? TICK_STEP : TICK;
                int c0 = atEnd ? cEnd - len : cStart;
                bar(d, p, pos, c0, pos + 1, c0 + len, soft);
                if (big) {
                    String s = this.ticks.label(t, Ticks.wrapped(t * u, this.wrap), this.labelFormat);
                    int sw = d.width(s);
                    if (horiz) {
                        if (Math.abs(pos - mid) >= clear + sw / 2) {
                            int ly = atEnd ? cEnd - TICK_LONG - 1 - LABEL_H : cStart + TICK_LONG + 1;
                            text(d, p, s, pos - sw / 2, ly, soft);
                        }
                    } else if (Math.abs(pos - mid) >= clear) {
                        int lx = atEnd ? cEnd - TICK_LONG - 1 - sw : cStart + TICK_LONG + 1;
                        text(d, p, s, lx, pos - 4, soft);
                    }
                }
            }
            for (int i = 0; i < MARK_SLOTS; i++) {
                if (Double.isNaN(this.markValue[i]) || this.markKind[i] == null) {
                    continue;
                }
                double delta = Ticks.delta(this.markValue[i], this.value, this.wrap);
                if (Math.abs(delta) <= this.span / 2D) {
                    drawMark(d, p, i, mid + along(delta, aLen), cStart, cEnd, atEnd, on);
                }
            }
            d.endScissor();
        }
        drawReadout(d, p, frame, rd, textW, boxW, boxH, mid, horiz, atEnd, on);
    }

    private void drawMark(Draw d, Palette p, int i, int pos, int cStart, int cEnd, boolean atEnd, boolean on) {
        boolean line = this.markKind[i] == Mark.LINE;
        int own = this.markColor[i];
        int ink = !on ? p.disabledText() : own != 0 ? own : line ? p.warn() : p.accent();
        if (line) {
            bar(d, p, pos, cStart, pos + 1, cEnd, ink);
            return;
        }
        for (int k = 0; k < 3; k++) {
            int c0 = atEnd ? cEnd - TICK_LONG - 1 - k : cStart + TICK_LONG + 1 + k;
            bar(d, p, pos - 2 + k, c0, pos + 3 - k, c0 + 1, ink);
        }
    }

    private int heldWidth(int needed, int len, int room) {
        int font = TextMeasure.fontGeneration();
        if (len != this.boxLen || font != this.boxFont) {
            this.boxLen = len;
            this.boxFont = font;
            this.boxW = needed;
        } else if (needed > this.boxW) {
            this.boxW = needed;
        }
        return Math.max(PAD * 2, Math.min(this.boxW, room));
    }

    private void drawReadout(Draw d, Palette p, FrameStyle frame, String rd, int textW, int boxW, int boxH, int mid,
                             boolean horiz, boolean atEnd, boolean on) {
        boolean box = this.readoutStyle == Readout.BOX;
        int sc = this.readoutScale;
        int face = p.section();
        int ink = this.bare ? Ink.bare(d, p, on) : on ? Ink.on(p, face) : p.disabledText();
        int unitInk = this.bare ? Ink.bare(d, p, on) : on ? Ink.soft(p, face) : p.disabledText();
        int rx;
        int ry;
        int rw;
        int rh;
        if (horiz) {
            rw = box ? boxW : textW + 2 * PAD;
            rh = box ? boxH : this.h;
            rx = mid - rw / 2;
            ry = box ? (atEnd ? this.y : this.y + this.h - boxH) : this.y;
        } else {
            rw = box ? boxW : this.w;
            rh = boxH;
            rx = box ? (atEnd ? this.x : this.x + this.w - boxW) : this.x;
            ry = mid - boxH / 2;
        }
        if (!this.bare) {
            frame.section(d, p, rx, ry, rw, rh);
            if (box) {
                notch(d, horiz, atEnd, rx, ry, rw, rh, mid, face);
            }
        }
        int block = (this.readoutUnit.isEmpty() ? 1 : 2) * LINE_H * sc;
        int ty = ry + (rh - block) / 2;
        drawLine(d, p, rd, rx + PAD, ty, sc, ink);
        if (!this.readoutUnit.isEmpty()) {
            drawLine(d, p, this.readoutUnit, rx + PAD, ty + LINE_H * sc, sc, unitInk);
        }
    }

    private void drawLine(Draw d, Palette p, String s, int x, int y, int sc, int ink) {
        if (sc == 1) {
            text(d, p, s, x, y + 1, ink);
            return;
        }
        d.push(x, y, sc);
        text(d, p, s, 0, 1, ink);
        d.pop();
    }

    private void notch(Draw d, boolean horiz, boolean atEnd, int rx, int ry, int rw, int rh, int mid, int face) {
        for (int k = 0; k < NOTCH; k++) {
            int half = NOTCH - 1 - k;
            if (horiz) {
                int y0 = atEnd ? ry + rh + k : ry - 1 - k;
                d.fill(mid - half, y0, mid + half + 1, y0 + 1, face);
            } else {
                int x0 = atEnd ? rx + rw + k : rx - 1 - k;
                d.fill(x0, mid - half, x0 + 1, mid + half + 1, face);
            }
        }
    }
}
