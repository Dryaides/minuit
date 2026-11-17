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

    public ProgressComponent(Box box) {
        super(box);
    }

    /** Sets {@link #restColor}; with {@code fraction} below 0 the whole bar shows the rest colour. */
    @Incubating
    public ProgressComponent split(int restColor) {
        this.restColor = restColor;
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

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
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
        if (this.fraction >= 0) {
            theme.frame().bar(d, p, this.x, this.y, this.w, this.h, this.fraction, fill);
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
