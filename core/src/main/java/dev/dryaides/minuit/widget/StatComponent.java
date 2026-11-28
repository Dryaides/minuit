package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.function.LongFunction;

/**
 * A number under its label: coins, score, kills, blocks mined. A new value counts to itself from the one shown,
 * over {@link #ROLL_MS}, at once with {@link MotionStyle#NONE}. It shows, it does not take input.
 *
 * <pre>{@code
 * StatComponent coins = add(new StatComponent(at(new Box("coins", 10, 10, 80, StatComponent.HEIGHT)), "Coins", 120));
 * coins.value(345); // counts from 120 to 345
 * add(new StatComponent(at(new Box("time", 100, 10, 80, StatComponent.HEIGHT)), "Best lap", 8420)
 *         .format(ms -> ms / 1000 + "." + ms / 100 % 10 + " s"));
 * }</pre>
 *
 * <p>The number draws at twice the text size, on whole pixels; when that does not fit the box, or with
 * {@link #large(boolean)} false, it draws at the text size and the box wants {@link #SMALL_HEIGHT}.
 */
public class StatComponent extends BaseComponent {

    /** The label, a gap, and the number at twice the text size. */
    public static final int HEIGHT = 27;
    /** The label and the number at the text size. */
    public static final int SMALL_HEIGHT = 19;
    public static final int ROLL_MS = 600;

    private static final int GAP = 2;
    private static final int LARGE = 2;

    private String label;
    private long value;
    private long rollFrom;
    private long rolledAt = -1;
    private boolean large = true;
    private boolean centred;
    private LongFunction<String> format;
    private int decimals;
    private String unit = "";
    private boolean unknown;

    public StatComponent(Box box, String label, long value) {
        super(box);
        this.label = label == null ? "" : label;
        this.value = value;
    }

    /** Counts to {@code value} from the number shown now. */
    public StatComponent value(long value) {
        if (this.unknown) {
            this.unknown = false;
            return set(value);
        }
        if (value != this.value) {
            this.rollFrom = shown();
            this.rolledAt = clock().getAsLong();
            this.value = value;
        }
        return this;
    }

    /** Shows {@code value} at once, with no count. */
    public StatComponent set(long value) {
        this.unknown = false;
        this.value = value;
        this.rolledAt = -1;
        return this;
    }

    public long value() {
        return this.value;
    }

    public StatComponent label(String label) {
        this.label = label == null ? "" : label;
        return this;
    }

    /** How a number reads: a unit, a time, digit grouping. Plain digits by default. */
    public StatComponent format(LongFunction<String> format) {
        this.format = format;
        return this;
    }

    /**
     * Reads the value as fixed point with {@code places} digits after the point: with 2, {@code value(12345)} shows
     * {@code 123.45}. The count still runs on whole steps of the last digit. A {@link #format} gets the raw value.
     */
    @Incubating
    public StatComponent decimals(int places) {
        this.decimals = Math.max(0, Math.min(9, places));
        return this;
    }

    /**
     * Counts to {@code value}, rounded to the {@link #decimals} places, so set the places first. NaN and the
     * infinities show a dash; a value past the long range stops at its end.
     */
    @Incubating
    public StatComponent value(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return unknown();
        }
        return value(Math.round(value * Math.pow(10, this.decimals)));
    }

    /** Shows {@code value} at once, rounded to the {@link #decimals} places; as {@link #value(double)} otherwise. */
    @Incubating
    public StatComponent set(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return unknown();
        }
        return set(Math.round(value * Math.pow(10, this.decimals)));
    }

    private StatComponent unknown() {
        this.unknown = true;
        this.rolledAt = -1;
        return this;
    }

    /** A unit drawn after the number at the text size, on the number's baseline: {@code "km/h"}, {@code "%"}. */
    @Incubating
    public StatComponent unit(String unit) {
        this.unit = unit == null ? "" : unit;
        return this;
    }

    private String number(long v) {
        if (this.format != null) {
            return this.format.apply(v);
        }
        if (this.decimals == 0) {
            return Long.toString(v);
        }
        String digits = Long.toString(v);
        if (v < 0) {
            digits = digits.substring(1);
        }
        while (digits.length() <= this.decimals) {
            digits = "0" + digits;
        }
        int cut = digits.length() - this.decimals;
        return (v < 0 ? "-" : "") + digits.substring(0, cut) + "." + digits.substring(cut);
    }

    public StatComponent large(boolean large) {
        this.large = large;
        return this;
    }

    /** Centres the label and the number in the box, for a row of stats. */
    public StatComponent centred(boolean centred) {
        this.centred = centred;
        return this;
    }

    public StatComponent active(boolean active) {
        super.active(active);
        return this;
    }

    @Override
    public StatComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    /** The number drawn now: on its way from the last value to the new one, eased out. */
    public long shown() {
        if (this.rolledAt < 0) {
            return this.value;
        }
        long since = clock().getAsLong() - this.rolledAt;
        if (motion() == MotionStyle.NONE || since >= ROLL_MS) {
            this.rolledAt = -1;
            return this.value;
        }
        double t = Math.max(0D, since) / ROLL_MS;
        double eased = 1D - Math.pow(1D - t, 3D);
        return this.rollFrom + Math.round((this.value - this.rollFrom) * eased);
    }

    @Override
    protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
        Palette p = t.palette();
        int labelInk = this.active() ? FormLook.soft(p) : p.disabledText();
        int valueInk = this.active() ? p.text() : p.disabledText();
        String number = this.unknown ? "-" : number(shown());
        int labelW = Math.min(this.w, TextMeasure.width(this.label) - 1);
        d.textFit(this.label, this.centred ? this.x + (this.w - labelW) / 2 : this.x, this.y, this.w + 1, labelInk);
        int numberW = TextMeasure.width(number) - 1;
        int unitW = this.unit.isEmpty() ? 0 : TextMeasure.width(this.unit) - 1;
        int unitGap = unitW > 0 ? 2 : 0;
        int top = this.y + RowLook.FONT_H + 1 + GAP;
        boolean big = this.large && numberW * LARGE + unitGap + unitW <= this.w && this.h >= HEIGHT;
        if (big) {
            int total = numberW * LARGE + unitGap + unitW;
            int left = this.centred ? this.x + (this.w - total) / 2 : this.x;
            d.push(left, top, LARGE);
            d.text(number, 0, 0, valueInk);
            d.pop();
            if (unitW > 0) {
                d.text(this.unit, left + numberW * LARGE + unitGap, top + (RowLook.FONT_H - 1) * LARGE - (RowLook.FONT_H - 1),
                        labelInk);
            }
        } else if (unitW > 0) {
            String line = number + " " + this.unit;
            int shownW = Math.min(this.w, TextMeasure.width(line) - 1);
            int left = this.centred ? this.x + (this.w - shownW) / 2 : this.x;
            d.textFit(number, left, top, this.w + 1, valueInk);
            int after = left + TextMeasure.width(number + " ");
            if (after < this.x + this.w) {
                d.textFit(this.unit, after, top, this.x + this.w + 1 - after, labelInk);
            }
        } else {
            int shownW = Math.min(this.w, numberW);
            d.textFit(number, this.centred ? this.x + (this.w - shownW) / 2 : this.x, top, this.w + 1, valueInk);
        }
    }
}
