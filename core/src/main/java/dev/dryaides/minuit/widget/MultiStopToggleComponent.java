package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Bounce;
import dev.dryaides.minuit.internal.Maths;

import java.util.function.IntConsumer;

/**
 * A switch with two to five stops: one uniform groove, an optional pixel icon in each stop, and the
 * family's knob over the current one (light / glass / dark, off / auto / on). The groove grows with the
 * stop count. A click on a stop moves the knob there, a drag slides it, a click on the label or Enter
 * steps to the next stop; Left, Right, Home and End move it from the keyboard and the pad.
 */
@Incubating
public class MultiStopToggleComponent extends BaseComponent {

    public static final int MIN_STOPS = 2;
    public static final int MAX_STOPS = 5;
    private static final int BARE = 8;

    private String label;
    private final IntConsumer onChange;
    private final IconArt[] icons;
    private int[] accents;
    private int value;
    private float knob;
    private float flipFrom;
    private long flipAt = -1;
    private boolean held;
    private boolean dragging;
    /** Where the press landed: the game reports a drag on any jitter, which must not skip the click's travel. */
    private double pressX;
    private static final int DRAG_SLOP = 2;

    /**
     * @param stops    how many stops, {@value #MIN_STOPS} to {@value #MAX_STOPS}
     * @param value    the stop it starts on, from 0
     * @param onChange called with the new stop each time the player moves the knob
     */
    public MultiStopToggleComponent(Box box, String label, int stops, int value, IntConsumer onChange) {
        super(box);
        if (stops < MIN_STOPS || stops > MAX_STOPS) {
            throw new IllegalArgumentException("stops must be " + MIN_STOPS + " to " + MAX_STOPS + ", got " + stops);
        }
        this.label = label == null ? "" : label;
        this.onChange = onChange;
        this.icons = new IconArt[stops];
        this.value = Maths.clamp(value, 0, stops - 1);
        this.knob = this.value;
    }

    @Incubating
    public MultiStopToggleComponent label(String label) {
        this.label = label;
        return this;
    }

    @Incubating
    public String label() {
        return this.label;
    }

    /** One icon per stop, drawn in the groove and on the knob over it; a null leaves that stop bare. */
    public MultiStopToggleComponent icons(IconArt... icons) {
        for (int i = 0; i < this.icons.length; i++) {
            this.icons[i] = i < icons.length ? icons[i] : null;
        }
        return this;
    }

    /** {@link Icon}s, one per stop, as {@link #icons(IconArt...)}. */
    public MultiStopToggleComponent icons(Icon... icons) {
        IconArt[] art = new IconArt[icons.length];
        for (int i = 0; i < icons.length; i++) {
            art[i] = icons[i] == null ? null : icons[i].glyph();
        }
        return icons(art);
    }

    /**
     * An optional groove colour per stop (ARGB, 0 keeps the palette's grey there). The groove takes the colour of
     * the stop the knob is on and blends between two stops during the travel. Unset, the groove stays one colour.
     */
    public MultiStopToggleComponent stopAccents(int... argb) {
        this.accents = new int[this.icons.length];
        System.arraycopy(argb, 0, this.accents, 0, Math.min(argb.length, this.accents.length));
        if (java.util.Arrays.stream(this.accents).allMatch(c -> c == 0)) {
            this.accents = null;
        }
        return this;
    }

    private int accentAt(float at, int plain) {
        if (this.accents == null) {
            return 0;
        }
        int lo = Maths.clamp((int) Math.floor(at), 0, stopCount() - 1);
        int hi = Math.min(lo + 1, stopCount() - 1);
        int a = this.accents[lo] == 0 ? plain : this.accents[lo];
        int b = this.accents[hi] == 0 ? plain : this.accents[hi];
        return Shapes.mix(a, b, Maths.clamp(at - lo, 0F, 1F));
    }

    public int stopCount() {
        return this.icons.length;
    }

    public int value() {
        return this.value;
    }

    /** Moves the knob to {@code stop} at once, without calling back: a restored setting. */
    public void set(int stop) {
        this.value = Maths.clamp(stop, 0, stopCount() - 1);
        this.knob = this.value;
        this.flipAt = -1;
    }

    /** The knob's side: the tallest or widest icon with a pixel of room each side, or {@value #BARE}. */
    public int cell() {
        int side = 0;
        for (IconArt icon : this.icons) {
            if (icon != null) {
                side = Math.max(side, Math.max(icon.width(), icon.height()));
            }
        }
        return side == 0 ? BARE : side + 2;
    }

    private int pitch() {
        return cell() + 2;
    }

    /** The groove's width: grows by one pitch a stop. */
    public int grooveWidth() {
        return stopCount() * pitch();
    }

    public int grooveHeight() {
        return cell() + 2;
    }

    private int grooveY() {
        return this.y + (this.h - grooveHeight()) / 2;
    }

    private void moveTo(int stop) {
        stop = Maths.clamp(stop, 0, stopCount() - 1);
        if (stop == this.value) {
            return;
        }
        click();
        this.flipFrom = this.knob;
        this.flipAt = clock().getAsLong();
        this.value = stop;
        this.onChange.accept(stop);
    }

    private int stopAt(double mx) {
        int rel = (int) Math.floor(mx) - this.x - 1;
        if (rel < 0 || mx >= this.x + grooveWidth()) {
            return -1;
        }
        return Maths.clamp(rel / pitch(), 0, stopCount() - 1);
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        int cell = cell();
        int pitch = pitch();
        int gw = grooveWidth();
        int gh = grooveHeight();
        int gy = grooveY();
        long since = this.flipAt < 0 ? -1 : clock().getAsLong() - this.flipAt;
        if (since < 0) {
            this.flipFrom = this.value;
        }
        switch (since < 0 || this.dragging ? MotionStyle.NONE : motion()) {
            case NONE -> this.knob = this.dragging ? this.knob : this.value;
            case BOUNCY -> {
                int run = Math.round(Math.abs(this.value - this.flipFrom) * pitch);
                int moved = Bounce.knob(since, run);
                this.knob = this.flipFrom + Math.signum(this.value - this.flipFrom) * moved / (float) pitch;
            }
            default -> this.knob = ToggleComponent.glide(this.flipFrom, this.value, since);
        }
        int under = Math.round(this.knob);
        int pad = (cell - 8) / 2;
        int kx = this.x + 1 + Math.round(this.knob * pitch) + pad;
        ToggleComponent.paintSwitch(d, theme, this.x, gy, gw, gh, kx, gy + (gh - 8) / 2, false, this.hoverAnim,
                this.active(), accentAt(this.knob, p.track()));
        int ink = this.active() ? p.textFaint() : p.disabledText();
        for (int i = 0; i < stopCount(); i++) {
            if (i != under) {
                drawIcon(d, i, this.x + 1 + i * pitch, gy + 1, cell, ink);
            }
        }
        drawIcon(d, under, kx - pad, gy + 1, cell, this.active() ? 0xFF3A3A3A : p.disabledText());
        int tx = this.x + gw + 4;
        if (!this.label.isEmpty() && tx < this.x + this.w) {
            d.textShrink(this.label, tx, this.y + 1, this.x + this.w - tx, this.h, 0.75F,
                    this.active() ? p.text() : p.disabledText());
        }
    }

    private void drawIcon(Draw d, int stop, int cx, int cy, int side, int color) {
        IconArt icon = this.icons[stop];
        if (icon != null) {
            d.icon(icon, cx + (cell() - icon.width()) / 2, cy + (side - icon.height()) / 2, color);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active() || !isOver(mx, my) || button != 0) {
            return false;
        }
        int stop = stopAt(mx);
        if (stop < 0) {
            return activate();
        }
        this.held = true;
        this.pressX = mx;
        moveTo(stop);
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!this.held) {
            return false;
        }
        if (!this.dragging && Math.abs(mx - this.pressX) < DRAG_SLOP) {
            return true;
        }
        this.dragging = true;
        float at = (float) (mx - this.x - 1 - cell() / 2.0) / pitch();
        this.knob = Maths.clamp(at, 0F, stopCount() - 1F);
        moveTo(Math.round(this.knob));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (!this.held) {
            return false;
        }
        this.held = false;
        if (this.dragging) {
            this.dragging = false;
            this.flipFrom = this.knob;
            this.flipAt = clock().getAsLong();
        }
        return true;
    }

    @Override
    protected boolean navigable() {
        return true;
    }

    /** Enter, Space or the pad's confirm button: the next stop, back to the first after the last. */
    @Override
    protected boolean activate() {
        if (!this.active()) {
            return false;
        }
        moveTo((this.value + 1) % stopCount());
        return true;
    }

    /** Left and Right move one stop; Home and End go to the ends. */
    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        if (!this.active()) {
            return false;
        }
        int target = switch (key) {
            case LEFT -> this.value - 1;
            case RIGHT -> this.value + 1;
            case HOME -> 0;
            case END -> stopCount() - 1;
            default -> Integer.MIN_VALUE;
        };
        if (target == Integer.MIN_VALUE) {
            return false;
        }
        moveTo(target);
        return true;
    }

    @Override
    protected Box focusBox() {
        return new Box("groove", this.x, grooveY(), grooveWidth(), grooveHeight());
    }
}
