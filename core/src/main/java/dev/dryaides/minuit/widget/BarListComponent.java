package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.FrameStyles;
import dev.dryaides.minuit.theme.OrbitFrame;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.function.DoubleFunction;

/**
 * Rows of {@code label | bar | value}: thin bars under a label column sized to the widest label, the value right
 * aligned. For fuel and power on a machine screen, a boat's tanks, throttle and fuel in a cockpit.
 *
 * <pre>{@code
 * BarListComponent tanks = new BarListComponent(new Box("tanks", 0, 0, 96, 40))
 *         .row("THR").row("FUEL", HudBar.Tone.GOOD).warnBelow(1, 0.15)
 *         .valueFormat(1, f -> Math.round(f * 100) + "%");
 * tanks.set(0, throttle).set(1, fuel); // fractions 0 to 1, each frame
 * }</pre>
 *
 * <p>The row options ({@link #warnBelow}, {@link #valueFormat}, {@link #segments}) apply to the row given. A fill
 * takes its row's {@link HudBar.Tone}, and the warn colour under its {@link #warnBelow} fraction. Rows share the
 * height of the box; a row is never lower than 10 px. The list is bare by default: over the world (a HUD part) text
 * and bars are white with the palette's shadow, on a panel they take the panel's text colours. {@code bare(false)}
 * sets it in a sunken well. It only shows: no focus, no keys.
 *
 * <p>{@link #vertical(boolean)} turns the whole list to bars that stand side by side: the fill grows from the bottom,
 * the value sits above each bar and the label under it, and {@link #barHeight} then is the bar width. {@link #range}
 * adds a small min and max caption at the two ends of a row's track, in the soft text colour: under the bar's ends
 * when horizontal, right of the bar's bottom and top when vertical (leave the column room for them).
 */
@Incubating
public class BarListComponent extends BaseComponent {
    private static final int LINE_H = 9;
    private static final int MIN_ROW = 10;
    private static final int GAP = 4;

    private static final class Row {
        final String label;
        final HudBar.Tone tone;
        double value;
        double warnBelow = Double.NEGATIVE_INFINITY;
        DoubleFunction<String> format;
        int segments = 1;
        String shown = "";
        double shownFor = Double.NaN;
        int shownW;
        int shownGen = -1;
        int labelW;
        int labelGen = -1;
        String minText;
        String maxText;
        int minW;
        int maxW;
        int capGen = -1;

        Row(String label, HudBar.Tone tone) {
            this.label = label == null ? "" : label;
            this.tone = tone == null ? HudBar.Tone.ACCENT : tone;
        }
    }

    private final ArrayList<Row> rows = new ArrayList<>();
    private int barHeight = 2;
    private boolean bare = true;
    private boolean vertical;

    @Incubating
    public BarListComponent(Box box) {
        super(box);
    }

    /** Adds a row with the accent tone. */
    @Incubating
    public BarListComponent row(String label) {
        return row(label, HudBar.Tone.ACCENT);
    }

    @Incubating
    public BarListComponent row(String label, HudBar.Tone tone) {
        this.rows.add(new Row(label, tone));
        return this;
    }

    /** The bar height in pixels, 1 to 4; 2 by default. */
    @Incubating
    public BarListComponent barHeight(int px) {
        this.barHeight = Math.max(1, Math.min(4, px));
        return this;
    }

    /** The row's fill turns to the warn colour under this fraction. */
    @Incubating
    public BarListComponent warnBelow(int row, double fraction) {
        Row r = rowAt(row);
        if (r != null) {
            r.warnBelow = Double.isNaN(fraction) ? Double.NEGATIVE_INFINITY : fraction;
        }
        return this;
    }

    /** Shows the row's fraction as text right of its bar; null shows no value, as by default. */
    @Incubating
    public BarListComponent valueFormat(int row, DoubleFunction<String> format) {
        Row r = rowAt(row);
        if (r != null) {
            r.format = format;
            r.shownFor = Double.NaN;
            r.shownGen = -1;
        }
        return this;
    }

    /** Cuts the row's bar into {@code count} segments with a 1 px gap, as {@link ProgressComponent#segments}. */
    @Incubating
    public BarListComponent segments(int row, int count) {
        Row r = rowAt(row);
        if (r != null) {
            r.segments = Math.max(1, count);
        }
        return this;
    }

    /** True by default: no well, text and bars white with the palette's shadow over the world, in the panel's text colours on a panel; false sets the list in a sunken well. */
    @Incubating
    public BarListComponent bare(boolean bare) {
        this.bare = bare;
        return this;
    }

    /** Stands the bars side by side, filling from the bottom; value above, label under. Horizontal by default. */
    @Incubating
    public BarListComponent vertical(boolean vertical) {
        this.vertical = vertical;
        return this;
    }

    /** Captions the row's track: {@code min} at its low end, {@code max} at its high end. Null for both turns it off. */
    @Incubating
    public BarListComponent captions(int row, String min, String max) {
        Row r = rowAt(row);
        if (r != null) {
            r.minText = min == null || min.isEmpty() ? null : min;
            r.maxText = max == null || max.isEmpty() ? null : max;
            r.capGen = -1;
        }
        return this;
    }

    /** Sets a row's fraction, 0 to 1; NaN shows an empty bar. */
    @Incubating
    public BarListComponent set(int row, double fraction) {
        Row r = rowAt(row);
        if (r != null) {
            r.value = fraction;
        }
        return this;
    }

    @Incubating
    public int rowCount() {
        return this.rows.size();
    }

    private Row rowAt(int row) {
        return row >= 0 && row < this.rows.size() ? this.rows.get(row) : null;
    }

    int filled(int row, int barW) {
        Row r = rowAt(row);
        return r == null ? 0 : filled(r, barW);
    }

    int fillTop(int row, int top, int len) {
        return top + len - filled(row, len);
    }

    private static int cells(Row r, int len) {
        return Math.min(r.segments, (len + 1) / 2);
    }

    private static int filled(Row r, int barW) {
        return filled(r, barW, false);
    }

    private static int filled(Row r, int barW, boolean fromEnd) {
        double v = Double.isNaN(r.value) ? 0D : Math.max(0D, Math.min(1D, r.value));
        int cells = cells(r, barW);
        if (cells <= 1) {
            return (int) Math.round(v * barW);
        }
        int total = 0;
        double lit = v * cells;
        for (int i = 0; i < cells; i++) {
            double local = Math.max(0D, Math.min(1D, lit - i));
            total += (int) Math.round(local * ProgressComponent.segmentW(barW, cells, 1, fromEnd ? cells - 1 - i : i));
        }
        return total;
    }

    private void measure(Draw d, Row r) {
        int gen = TextMeasure.fontGeneration();
        if (r.labelGen != gen) {
            r.labelW = d.width(r.label);
            r.labelGen = gen;
        }
        if (r.capGen != gen) {
            r.minW = r.minText == null ? 0 : d.width(r.minText);
            r.maxW = r.maxText == null ? 0 : d.width(r.maxText);
            r.capGen = gen;
        }
        if (r.format == null) {
            r.shownW = 0;
            return;
        }
        double v = Double.isNaN(r.value) ? 0D : Math.max(0D, Math.min(1D, r.value));
        if (r.shownGen != gen || Double.compare(r.shownFor, v) != 0) {
            r.shown = r.format.apply(v);
            r.shownW = d.width(r.shown);
            r.shownFor = v;
            r.shownGen = gen;
        }
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        int n = this.rows.size();
        if (n == 0 || this.w < 12 || this.h < MIN_ROW) {
            return;
        }
        Palette p = theme.palette();
        int pad = this.bare ? 0 : 2;
        if (!this.bare) {
            theme.frame().well(d, p, this.x, this.y, this.w, this.h, false);
        }
        int labelW = 0;
        int valueW = 0;
        boolean caps = false;
        for (int i = 0; i < n; i++) {
            Row r = this.rows.get(i);
            measure(d, r);
            labelW = Math.max(labelW, r.labelW);
            valueW = Math.max(valueW, r.shownW);
            caps |= r.minText != null || r.maxText != null;
        }
        boolean on = active();
        boolean orbit = theme.frame() == FrameStyles.ORBIT || p.line() != 0;
        int labelInk = this.bare ? Ink.bare(d, p, on) : on ? Ink.soft(p, p.well()) : p.disabledText();
        int valueInk = this.bare ? Ink.bare(d, p, on) : on ? Ink.on(p, p.well()) : p.disabledText();
        if (this.vertical) {
            renderVertical(d, p, pad, valueW > 0, on, orbit, labelInk, valueInk);
            return;
        }
        int capH = caps ? LINE_H : 0;
        int left = this.x + pad;
        int right = this.x + this.w - pad;
        int barX = left + labelW + GAP;
        int barEnd = right - (valueW > 0 ? valueW + GAP : 0);
        int barW = barEnd - barX;
        int pitch = Math.max(MIN_ROW + capH, (this.h - 2 * pad) / n);
        for (int i = 0; i < n; i++) {
            Row r = this.rows.get(i);
            int rowY = this.y + pad + i * pitch;
            int textY = rowY + (pitch - capH - LINE_H) / 2;
            text(d, p, r.label, left, textY, labelInk);
            if (valueW > 0 && r.shownW > 0) {
                text(d, p, r.shown, right - r.shownW, textY, valueInk);
            }
            if (barW < 3) {
                continue;
            }
            int by = textY + (LINE_H - this.barHeight) / 2;
            double v = Double.isNaN(r.value) ? 0D : Math.max(0D, Math.min(1D, r.value));
            int fill = !on ? p.disabledText() : v < r.warnBelow ? p.warn() : r.tone.of(p);
            bar(d, p, r, barX, by, barW, this.barHeight, false, fill, !this.bare && orbit && this.barHeight >= 3);
            if (r.minText != null) {
                text(d, p, r.minText, barX, textY + LINE_H, labelInk);
            }
            if (r.maxText != null) {
                text(d, p, r.maxText, barEnd - r.maxW, textY + LINE_H, labelInk);
            }
        }
    }

    private void renderVertical(Draw d, Palette p, int pad, boolean values, boolean on, boolean orbit, int labelInk,
                                int valueInk) {
        int n = this.rows.size();
        int top = this.y + pad + (values ? LINE_H + 1 : 0);
        int bottom = this.y + this.h - pad - LINE_H - 1;
        int len = bottom - top;
        if (len < 3) {
            return;
        }
        int colW = (this.w - 2 * pad) / n;
        int bw = this.barHeight;
        for (int i = 0; i < n; i++) {
            Row r = this.rows.get(i);
            int cx = this.x + pad + i * colW + colW / 2;
            if (values && r.shownW > 0) {
                text(d, p, r.shown, cx - r.shownW / 2, this.y + pad, valueInk);
            }
            text(d, p, r.label, cx - r.labelW / 2, bottom + 1, labelInk);
            int bx = cx - bw / 2;
            double v = Double.isNaN(r.value) ? 0D : Math.max(0D, Math.min(1D, r.value));
            int fill = !on ? p.disabledText() : v < r.warnBelow ? p.warn() : r.tone.of(p);
            bar(d, p, r, bx, top, bw, len, true, fill, !this.bare && orbit && bw >= 3);
            if (r.maxText != null) {
                text(d, p, r.maxText, bx + bw + 2, top, labelInk);
            }
            if (r.minText != null) {
                text(d, p, r.minText, bx + bw + 2, bottom - LINE_H + 1, labelInk);
            }
        }
    }

    private void text(Draw d, Palette p, String s, int x, int y, int ink) {
        int shadow = this.bare ? Ink.bareShadow(d, p) : 0;
        if (shadow != 0) {
            d.text(s, x + 1, y + 1, shadow);
        }
        d.text(s, x, y, ink);
    }

    private void bar(Draw d, Palette p, Row r, int x, int y, int w, int h, boolean up, int fill, boolean keyline) {
        int track = this.bare && Ink.bareShadow(d, p) != 0 ? p.shadow() : p.track();
        if (keyline) {
            OrbitFrame.keyline(d, x - 1, y - 1, w + 2, h + 2, p.wellEdge());
        }
        int len = up ? h : w;
        int cells = cells(r, len);
        int lit = filled(r, len, up);
        if (cells <= 1) {
            d.fill(x, y, x + w, y + h, track);
            if (lit > 0) {
                if (up) {
                    d.fill(x, y + h - lit, x + w, y + h, fill);
                } else {
                    d.fill(x, y, x + lit, y + h, fill);
                }
            }
            return;
        }
        int left = lit;
        for (int i = 0; i < cells; i++) {
            int j = up ? cells - 1 - i : i;
            int s0 = ProgressComponent.segmentX(up ? y : x, len, cells, 1, j);
            int sw = ProgressComponent.segmentW(len, cells, 1, j);
            int part = Math.min(left, sw);
            if (up) {
                d.fill(x, s0, x + w, s0 + sw, track);
                if (part > 0) {
                    d.fill(x, s0 + sw - part, x + w, s0 + sw, fill);
                }
            } else {
                d.fill(s0, y, s0 + sw, y + h, track);
                if (part > 0) {
                    d.fill(s0, y, s0 + part, y + h, fill);
                }
            }
            left -= Math.max(0, part);
        }
    }
}
