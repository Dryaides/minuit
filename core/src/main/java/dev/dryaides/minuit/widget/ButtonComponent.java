package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Glyph;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Faded;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Bounce;

import dev.dryaides.minuit.internal.Maths;
import dev.dryaides.minuit.internal.Redraw;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * A raised plate with an optional icon. The action receives the mouse button, so a value button
 * can step forward on a left click and back on a right click.
 */
public class ButtonComponent extends BaseComponent {

    public enum Style {
        /** The one action the screen exists for. */
        PRIMARY,
        /** The family's full plate: {@link #relief} 1. */
        RAISED,
        /** Drawn flat until hovered: {@link #relief} 0. */
        GHOST
    }

    /**
     * What the button is for, drawn by the frame style in the palette's roles. It replaces
     * {@link #style} when set.
     */
    public enum Role {
        /** The action a screen exists for, ringed in the accent colour. */
        HERO,
        PRIMARY,
        /** An outlined plate, quieter than a plain one. */
        SECONDARY,
        /** Deletes or resets, in the palette's destructive colours. */
        DESTRUCTIVE;

        /**
         * How long this role's press takes against the family's press time: the hero and a destructive
         * button sink slower and weigh more, a secondary one is quicker.
         */
        @Incubating
        public float pressWeight() {
            return switch (this) {
                case HERO -> 1.25F;
                case PRIMARY -> 1F;
                case SECONDARY -> 0.75F;
                case DESTRUCTIVE -> 1.5F;
            };
        }
    }

    private String label;
    private Role role;
    private IconArt icon;
    private Icon themeIcon;
    private Content content;
    private Style style = Style.RAISED;
    private boolean selected;
    private float maxScale = 1F;
    private boolean pressed;
    private long releasedAt = -1;
    private int tint;
    private boolean compact;
    private float relief = Float.NaN;
    private float pressAnim;
    private long pressTime;
    private final IntConsumer action;
    private String shortcut;
    private boolean loading;
    private IconArt spinOf;
    private Glyph[] spin;
    private static final long SPIN_MS = 120;
    private float target = -1F;
    private float shown;
    private boolean busy;
    private float fillAngle;
    private float fillSpeed = 1.5F;
    private int fillStep = 1;
    private int fillColor;
    private boolean finished;
    private boolean clickableWhileFilling;
    private long fillTime;
    private boolean failed;
    private float cooldown;
    private int holdMs;
    private long holdStart = -1;
    private long keyHeldAt = -1;
    private int holdButton;
    private float holdShown;
    private long holdTime;
    private String confirmLabel;
    private int confirmMs;
    private long armedAt = -1;
    /**
     * A keyboard hold ends when no Enter or Space arrives for this long: the host sends no key release to a keyboard
     * stop, only the key's repeats, which start after the system's repeat delay (500 ms by default).
     */
    static final long KEY_GAP_MS = 600;
    private long confirmKeyAt = -1;
    private boolean cursorSeen;
    static final long CONFIRM_GAP_MS = 250;

    public ButtonComponent(Box box, String label, IntConsumer action) {
        super(box);
        this.label = label;
        this.action = action;
    }

    public ButtonComponent label(String label) {
        this.label = label;
        return this;
    }

    public String label() {
        return this.label;
    }

    public Role role() {
        return this.role;
    }

    public IconArt icon() {
        return this.icon;
    }

    public Icon themeIcon() {
        return this.themeIcon;
    }

    public Content content() {
        return this.content;
    }

    public Style style() {
        return this.style;
    }

    public boolean selected() {
        return this.selected;
    }

    /** Sets {@link #maxScale}. */
    public ButtonComponent maxScale(float maxScale) {
        this.maxScale = maxScale;
        return this;
    }

    public float maxScale() {
        return this.maxScale;
    }

    public ButtonComponent(Box box, String label, Runnable action) {
        this(box, label, button -> action.run());
    }

    /**
     * A key cap at the right end of the face naming the key that also presses it ("Open" with "F6"); the label and
     * icon centre in what is left. Only drawn: the mod handles the key. Null or empty removes it.
     */
    @Incubating
    public ButtonComponent shortcut(String key) {
        this.shortcut = key == null || key.isEmpty() ? null : key;
        return this;
    }

    /** The key cap's text, or null. */
    @Incubating
    public String shortcut() {
        return this.shortcut;
    }

    /** An icon looked up in the theme at draw time, so the theme's own art wins. */
    public ButtonComponent icon(Icon icon) {
        this.themeIcon = icon;
        return this;
    }

    public ButtonComponent icon(IconArt icon) {
        this.icon = icon;
        return this;
    }

    /**
     * Any art a button carries besides its icon and label (a skin head, a preview): minuit calls it
     * inside the face, offset by the press sink and clipped to the face, so it moves as text does.
     */
    @FunctionalInterface
    public interface Content {
        /** {@code x, y, w, h} is the face as drawn this frame; {@code color} is the label's ink. */
        void draw(Draw d, int x, int y, int w, int h, int color);
    }

    /**
     * Turns the icon a quarter turn every {@value #SPIN_MS} ms while a job runs (a Refresh that fetches), at rest
     * under reduced motion. Only a pixel {@link Glyph} turns; other art stays still. It does not disable the button.
     */
    @Incubating
    public ButtonComponent loading(boolean loading) {
        this.loading = loading;
        return this;
    }

    @Incubating
    public boolean loading() {
        return this.loading;
    }

    /**
     * Turns the face into a progress fill at {@code value}, 0 to 1 (a download): the drawn fill chases the value at
     * {@link #fillSpeed}, so a jumpy job still grows smoothly, and jumps to it under reduced motion. The label stays
     * the mod's to set ("Installing… 42%") and is drawn in two inks, one for the filled part and one for the rest.
     * While filling the button takes no hover or click unless {@link #clickableWhileFilling} is on. End it with
     * {@link #clearProgress} or {@link #done}.
     */
    @Incubating
    public ButtonComponent progress(float value) {
        if (!filling()) {
            this.shown = 0F;
            this.fillTime = 0;
        }
        this.busy = false;
        this.failed = false;
        this.target = Maths.clamp(value, 0F, 1F);
        this.finished = false;
        return this;
    }

    /** The value set by {@link #progress(float)}, or -1 when the button shows no determinate fill. */
    @Incubating
    public float progress() {
        return this.busy ? -1F : this.target;
    }

    /**
     * A job of unknown length: a band one third of the face sweeps along the fill direction, once per
     * {@code 4 / (3 * speed)} seconds, and stands still in the middle under reduced motion. False ends it.
     */
    @Incubating
    public ButtonComponent busy(boolean value) {
        this.busy = value;
        this.finished = false;
        this.failed &= !value;
        this.target = value ? 0F : -1F;
        this.fillTime = 0;
        return this;
    }

    @Incubating
    public boolean filling() {
        return this.busy || this.target >= 0F;
    }

    /** Back to a plain button, with the label and tint it has now. */
    @Incubating
    public ButtonComponent clearProgress() {
        this.busy = false;
        this.target = -1F;
        this.failed = false;
        this.finished = false;
        return this;
    }

    /**
     * Ends the fill on a finished state: {@code label} ("Installed") on a face of {@code tint}; with 0 the face stays
     * full in the fill colour, as it was at 100 %. The button takes clicks again.
     */
    @Incubating
    public ButtonComponent done(String label, int tint) {
        clearProgress();
        this.label = label;
        this.tint = tint;
        this.finished = tint == 0;
        return this;
    }

    /**
     * Covers {@code fraction} of the face, 0 to 1 from the left, with the button's plate in the palette's track
     * colour: what is left of a cooldown, set again each tick as it runs down. 0 clears it. A fill, a hold or a
     * finished face draws over it. It shows on a disabled button too. It only draws: the mod decides whether a click counts while it runs.
     */
    @Incubating
    public ButtonComponent cooldown(float fraction) {
        this.cooldown = fraction > 0F ? Math.min(1F, fraction) : 0F;
        return this;
    }

    @Incubating
    public float cooldown() {
        return this.cooldown;
    }

    /**
     * Ends the fill on an error ("Download failed"): {@code label} on a face of the palette's bad colour, with the
     * deny sound. {@link #clearProgress}, {@link #progress(float)} or {@link #busy} take it back.
     */
    @Incubating
    public ButtonComponent failed(String label) {
        clearProgress();
        this.label = label;
        this.failed = true;
        sound().deny();
        return this;
    }

    /**
     * The action runs only once the button is held for {@code ms} (a Delete, a Reset): the hold fills the face from
     * 0 to 1 at the {@link #fillAngle} and {@link #fillStep}, and letting go earlier cancels it while the fill runs
     * back. Enter or Space hold it the same way from the keyboard. The fill shows under reduced motion too, as it
     * tells the player how long is left. 0, the default, runs the action on the click.
     */
    @Incubating
    public ButtonComponent holdToConfirm(int ms) {
        this.holdMs = Math.max(0, ms);
        return this;
    }

    /**
     * The action runs only on a second click: the first one arms the button, which then reads {@code label} in the
     * palette's destructive colours; a second click (or Enter or Space) within {@code timeoutMs} runs the action,
     * and past it the button goes back to its own label. For a Delete, a Kick or a Ban that a hold would make too
     * slow. A null label turns it off. With {@link #holdToConfirm} set, the hold wins.
     */
    @Incubating
    public ButtonComponent clickToConfirm(String label, int timeoutMs) {
        this.confirmLabel = label;
        this.confirmMs = Math.max(1, timeoutMs);
        this.armedAt = -1;
        return this;
    }

    /** True while a first click of {@link #clickToConfirm} waits for the second. */
    @Incubating
    public boolean armed() {
        if (this.armedAt < 0) {
            return false;
        }
        if (this.confirmLabel == null || !this.active() || clock().getAsLong() - this.armedAt >= this.confirmMs) {
            this.armedAt = -1;
            return false;
        }
        return true;
    }

    /** Takes back a first click of {@link #clickToConfirm}, as the timeout does. */
    @Incubating
    public ButtonComponent disarm() {
        this.armedAt = -1;
        return this;
    }

    private void fire(int button) {
        if (this.confirmLabel != null && !armed()) {
            this.armedAt = clock().getAsLong();
            Redraw.ask();
            return;
        }
        if (this.confirmLabel != null && clock().getAsLong() - this.armedAt < CONFIRM_GAP_MS) {
            return;
        }
        this.armedAt = -1;
        this.action.accept(button);
    }

    private void startHold(int button, boolean keyboard) {
        long now = clock().getAsLong();
        this.holdStart = now;
        this.holdButton = button;
        this.keyHeldAt = keyboard ? now : -1;
    }

    float holdFill() {
        return this.holdShown;
    }

    void holdTick() {
        long now = clock().getAsLong();
        long dt = this.holdTime == 0 ? -1 : now - this.holdTime;
        this.holdTime = now;
        if (this.holdStart >= 0) {
            if (this.keyHeldAt >= 0 && now - this.keyHeldAt > KEY_GAP_MS) {
                this.holdStart = -1;
                this.keyHeldAt = -1;
            } else {
                float held = (now - this.holdStart) / (float) this.holdMs;
                if (held >= 1F) {
                    this.holdStart = -1;
                    this.keyHeldAt = -1;
                    this.holdShown = 1F;
                    this.action.accept(this.holdButton);
                } else {
                    this.holdShown = held;
                }
                Redraw.ask();
                return;
            }
        }
        if (this.holdShown > 0F) {
            this.holdShown = reducedMotion() || dt < 0 ? 0F
                    : Math.max(0F, this.holdShown - this.fillSpeed * Maths.clamp(dt, 0L, 250L) / 1000F);
            Redraw.ask();
        }
    }

    /**
     * The direction the fill grows in, in degrees counter-clockwise: 0 left to right (the default), 90 bottom to
     * top, 180 right to left; any other angle gives a stair-stepped front on the GUI grid.
     */
    @Incubating
    public ButtonComponent fillAngle(float degrees) {
        this.fillAngle = degrees;
        return this;
    }

    /**
     * How fast the drawn fill catches up with {@link #progress(float)}, in whole faces per second (default 1.5: an
     * empty face fills in two thirds of a second); it also paces the {@link #busy} sweep.
     */
    @Incubating
    public ButtonComponent fillSpeed(float facesPerSecond) {
        this.fillSpeed = Math.max(0.01F, facesPerSecond);
        return this;
    }

    /**
     * The fill's granularity: its front moves in whole steps of {@code pixels} GUI pixels along the fill direction
     * (default 1), so 10 on a 100 px face shows 40 % filled for any value from 0.40 to 0.49.
     */
    @Incubating
    public ButtonComponent fillStep(int pixels) {
        this.fillStep = Math.max(1, pixels);
        return this;
    }

    /**
     * The fill's colour; 0, the default, takes the palette's accent, the colour of every {@link ProgressComponent},
     * so a button that fills reads as the theme's progress bar.
     */
    @Incubating
    public ButtonComponent fillColor(int color) {
        this.fillColor = color;
        return this;
    }

    /** Lets the player hover and click the button while it fills, for a Cancel; off by default. */
    @Incubating
    public ButtonComponent clickableWhileFilling(boolean value) {
        this.clickableWhileFilling = value;
        return this;
    }

    private boolean held() {
        return filling() && !this.clickableWhileFilling;
    }

    private void chase() {
        long now = clock().getAsLong();
        long dt = this.fillTime == 0 ? -1 : now - this.fillTime;
        this.fillTime = now;
        if (this.busy) {
            if (!reducedMotion()) {
                Redraw.ask();
            }
            return;
        }
        if (reducedMotion()) {
            this.shown = this.target;
            return;
        }
        if (dt > 0) {
            float stepBy = this.fillSpeed * Maths.clamp(dt, 0L, 250L) / 1000F;
            this.shown = this.shown < this.target ? Math.min(this.target, this.shown + stepBy)
                    : Math.max(this.target, this.shown - stepBy);
        }
        if (this.shown != this.target) {
            Redraw.ask();
        }
    }

    private static boolean sameHue(int a, int b) {
        for (int shift = 0; shift <= 16; shift += 8) {
            if (Math.abs(((a >> shift) & 0xFF) - ((b >> shift) & 0xFF)) >= 48) {
                return false;
            }
        }
        return true;
    }

    private int[][] fillSpans(int x0, int fw, int fh, int outerH, float value) {
        FillFront front = this.front;
        if (front == null || this.frontW != fw || this.frontH != fh || this.frontAngle != this.fillAngle) {
            front = this.front = new FillFront(fw, fh, this.fillAngle);
            this.frontW = fw;
            this.frontH = fh;
            this.frontAngle = this.fillAngle;
        }
        double lo;
        double hi;
        if (this.busy && filling()) {
            int band = Math.max(this.fillStep, (int) Math.round(front.length / 3D / this.fillStep) * this.fillStep);
            double travel = front.length + band;
            double at;
            if (reducedMotion()) {
                at = (front.length + band) / 2D;
            } else {
                long period = Math.max(1L, Math.round(1000D * (1D + 1D / 3D) / this.fillSpeed));
                at = Math.floorMod(clock().getAsLong(), period) * travel / period;
            }
            hi = Math.floor(at / this.fillStep) * this.fillStep;
            lo = hi - band;
        } else {
            lo = -1D;
            hi = front.front(value, this.fillStep);
        }
        int[][] spans = this.spanRows;
        if (spans == null || spans.length != fh) {
            spans = this.spanRows = new int[fh][2];
        }
        for (int row = 0; row < fh; row++) {
            int inset = Math.min(fw / 2, FillFront.faceInset(this.fillCorner, outerH, row + FACE_INSET, FACE_INSET) - FACE_INSET);
            int[] s = spans[row];
            front.spanInto(row, inset, fw - inset, lo, hi, s);
            s[0] += x0;
            s[1] += x0;
        }
        return spans;
    }

    private static final int FACE_INSET = 2;
    private int fillCorner;
    private FillFront front;
    private int frontW;
    private int frontH;
    private float frontAngle;
    private int[][] spanRows;

    private IconArt spinning(IconArt art) {
        if (!this.loading || !(art instanceof Glyph glyph) || reducedMotion()) {
            return art;
        }
        if (this.spinOf != art) {
            this.spin = new Glyph[]{glyph, glyph.turned(1), glyph.turned(2), glyph.turned(3)};
            this.spinOf = art;
        }
        return this.spin[(int) (clock().getAsLong() / SPIN_MS % 4)];
    }

    public ButtonComponent content(Content content) {
        this.content = content;
        return this;
    }

    public ButtonComponent style(Style style) {
        this.style = style;
        return this;
    }

    /**
     * A face colour of its own instead of the role's: the hover lifts it 10 % toward white and the label
     * takes whichever text colour reads on it. 0 goes back to the role's face.
     */
    public ButtonComponent tint(int color) {
        this.tint = color;
        return this;
    }

    /** The standard height of a labelled button, in GUI pixels; a style whose lip needs more uses {@link #minLabelHeight}. */
    public static final int CONTROL_HEIGHT = 20;

    /**
     * A small face (16 px square is the intended size) carrying one or two letters or an icon: it takes the
     * frame family's icon-button plate, whose lip is shallower than a labelled button's, so the glyphs sit on the face.
     */
    @Incubating
    public ButtonComponent compact(boolean value) {
        this.compact = value;
        return this;
    }

    private boolean titleLabel;

    /**
     * On: the label of a primary action ("DONE", "SAVE") is drawn with the theme's {@link FrameStyle#titleFont()
     * title font} when the theme names one and the label fits; otherwise, and while a fill, hold or cooldown shows,
     * the body font. Off by default.
     */
    @Incubating
    public ButtonComponent titleLabel(boolean value) {
        this.titleLabel = value;
        return this;
    }

    @Incubating
    public static ButtonComponent small(Box box, String label, Runnable action) {
        return new ButtonComponent(box, label, action).compact(true);
    }

    /**
     * Lays {@code buttons} side by side across {@code row}, {@code gap} apart: each first gets the width its icon and
     * label need, then the room left is shared evenly, so a long label ("Open folder") is never cut while short ones
     * still fill the row. Only when the labels together need more than the row do all shrink, in proportion.
     */
    @Incubating
    public static void fitRow(Box row, int gap, ButtonComponent... buttons) {
        int n = buttons.length;
        if (n == 0) {
            return;
        }
        int[] need = new int[n];
        int total = 0;
        for (int i = 0; i < n; i++) {
            ButtonComponent b = buttons[i];
            boolean labelled = b.label != null && !b.label.isEmpty();
            int icon = b.themeIcon != null ? ItemArt.MARK : b.icon != null ? b.icon.width() : 0;
            need[i] = 10 + (labelled ? TextMeasure.width(b.label) : 0) + (icon > 0 ? icon + (labelled ? 3 : 0) : 0);
            total += need[i];
        }
        int room = row.w() - gap * (n - 1);
        int x = row.x();
        for (int i = 0; i < n; i++) {
            int w = total <= room ? need[i] + (room - total) / n + (i < (room - total) % n ? 1 : 0)
                    : Math.max(1, need[i] * room / Math.max(1, total));
            ButtonComponent b = buttons[i];
            b.x = x;
            b.y = row.y();
            b.w = w;
            b.h = row.h();
            x += w + gap;
        }
    }

    /** One state of a {@link #modes} button: its label and the face colour it wears ({@link #tint}; 0 keeps the role's). */
    @Incubating
    public record Mode(String label, int tint) {
    }

    /**
     * A button that cycles through {@code modes}, wearing each one's label and tint: a left click or the keyboard
     * goes to the next, a right click to the previous, and {@code onChange} gets the new index.
     */
    @Incubating
    public static ButtonComponent modes(Box box, List<Mode> modes, int index, IntConsumer onChange) {
        int n = modes.size();
        int[] at = {Math.floorMod(index, n)};
        ButtonComponent[] self = new ButtonComponent[1];
        self[0] = new ButtonComponent(box, modes.get(at[0]).label(), button -> {
            at[0] = Math.floorMod(at[0] + (button == 1 ? -1 : 1), n);
            Mode mode = modes.get(at[0]);
            self[0].label = mode.label();
            self[0].tint = mode.tint();
            onChange.accept(at[0]);
        });
        self[0].tint = modes.get(at[0]).tint();
        return self[0];
    }

    public ButtonComponent role(Role role) {
        this.role = role;
        return this;
    }

    /**
     * How much of the family's plate the button wears at rest, 0 to 1: 0 is flat, no face, edge or lip (a
     * {@link Style#GHOST}), 1 the full plate (a {@link Style#RAISED}). In between, the whole plate (face, bevel,
     * lip, outline) shows as one layer at that opacity over what lies under it, so 0.5 is half the family's own
     * relief in every theme. Hover carries it to 1; layout and label place do not change with it. Once set, it
     * wins over the style's 0 or 1; a {@link #role} other than destructive keeps 1.
     */
    @Incubating
    public ButtonComponent relief(float value) {
        this.relief = Maths.clamp(value, 0F, 1F);
        return this;
    }

    /** The relief the button wears at rest: {@link #relief(float)}, else 0 for a ghost and 1 for the others. */
    @Incubating
    public float relief() {
        return !Float.isNaN(this.relief) ? this.relief : this.style == Style.GHOST ? 0F : 1F;
    }

    public ButtonComponent selected(boolean value) {
        this.selected = value;
        return this;
    }

    public ButtonComponent active(boolean value) {
        super.active(value);
        return this;
    }

    @Override
    public ButtonComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    @Override
    @Incubating
    public ButtonComponent disabled(boolean on, String... reason) {
        super.disabled(on, reason);
        return this;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        if (filling()) {
            chase();
        }
        if (this.holdMs > 0) {
            holdTick();
        }
        float hov = held() ? 0F : this.hoverAnim;
        if (this.cursorSeen && !this.cursorOn) {
            this.armedAt = -1;
        }
        this.cursorSeen = this.cursorOn;
        boolean armed = armed();
        if (armed) {
            Redraw.ask();
        }
        Role role = armed ? Role.DESTRUCTIVE : this.selected ? null : this.role;
        Style shown = this.selected ? Style.RAISED : role == Role.HERO || role == Role.PRIMARY ? Style.PRIMARY
                : role == Role.SECONDARY ? Style.RAISED : this.style;
        float rest = this.selected || role == Role.HERO || role == Role.PRIMARY || role == Role.SECONDARY ? 1F : relief();
        float strength = rest + (1F - rest) * hov;
        int base;
        int hover;
        int textColor;
        switch (shown) {
            case PRIMARY -> {
                base = p.primary();
                hover = p.primaryHover();
                textColor = p.primaryText();
            }
            default -> {
                base = p.raised();
                hover = p.raisedHover();
                textColor = Shapes.textFor(p, p.raisedText(), base);
            }
        }
        if (this.selected) {
            base = theme.frame().selectedFace(p, 0F);
            hover = theme.frame().selectedFace(p, 1F);
            textColor = Shapes.textOn(p, theme.frame().selectedFace(p, hov));
        }
        if (role == Role.DESTRUCTIVE) {
            base = p.destructive();
            hover = p.destructiveHover();
            textColor = p.destructiveText();
        }
        int tint = this.failed ? p.bad() : this.tint;
        if (tint != 0 && !this.selected) {
            base = tint;
            hover = Shapes.mix(tint, 0xFFFFFFFF, 0.10F);
            textColor = Shapes.textOn(p, Shapes.mix(base, hover, hov));
        }
        int color = Shapes.mix(base, hover, hov);
        boolean down = this.active() && this.pressed && hovered;
        boolean bouncy = motion() == MotionStyle.BOUNCY;
        int squash = 0;
        if (bouncy && this.active()) {
            long since = this.releasedAt < 0 ? -1 : clock().getAsLong() - this.releasedAt;
            squash = down ? 1 : since < 0 ? 0 : Bounce.pop(since);
        }
        FrameStyle frame = this.compact || this.label == null || this.label.isEmpty() ? theme.frame().iconStyle() : theme.frame();
        int lip = frame.buttonLip(this.h);
        int travel = lip > 0 ? Math.min(lip, frame.pressTravel()) : frame.pressTravel();
        int selectedTravel = lip > 0 ? Math.min(lip, frame.selectedTravel()) : frame.selectedTravel();
        int sunk = -1;
        if (frame.pressMs() > 0 && !bouncy && !this.selected) {
            long now = clock().getAsLong();
            long dt = this.pressTime == 0 ? -1 : now - this.pressTime;
            this.pressTime = now;
            float ms = frame.pressMs() * (role == null ? 1F : role.pressWeight());
            float step = reducedMotion() || dt < 0 ? 1F : Maths.clamp(dt, 0L, 250L) / ms;
            this.pressAnim = down ? Math.min(1F, this.pressAnim + step) : Math.max(0F, this.pressAnim - step);
            sunk = Math.round(this.pressAnim * travel);
        }
        int py = this.y + squash;
        int ph = this.h - squash;
        FrameStyle face = frame;
        int w = this.w;
        int h = this.h;
        float shownAt = 1F;
        if (!this.active()) {
            if (frame.buttonLip(h) > 0 || !FrameStyle.bleedOf(frame).equals(Insets.NONE)) {
                if (rest >= 1F) {
                    frame.button(d, p, this.x, this.y, w, h, role, p.disabled(), Shapes.Relief.RAISED);
                } else {
                    shownAt = Faded.draw(d, this.x, this.y, rest, Arrays.asList("off", frame, p, w, h, role),
                            r -> face.button(r, p, 0, 0, w, h, role, p.disabled(), Shapes.Relief.RAISED));
                }
            } else if (rest >= 1F) {
                frame.disabledButton(d, p, this.x, this.y, w, h);
            } else {
                shownAt = Faded.draw(d, this.x, this.y, rest, Arrays.asList("off-flat", frame, p, w, h),
                        r -> face.disabledButton(r, p, 0, 0, w, h));
            }
            int under = Shapes.mix(p.surface() | 0xFF000000, p.disabled(), shownAt);
            textColor = rest <= 0F ? Ink.disabled(p, p.surface()) : rest >= 1F ? Ink.disabled(p, p.disabled())
                    : Ink.readable(p.disabledText(), under, Ink.MARK);
        } else if (sunk >= 0) {
            int depth = sunk;
            if (strength >= 1F) {
                frame.button(d, p, this.x, py, w, ph, role, color, Shapes.Relief.RAISED, depth);
            } else {
                shownAt = Faded.draw(d, this.x, py, strength, Arrays.asList("sunk", frame, p, w, ph, role, color, depth),
                        r -> face.button(r, p, 0, 0, w, ph, role, color, Shapes.Relief.RAISED, depth));
            }
        } else {
            Shapes.Relief relief = down ? Shapes.Relief.PRESSED
                    : this.selected ? theme.frame().selectedRelief() : Shapes.Relief.RAISED;
            if (strength >= 1F) {
                frame.button(d, p, this.x, py, w, ph, role, color, relief);
            } else {
                shownAt = Faded.draw(d, this.x, py, strength, Arrays.asList("plate", frame, p, w, ph, role, color, relief),
                        r -> face.button(r, p, 0, 0, w, ph, role, color, relief));
            }
        }
        if (this.active() && shownAt < 1F) {
            textColor = Shapes.textFor(p, shownAt < 0.5F ? p.text() : textColor,
                    Shapes.alpha(color, Math.round((color >>> 24) * shownAt)));
        }
        textColor = SkinStyle.buttonInk(frame, d, p, role, down || sunk > 0, this.active() ? color : p.disabled(), textColor);
        if (this.selected && this.active() && !down) {
            frame.selectedMark(d, p, this.x, py, this.w, ph, color);
        }
        int sink = bouncy ? squash : sunk >= 0 ? sunk : down ? travel : this.selected ? selectedTravel : 0;
        int shiftX = bouncy || !down ? 0 : frame.pressShiftX();
        IconArt drawnIcon = spinning(this.themeIcon != null ? theme.mark(this.themeIcon) : this.icon);
        float iconScale = drawnIcon == null ? 1F
                : drawnIcon.texels() > 1 ? ItemArt.scale(d, drawnIcon, Math.max(1, this.h - 4))
                : drawnIcon.height() <= this.h - 4 ? 1F
                : iconFit(d.pixelScale(), Math.max(1, this.h - 2), drawnIcon.height());
        int iconW = drawnIcon == null ? 0 : Math.round(drawnIcon.width() * iconScale);
        int iconH = drawnIcon == null ? 0 : Math.round(drawnIcon.height() * iconScale);
        int iconPart = drawnIcon == null ? 0 : iconW + (this.label != null && !this.label.isEmpty() ? 3 : 0);
        String text = armed ? this.confirmLabel : this.label;
        int capW = this.shortcut == null ? 0 : d.width(this.shortcut) + 3;
        int capPart = capW == 0 ? 0 : capW + (iconPart > 0 || (text != null && !text.isEmpty()) ? 4 : 0);
        int room = this.w - 6 - iconPart - capPart;
        float scale = 1F;
        int textWidth = 0;
        TitleFont titleFont = this.titleLabel && text != null && !text.isEmpty()
                && !(filling() || this.holdShown > 0F || this.finished || this.cooldown > 0F) ? theme.frame().titleFont() : null;
        if (titleFont != null && titleFont.width(text) > room) {
            titleFont = null;
        }
        if (titleFont != null) {
            textWidth = titleFont.width(text);
        } else if (text != null && !text.isEmpty()) {
            scale = Math.min(this.maxScale, room / (float) Math.max(1, d.width(text)));
            if (scale < 0.75F) {
                scale = 0.75F;
                text = d.ellipsize(text, (int) (room / scale));
            }
            textWidth = Math.round(d.width(text) * scale);
        }
        int cx = this.x + shiftX + (this.w - iconPart - textWidth - capPart) / 2;
        int top = this.y + sink;
        int faceH = this.h - lip;
        int[][] spans = null;
        int faceTop = top + FACE_INSET;
        int fill = 0;
        boolean holding = !filling() && this.holdShown > 0F;
        boolean cooling = !filling() && !holding && !this.finished && this.cooldown > 0F;
        if ((filling() || holding || this.finished) && this.active() || cooling) {
            int faceBottom = Math.min(this.y + this.h, top + faceH) - FACE_INSET;
            int fw = this.w - 2 * FACE_INSET;
            int fh = faceBottom - faceTop;
            if (fw > 0 && fh > 0) {
                fill = cooling ? p.track() : this.fillColor != 0 ? this.fillColor : p.accent();
                // A fill too close to the face moves away from the label ink, not toward it: mixing with a white
                // label washed the accent out. A fill of another hue than the face already shows and keeps its colour
                // (Vanilla's green on its grey button).
                int away = Shapes.luminance(textColor) >= 0.5D ? 0xFF000000 : 0xFFFFFFFF;
                for (int step = 0; step < 5 && sameHue(fill, color) && Shapes.contrast(fill | 0xFF000000, color | 0xFF000000) < 1.5D; step++) {
                    fill = Shapes.mix(fill, away, 0.12F);
                }
                this.fillCorner = frame.buttonCorner();
                spans = fillSpans(this.x + FACE_INSET, fw, fh, this.y + this.h - top, cooling ? this.cooldown : holding ? this.holdShown : this.finished && !filling() ? 1F : this.shown);
                int outerH = this.y + this.h - top;
                for (int row = 0; row < fh; row++) {
                    int end = row + 1;
                    while (end < fh && Arrays.equals(spans[end], spans[row])) {
                        end++;
                    }
                    if (spans[row][0] < spans[row][1]) {
                        int inset = Math.min(fw / 2, FillFront.faceInset(this.fillCorner, outerH, row + FACE_INSET, FACE_INSET) - FACE_INSET);
                        int left = spans[row][0] <= this.x + FACE_INSET + inset ? this.x : spans[row][0];
                        int right = spans[row][1] >= this.x + FACE_INSET + fw - inset ? this.x + this.w : spans[row][1];
                        d.scissor(left, row == 0 ? Math.min(py, this.y) : faceTop + row, right, end == fh ? this.y + this.h : faceTop + end);
                        if (sunk >= 0) {
                            frame.button(d, p, this.x, py, this.w, ph, role, fill, Shapes.Relief.RAISED, sunk);
                        } else {
                            frame.button(d, p, this.x, py, this.w, ph, role, fill,
                                    down ? Shapes.Relief.PRESSED : this.selected ? theme.frame().selectedRelief() : Shapes.Relief.RAISED);
                        }
                        d.endScissor();
                    }
                    row = end - 1;
                }
            }
        }
        d.scissor(this.x + 1, top + 1, this.x + this.w - 1, Math.min(this.y + this.h, top + faceH) - 1);
        if (drawnIcon != null) {
            int iconY = textWidth == 0 || iconScale < 1F ? top + (faceH - iconH) / 2
                    : Draw.iconTop(top + (faceH - 8) / 2, iconH);
            if (iconScale < 1F) {
                d.push(cx, iconY, iconScale);
                drawnIcon.draw(d, 0, 0, textColor, this.active() ? 1F : 0.55F);
                d.pop();
            } else {
                drawnIcon.draw(d, cx, iconY, textColor, this.active() ? 1F : 0.55F);
            }
            cx += iconPart;
        }
        if (this.content != null) {
            this.content.draw(d, this.x + shiftX, top, this.w, faceH, textColor);
        }
        d.endScissor();
        if (text != null && !text.isEmpty()) {
            d.scissor(this.x + 1, this.y, this.x + this.w - 1, this.y + this.h);
            float glyphH = 8 * scale;
            float ty = top + (faceH - glyphH) / 2F - (scale < 1F ? 0.5F : 0F);
            ty = Math.max(this.y, Math.min(ty, this.y + this.h - glyphH));
            if (titleFont != null) {
                titleFont.draw(d, text, cx, top + (faceH - titleFont.capHeight() + 1) / 2, textColor);
            } else if (spans == null) {
                label(d, text, cx, ty, scale, textColor);
            } else {
                labelOverFill(d, text, cx, ty, scale, faceInk(p, textColor, color), fillInk(p, textColor, fill, color), spans, faceTop);
            }
            d.endScissor();
        }
        if (capW > 0) {
            drawShortcut(d, cx + textWidth + (capPart - capW), top, faceH, capW, textColor);
        }
    }

    private void drawShortcut(Draw d, int left, int top, int faceH, int capW, int ink) {
        int capH = Math.min(11, Math.max(9, faceH - 4));
        int cy = top + (faceH - capH) / 2;
        int right = Math.min(left + capW, this.x + this.w - 3);
        if (right - left < 6) {
            return;
        }
        int edge = Shapes.alpha(ink, (ink >>> 24) / 2);
        d.fill(left + 1, cy, right - 1, cy + 1, edge);
        d.fill(left + 1, cy + capH - 1, right - 1, cy + capH, edge);
        d.fill(left, cy + 1, left + 1, cy + capH - 1, edge);
        d.fill(right - 1, cy + 1, right, cy + capH - 1, edge);
        d.scissor(left + 1, cy, right - 1, cy + capH);
        d.text(this.shortcut, left + 2, cy + 1 + (capH - 9) / 2, ink);
        d.endScissor();
    }

    private static int faceInk(Palette p, int ink, int face) {
        return Shapes.contrast(ink, face | 0xFF000000) >= 3D ? ink : Shapes.textFor(p, ink, face);
    }

    private static int fillInk(Palette p, int ink, int fill, int face) {
        int under = over(p.surface() | 0xFF000000, face);
        int shown = over(under, fill);
        int kept = Shapes.readable(ink, shown);
        if (Shapes.contrast(kept, shown) >= 4.5D) {
            return kept;
        }
        int text = Shapes.textOn(p, shown);
        if (Shapes.contrast(text, shown) >= 4.5D) {
            return text;
        }
        return Shapes.contrast(0xFFFFFFFF, shown) >= Shapes.contrast(0xFF000000, shown) ? 0xFFFFFFFF : 0xFF000000;
    }

    private static int over(int back, int color) {
        return Shapes.mix(back, color | 0xFF000000, (color >>> 24) / 255F);
    }

    private static void label(Draw d, String text, int cx, float ty, float scale, int color) {
        if (scale < 1F) {
            d.push(cx, ty, scale);
            d.text(text, 0, 0, color);
            d.pop();
        } else {
            d.text(text, cx, (int) Math.floor(ty), color);
        }
    }

    private void labelOverFill(Draw d, String text, int cx, float ty, float scale, int ink, int fillInk,
                               int[][] spans, int faceTop) {
        int left = this.x + 1;
        int right = this.x + this.w - 1;
        int from = (int) Math.floor(ty);
        int to = (int) Math.ceil(ty + 9 * scale);
        int row = from;
        while (row < to) {
            int[] span = spanAt(spans, row - faceTop);
            int end = row + 1;
            while (end < to && Arrays.equals(spanAt(spans, end - faceTop), span)) {
                end++;
            }
            int a = Math.max(left, span[0]);
            int b = Math.min(right, span[1]);
            if (a < b) {
                d.scissor(a, row, b, end);
                label(d, text, cx, ty, scale, fillInk);
                d.endScissor();
                part(d, text, cx, ty, scale, ink, left, row, a, end);
                part(d, text, cx, ty, scale, ink, b, row, right, end);
            } else {
                part(d, text, cx, ty, scale, ink, left, row, right, end);
            }
            row = end;
        }
    }

    private static void part(Draw d, String text, int cx, float ty, float scale, int ink, int x0, int y0, int x1, int y1) {
        if (x0 < x1) {
            d.scissor(x0, y0, x1, y1);
            label(d, text, cx, ty, scale, ink);
            d.endScissor();
        }
    }

    private static final int[] NO_SPAN = {0, 0};

    private static int[] spanAt(int[][] spans, int row) {
        return row >= 0 && row < spans.length ? spans[row] : NO_SPAN;
    }

    public static int minLabelHeight(FrameStyle style) {
        int h = 9 + 2;
        while (h < 9 + 2 + style.buttonLip(h)) {
            h++;
        }
        return h;
    }

    static float iconFit(int guiScale, int room, int height) {
        if (guiScale <= 0) {
            return room / (float) height;
        }
        int pixels = Maths.clamp((long) Math.floor(guiScale * room / (double) height), 1, guiScale);
        return pixels / (float) guiScale;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active() || held() || !isOver(mx, my) || button > 1) {
            return false;
        }
        sound().press(this.role);
        this.pressed = true;
        if (this.holdMs > 0) {
            startHold(button, false);
        } else {
            fire(button);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (this.pressed) {
            this.releasedAt = clock().getAsLong();
        }
        if (this.keyHeldAt < 0) {
            this.holdStart = -1;
        }
        this.pressed = false;
        return false;
    }

    @Override
    protected boolean navigable() {
        return true;
    }

    @Override
    protected boolean activate() {
        if (!this.active() || held()) {
            return false;
        }
        if (this.holdMs > 0) {
            if (this.holdStart >= 0 && this.keyHeldAt >= 0) {
                this.keyHeldAt = clock().getAsLong();
                return true;
            }
            sound().press(this.role);
            startHold(0, true);
            return true;
        }
        if (this.confirmLabel != null) {
            // The host sends a held key's repeats as presses and no release: a press within KEY_GAP_MS of the last
            // one is the same key still down, so the confirming press has to come after a release.
            long now = clock().getAsLong();
            boolean repeat = this.confirmKeyAt >= 0 && now - this.confirmKeyAt <= KEY_GAP_MS;
            this.confirmKeyAt = now;
            if (repeat) {
                return true;
            }
        }
        sound().press(this.role);
        this.releasedAt = clock().getAsLong();
        fire(0);
        return true;
    }

    @Override
    protected Box focusBox(FrameStyle frame) {
        return FrameStyle.withBleed(frame, focusBox());
    }

    @Override
    protected boolean effectPressed() {
        return this.pressed;
    }

    @Override
    protected boolean effectSelected() {
        return this.selected;
    }

    @Override
    protected int focusCorner(FrameStyle frame) {
        return frame.buttonCorner();
    }
}
