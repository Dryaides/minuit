package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Maths;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/**
 * An integer slider snapped to a step. The value is written at the right of the track, through a
 * label format when one is set ("Rounds: 5"). {@code onChange} fires as the knob moves; the commit
 * fires once, on release, or at once for a key.
 */
public class SliderComponent extends BaseComponent {

    private static final int VALUE_ROOM = 24;
    /** The shortest track a long value label may leave, as {@link RangeSliderComponent} keeps. */
    private static final int TRACK_MIN_W = 24;
    private static final int LABEL_FLOOR_W = 12;
    private final int min;
    private final int max;
    private final IntConsumer onChange;
    private IntConsumer onCommit = v -> { };
    private IntFunction<String> label = Integer::toString;
    private IntFunction<String> notches;
    private int step = 1;
    /** The width the value text took at the last draw, which the track leaves free. */
    private int valueRoom = VALUE_ROOM;
    public int value;
    /** Draws a stop at the end of the track: the value goes no further for now. */
    public boolean capped;
    private boolean dragging;
    private int pressValue;
    /** The family drew the game's slider at the last draw: the handle then runs over the whole box. */
    private boolean gameLook;
    private boolean keyLit;
    private boolean labelAbove;
    private Integer origin;
    private Integer defaultValue;
    private boolean markChanged;

    public SliderComponent(Box box, int min, int max, int value, IntConsumer onChange) {
        super(box);
        this.min = min;
        this.max = Math.max(min, max);
        this.value = Maths.clamp(value, min, this.max);
        this.onChange = onChange;
    }

    /**
     * True writes the {@link #label} on a line above the track, left-aligned, and lets the track run the full width
     * under it: "Amount: 1" over a phone's slider. The box holds both, {@link #ABOVE} pixels for the line. False, the
     * default, keeps the value at the right of the track.
     */
    @Incubating
    public SliderComponent labelAbove(boolean on) {
        this.labelAbove = on;
        return this;
    }

    /** The height of the {@link #labelAbove} line, gap included. */
    public static final int ABOVE = 11;

    /** Only multiples of {@code step} above {@code min} are taken, plus {@code max} itself. */
    public SliderComponent step(int step) {
        this.step = Math.max(1, step);
        this.value = snap(this.value, this.min, this.max, this.step);
        return this;
    }

    /**
     * A decimal slider from {@code min} to {@code max} in steps of {@code step}: 0.0 to 1.0 by 0.05 for a volume.
     * The knob runs over the step indices, so a value is always {@code min + k * step} (or {@code max}), and a
     * starting value off the steps snaps to the nearest. {@link #value()} is then the step index, not the decimal.
     * @param format the value as the slider shows it, or null for the number with two decimals at most
     */
    @Incubating
    public static SliderComponent decimal(Box box, double min, double max, double step, double value,
                                          java.util.function.DoubleConsumer onChange,
                                          java.util.function.DoubleFunction<String> format) {
        double top = Math.max(min, max);
        double unit = step > 0 ? step : (top - min) / 100;
        int last = unit > 0 ? Math.max(1, (int) Math.round((top - min) / unit)) : 1;
        IntFunction<Double> at = i -> i >= last ? top : decimalAt(min, unit, i);
        java.util.function.DoubleFunction<String> shown = format != null ? format
                : v -> java.math.BigDecimal.valueOf(v).setScale(2, java.math.RoundingMode.HALF_UP)
                        .stripTrailingZeros().toPlainString();
        int index = unit > 0 ? (int) Math.max(0, Math.min(last, Math.round((value - min) / unit))) : 0;
        return new SliderComponent(box, 0, last, index, i -> onChange.accept(at.apply(i)))
                .label(i -> shown.apply(at.apply(i)));
    }

    /** {@code min + i * step} rounded to the step's decimals, so 0.1 * 3 lands on 0.3, not 0.30000000000000004. */
    private static double decimalAt(double min, double step, int i) {
        int places = Math.max(0, java.math.BigDecimal.valueOf(step).stripTrailingZeros().scale());
        places = Math.max(places, Math.max(0, java.math.BigDecimal.valueOf(min).stripTrailingZeros().scale()));
        return java.math.BigDecimal.valueOf(min + i * step).setScale(places, java.math.RoundingMode.HALF_UP)
                .doubleValue();
    }

    /** The text written for a value, in place of the bare number. */
    /** The value room of every slider in one column, so their tracks end on one x; 0 for its own. */
    int valueColumn;

    /** The width its value text needs at the widest, the minimum or the maximum, so the track never moves. */
    int valueWidth() {
        return Math.max(TextMeasure.width(this.label.apply(this.min)), TextMeasure.width(this.label.apply(this.max))) + 4;
    }

    public SliderComponent label(IntFunction<String> format) {
        this.label = format;
        return this;
    }

    /**
     * Writes a label under each tick of a stepped track (the values {@code min}, {@code min + step}, ... and
     * {@code max}) and drops the value text at the right, so the track runs the full width. A label that would
     * touch its neighbour is left out. Needs a box about 24 px tall; the game's own slider look ignores it.
     */
    @Incubating
    public SliderComponent notches(IntFunction<String> format) {
        this.notches = format;
        return this;
    }

    /** Fired once the value is settled: on release after a drag or a click, or on a key. */
    public SliderComponent onCommit(IntConsumer commit) {
        this.onCommit = commit;
        return this;
    }

    /**
     * True: while the player drags this widget or changes it with the keys, the rest of its panel fades so the world
     * behind the screen shows (see {@link PanelComponent#peekOnDrag}); false keeps the panel whole even where the
     * panel turns it on. Unset, the panel decides.
     */
    @Incubating
    public SliderComponent peekOnDrag(boolean on) {
        this.peekChoice = on;
        return this;
    }

    /**
     * The value the fill starts from, in place of the left end: 0 on a -1 to 1 offset fills from the centre to the
     * knob, on whichever side it is.
     */
    @Incubating
    public SliderComponent origin(int value) {
        this.origin = Maths.clamp(value, this.min, this.max);
        return this;
    }

    /** The default value: a tick on the track marks it, and {@link #resetToDefault} and {@link #changed} read it. */
    @Incubating
    public SliderComponent defaultValue(int value) {
        this.defaultValue = Maths.clamp(value, this.min, this.max);
        return this;
    }

    /** Sets the {@link #defaultValue} back, firing onChange and onCommit when it moved: a SettingRow's onReset. */
    @Incubating
    public void resetToDefault() {
        if (this.defaultValue != null && this.value != this.defaultValue) {
            set(this.defaultValue);
            this.onCommit.accept(this.value);
        }
    }

    /** True while a {@link #defaultValue} is set and the value differs from it. */
    @Incubating
    public boolean changed() {
        return this.defaultValue != null && this.value != this.defaultValue;
    }

    /**
     * True writes the value in the accent while it is {@link #changed}, and a SettingRow holding this slider puts a
     * dot before its title.
     */
    @Incubating
    public SliderComponent markChanged(boolean on) {
        this.markChanged = on;
        return this;
    }

    @Incubating
    public boolean marksChanged() {
        return this.markChanged;
    }

    /** The accent span of the groove, {from, to} pixels from the track start: from the origin (or the start) to the handle. */
    int[] fillSpan() {
        int at = handleOffset();
        if (this.origin == null) {
            return new int[] {0, at};
        }
        int o = Math.round(fraction(this.origin) * trackWidth());
        return new int[] {Math.min(o, at), Math.max(o, at)};
    }

    /** True from the press on the track until the release, so a screen can hold back a server update. */
    public boolean isDragging() {
        return this.dragging;
    }

    /** {@code raw} on the nearest step from {@code min}, kept in range; {@code max} is a stop even off the grid. */
    public static int snap(int raw, int min, int max, int step) {
        int v = Maths.clamp(raw, min, max);
        if (step <= 1) {
            return v;
        }
        int down = min + (v - min) / step * step;
        int up = (int) Math.min((long) down + step, max);
        return v - down < up - v ? down : up;
    }

    /** Number of ticks after the first: {@code max} is the last one even off the grid. */
    private int ticks() {
        return (this.max - this.min + this.step - 1) / this.step;
    }

    /** Where {@code v} sits on the track, 0 to 1, by tick index so it matches the ticks the groove draws. */
    private float fraction(int v) {
        int n = ticks();
        if (n == 0) {
            return 0;
        }
        int index = v >= this.max ? n : (v - this.min) / this.step;
        return (float) index / n;
    }

    /** Pixels from the track start to the handle centre, always on a tick for a stepped slider. */
    int handleOffset() {
        return Math.round(fraction(this.value) * trackWidth());
    }

    private int trackWidth() {
        return Math.max(0, this.gameLook || this.labelAbove ? this.w - 8 : this.w - this.valueRoom - 8);
    }

    /**
     * The room a slider keeps for its value label beside the track, shared with {@link RangeSliderComponent}:
     * the label's width (at least {@code least}) while the track keeps its minimum, else what is left
     * when that still holds {@code floor} pixels of text, else none.
     */
    static int labelRoom(int wanted, int least, int spare, int floor) {
        if (wanted <= 0) {
            return 0;
        }
        int room = Math.max(least, wanted);
        if (room <= spare) {
            return room;
        }
        return spare >= floor ? spare : 0;
    }

    public SliderComponent active(boolean value) {
        this.active = value;
        return this;
    }

    @Override
    public SliderComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    @Override
    @Incubating
    public SliderComponent disabled(boolean on, String... reason) {
        super.disabled(on, reason);
        return this;
    }

    /** Sets {@link #value} from code, as written: no snap, no {@code onChange}. */
    @Incubating
    public SliderComponent value(int value) {
        this.value = value;
        return this;
    }

    @Incubating
    public int value() {
        return this.value;
    }

    /** Sets {@link #capped}. */
    @Incubating
    public SliderComponent capped(boolean capped) {
        this.capped = capped;
        return this;
    }

    @Incubating
    public boolean capped() {
        return this.capped;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        String number = this.label.apply(this.value);
        int ink = !this.active ? p.disabledText() : this.markChanged && changed() ? p.accent() : 0;
        FrameStyle style = theme.frame();
        this.gameLook = style.gameWidgets();
        int by = this.y;
        int bh = this.h;
        if (this.labelAbove) {
            d.textFit(number, this.x, this.y, this.w, ink != 0 ? ink : p.text());
            by += ABOVE;
            bh = Math.max(0, bh - ABOVE);
        }
        if (this.gameLook) {
            boolean lit = this.active && (this.dragging || this.keyLit || this.hoverAnim >= 0.5F);
            style.sliderBar(d, p, this.x, by, this.w, bh, lit, this.active);
            style.sliderHandle(d, p, this.x + handleOffset(), by, bh, lit);
            if (this.labelAbove) {
                return;
            }
            int fit = Math.min(d.width(number), this.w - 4);
            d.textFit(number, this.x + (this.w - fit) / 2, this.y + (this.h - 8) / 2 + 1, this.w - 4,
                    ink != 0 ? ink : p.raisedText());
            return;
        }
        int wanted = this.notches != null || this.labelAbove ? 0
                : Math.max(this.valueColumn, valueWidth());
        this.valueRoom = labelRoom(wanted, VALUE_ROOM, this.w - 8 - TRACK_MIN_W, LABEL_FLOOR_W);
        int tx = this.x + 4;
        int tw = trackWidth();
        int mid = this.notches == null ? bh / 2 : Math.max(5, (bh - 10) / 2);
        int ty = by + mid - 2;
        int filled = handleOffset();
        int steps = ticks();
        if (this.origin == null) {
            theme.frame().groove(d, p, tx - 2, ty, tw + 4, 4, filled + 2, steps, this.active);
        } else {
            int[] span = fillSpan();
            theme.frame().grooveSpan(d, p, tx - 2, ty, tw + 4, 4, span[0] + 2, span[1] + 2, steps, this.active);
        }
        if (this.defaultValue != null) {
            int at = tx + Math.round(fraction(this.defaultValue) * tw);
            d.fill(at, ty - 3, at + 1, ty - 1, p.textFaint());
        }
        if (this.capped) {
            d.fill(tx + tw + 2, ty - 2, tx + tw + 4, ty + 6, p.frame());
        }
        if (this.active) {
            theme.frame().knob(d, p, tx + filled - 3, by + mid - 4, this.dragging || this.hoverAnim >= 0.5F);
        }
        if (this.notches != null) {
            drawNotches(d, p, tx, tw);
        }
        if (this.valueRoom > 0) {
            String shown = d.ellipsize(number, this.valueRoom - 4);
            d.text(shown, this.x + this.w - 2 - d.width(shown), this.y + (this.h - 8) / 2 + 1,
                    ink != 0 ? ink : p.text());
        }
    }

    private void drawNotches(Draw d, Palette p, int tx, int tw) {
        int n = ticks();
        int ly = this.y + this.h - 9;
        int free = this.x;
        for (int i = 0; i <= n; i++) {
            int v = i == n ? this.max : this.min + i * this.step;
            String text = this.notches.apply(v);
            int width = d.width(text);
            int cx = tx + Math.round((n == 0 ? 0F : (float) i / n) * tw);
            int left = Maths.clamp(cx - width / 2, this.x, Math.max(this.x, this.x + this.w - width));
            if (left < free) {
                continue;
            }
            int ink = !this.active ? p.disabledText() : v == this.value ? p.text() : p.textSoft();
            d.text(text, left, ly, ink);
            free = left + width + 3;
        }
    }

    private void set(int v) {
        if (v != this.value) {
            this.value = v;
            this.onChange.accept(v);
        }
    }

    private void update(double mx) {
        float t = (float) Maths.clamp((mx - this.x - 4) / Math.max(1, trackWidth()), 0, 1);
        int n = ticks();
        int index = Math.round(t * n);
        set(index >= n ? this.max : this.min + index * this.step);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active || !isOver(mx, my) || button != 0) {
            return false;
        }
        this.dragging = true;
        this.pressValue = this.value;
        Peek.hold(this, this.peekChoice);
        update(mx);
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (this.dragging) {
            update(mx);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean was = this.dragging;
        this.dragging = false;
        Peek.release(this);
        if (was && this.value != this.pressValue) {
            this.onCommit.accept(this.value);
        }
        return was;
    }

    /** The game's slider turns its outline white under the keyboard, as under the mouse. */
    @Override
    protected boolean drawFocus(Draw d, Theme theme) {
        if (!theme.frame().gameWidgets()) {
            return false;
        }
        this.keyLit = true;
        render(d, theme, Integer.MIN_VALUE, Integer.MIN_VALUE, false);
        this.keyLit = false;
        return true;
    }

    @Override
    protected boolean navigable() {
        return true;
    }

    /** Left and Right move one step, a tenth of the range with Shift; Home and End go to the ends. */
    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        int by = shift ? Math.max(this.step, (this.max - this.min) / 10 / this.step * this.step) : this.step;
        int target = switch (key) {
            case LEFT -> this.value - by;
            case RIGHT -> this.value + by;
            case HOME -> this.min;
            case END -> this.max;
            default -> Integer.MIN_VALUE;
        };
        if (target == Integer.MIN_VALUE) {
            return false;
        }
        int before = this.value;
        set(snap(target, this.min, this.max, this.step));
        if (this.value != before) {
            Peek.nudge(this, this.peekChoice);
            this.onCommit.accept(this.value);
        }
        return true;
    }
}
