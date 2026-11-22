package dev.dryaides.minuit;

/**
 * A progress bar. A negative fraction means "working, no measure": a block slides along the track
 * instead of pretending to know how far it got. It runs in from beyond the left end and out past the
 * right end, clipped by the track, one pass every {@link #SLIDE_MS} ms on whole pixels; with
 * {@link MotionStyle#NONE} it rests in the middle.
 */
public class ProgressComponent extends BaseComponent {

    /** One pass of the block, entry to exit. Before 2026-10 it moved 0.02 of the track per drawn frame (about 0.8 s at 60 fps). */
    public static final long SLIDE_MS = 2500;

    public float fraction = -1;
    public int color;
    /** When set, the fill colour follows {@link #fraction} and wins over {@link #color}; a sliding block takes it at 0. */
    public FillColor fillColor;
    /**
     * When set, the part past {@link #fraction} fills in this colour instead of showing the empty track: one
     * value split in two, such as likes in {@code good} against dislikes in {@code bad}. 0 keeps the track.
     */
    public int restColor;
    private BarTrail trail;
    private int segments = 1;
    private int segmentGap = 2;
    private final BarLook look = new BarLook();

    public ProgressComponent(Box box) {
        super(box);
    }

    /** Sets {@link #restColor}; with {@code fraction} below 0 the whole bar shows the rest colour. */
    @Incubating
    public ProgressComponent split(int restColor) {
        this.restColor = restColor;
        return this;
    }

    /**
     * Keeps the part just lost in a paler shade and drains it after a short delay, as a health bar after a hit; the
     * player's motion setting "none" shows the new value at once. Only a measured bar with no {@link #restColor}.
     */
    @Incubating
    public ProgressComponent lossTrail(boolean on) {
        this.trail = on ? new BarTrail(Math.max(0F, Math.min(1F, this.fraction))) : null;
        return this;
    }

    /** Sets {@link #fraction}: 0 to 1, below 0 a sliding block for a wait of unknown length. */
    @Incubating
    public ProgressComponent fraction(float fraction) {
        this.fraction = fraction;
        return this;
    }

    @Incubating
    public float fraction() {
        return this.fraction;
    }

    /** Sets {@link #color}. */
    @Incubating
    public ProgressComponent color(int color) {
        this.color = color;
        return this;
    }

    @Incubating
    public int color() {
        return this.color;
    }

    /** Sets {@link #fillColor}. */
    @Incubating
    public ProgressComponent fillColor(FillColor fillColor) {
        this.fillColor = fillColor;
        return this;
    }

    @Incubating
    public FillColor fillColor() {
        return this.fillColor;
    }

    /** Sets {@link #restColor}, as {@link #split} does. */
    @Incubating
    public ProgressComponent restColor(int restColor) {
        this.restColor = restColor;
        return this;
    }

    @Incubating
    public int restColor() {
        return this.restColor;
    }

    /**
     * Cuts a measured bar into {@code count} equal segments with {@code gap} pixels between them, each drawn as a
     * bar of its own: a charge meter, the steps of a ritual. The value fills them left to right, the last reached
     * one in part. 1 is the plain bar. A sliding block, {@link #split} and {@link #lossTrail} keep the plain bar.
     */
    @Incubating
    public ProgressComponent segments(int count, int gap) {
        this.segments = Math.max(1, count);
        this.segmentGap = Math.max(0, gap);
        return this;
    }

    /** As {@link #segments(int, int)} with a 2 pixel gap. */
    @Incubating
    public ProgressComponent segments(int count) {
        return segments(count, 2);
    }

    @Incubating
    public int segments() {
        return this.segments;
    }

    /**
     * Marks the part of the track from {@code from} to {@code to} (fractions of the bar, 0 to 1) as out of reach: it
     * shows the empty track with {@link #lockedPattern} over it, and the value's fill stops at {@code from} when it
     * would cross it. A measured bar, segmented or not, with no {@link #restColor}. {@code from >= to} clears it.
     */
    @Incubating
    public ProgressComponent locked(float from, float to) {
        this.look.locked(from, to);
        return this;
    }

    /** The pattern of the {@link #locked} range, {@link FillPattern#HATCH} by default. */
    @Incubating
    public ProgressComponent lockedPattern(FillPattern pattern) {
        this.look.pattern(pattern);
        return this;
    }

    /** The pattern's ink; 0, the default, takes {@link FillPattern#ink}. */
    @Incubating
    public ProgressComponent lockedInk(int ink) {
        this.look.lockInk = ink;
        return this;
    }

    /**
     * The colour of the empty part of the track, in place of the theme's own; 0, the default, keeps the theme's. The
     * family still draws the track with its own shape and bevel. It also sets the default ink of a {@link #locked}
     * range, which follows the track drawn. Wins over {@link #trackShade}.
     */
    @Incubating
    public ProgressComponent trackColor(int argb) {
        this.look.trackColor = argb;
        return this;
    }

    @Incubating
    public int trackColor() {
        return this.look.trackColor;
    }

    /** Darkens the theme's own track colour by {@code amount}, 0 (unchanged, the default) to 1 (black), so it follows any theme. */
    @Incubating
    public ProgressComponent trackShade(float amount) {
        this.look.shade(amount);
        return this;
    }

    @Incubating
    public float trackShade() {
        return this.look.trackShade;
    }

    /** The palette the bar draws with: the theme's, with the track swapped when {@link #trackColor} or {@link #trackShade} is set. */
    Palette barPalette(Palette p) {
        return this.look.palette(p);
    }

    /** The value the fill shows: {@code value}, stopped at the {@link #locked} range when it would cross it. */
    float reach(float value) {
        return this.look.reach(value);
    }

    private void lockedRange(Draw d, Palette p, int bx, int bw, int part, int parts) {
        this.look.paint(d, p, bx, this.y, bw, this.h, part, parts, this.x, this.y);
    }

    /** The x and width of segment {@code index} in a bar from {@code x}, {@code w} wide: spare pixels go to the first segments. */
    static int[] segment(int x, int w, int count, int gap, int index) {
        int room = w - gap * (count - 1);
        int base = room / count;
        int spare = room - base * count;
        int sx = x + index * (base + gap) + Math.min(index, spare);
        return new int[] {sx, base + (index < spare ? 1 : 0)};
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = barPalette(theme.palette());
        int fill = this.fillColor != null ? this.fillColor.color(Math.max(0F, this.fraction), p)
                : this.color != 0 ? this.color : p.accent();
        if (this.restColor != 0) {
            theme.frame().bar(d, p, this.x, this.y, this.w, this.h, 1F, this.restColor);
            int cut = this.x + Math.round(Math.max(0F, Math.min(1F, this.fraction)) * this.w);
            if (cut > this.x) {
                d.scissor(this.x, this.y, cut, this.y + this.h);
                theme.frame().bar(d, p, this.x, this.y, this.w, this.h, 1F, fill);
                d.endScissor();
            }
            return;
        }
        if (this.fraction >= 0 && this.trail != null) {
            long now = clock().getAsLong();
            float value = reach(Math.min(1F, this.fraction));
            this.trail.set(value, now, motion());
            theme.frame().bar(d, p, this.x, this.y, this.w, this.h, value, fill, this.trail.at(now, motion()),
                    BarTrail.shade(p, fill));
            lockedRange(d, p, this.x, this.w, 0, 1);
            return;
        }
        if (this.fraction >= 0 && this.segments > 1 && this.w - this.segmentGap * (this.segments - 1) >= this.segments * 3) {
            float value = reach(Math.min(1F, this.fraction)) * this.segments;
            for (int i = 0; i < this.segments; i++) {
                int[] at = segment(this.x, this.w, this.segments, this.segmentGap, i);
                theme.frame().bar(d, p, at[0], this.y, at[1], this.h, Math.max(0F, Math.min(1F, value - i)), fill);
                lockedRange(d, p, at[0], at[1], i, this.segments);
            }
            return;
        }
        if (this.fraction >= 0) {
            theme.frame().bar(d, p, this.x, this.y, this.w, this.h, reach(this.fraction), fill);
            lockedRange(d, p, this.x, this.w, 0, 1);
            return;
        }
        theme.frame().bar(d, p, this.x, this.y, this.w, this.h, 0F, fill);
        int block = Math.max(6, this.w / 5);
        int travel = this.w - 2 + block;
        int bx = motion() == MotionStyle.NONE ? this.x + (this.w - block) / 2
                : this.x + 1 - block + (int) (Math.floorMod(clock().getAsLong(), SLIDE_MS) * travel / SLIDE_MS);
        d.scissor(this.x + 1, this.y + 1, this.x + this.w - 1, this.y + this.h - 1);
        Shapes.rounded(d, bx, this.y + 1, block, this.h - 2, Math.max(0, Math.min(2, (this.h - 2) / 2)), fill);
        d.endScissor();
    }
}
