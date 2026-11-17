package dev.dryaides.minuit;

/**
 * One effect a widget runs on a state, built by {@link Effects}: what it draws, how far, how long, how it eases.
 * Immutable; {@link #ms} and {@link #easing} return a new one. Defaults: 90 ms, {@link Glide.Easing#OUT_CUBIC}.
 */
@Incubating
public final class Effect {
    static final int DEFAULT_MS = 90;

    enum Kind {
        LIFT,
        TINT,
        FADE,
        SLIDE
    }

    private final Kind kind;
    private final float amount;
    private final int ms;
    private final Glide.Easing easing;
    /** The side a slide comes from and goes back to; null for the other kinds. */
    private final Slide side;

    Effect(Kind kind, float amount, int ms, Glide.Easing easing) {
        this(kind, amount, ms, easing, null);
    }

    Effect(Kind kind, float amount, int ms, Glide.Easing easing, Slide side) {
        this.side = side;
        this.kind = kind;
        this.amount = amount;
        this.ms = Math.max(0, ms);
        this.easing = easing == null ? Glide.Easing.OUT_CUBIC : easing;
    }

    /** The same effect over {@code ms} milliseconds; 0 shows its end state at once. */
    @Incubating
    public Effect ms(int ms) {
        return new Effect(this.kind, this.amount, ms, this.easing, this.side);
    }

    /** The same effect with another curve. */
    @Incubating
    public Effect easing(Glide.Easing easing) {
        return new Effect(this.kind, this.amount, this.ms, easing, this.side);
    }

    /** The pixels it may draw outside the widget's box, per side. */
    @Incubating
    public Insets bleed() {
        if (this.kind == Kind.LIFT) {
            int px = Math.round(this.amount);
            return new Insets(px, 0, 0, px);
        }
        if (this.kind == Kind.SLIDE) {
            int px = Math.round(this.amount);
            return new Insets(this.side.dirY() < 0 ? px : 0, this.side.dirX() < 0 ? px : 0,
                    this.side.dirX() > 0 ? px : 0, this.side.dirY() > 0 ? px : 0);
        }
        return Insets.NONE;
    }

    int bleedTop() {
        return this.kind == Kind.LIFT ? Math.round(this.amount) : 0;
    }

    int bleedBottom() {
        return bleedTop();
    }

    Kind kind() {
        return this.kind;
    }

    float amount() {
        return this.amount;
    }

    int ms() {
        return this.ms;
    }

    Slide side() {
        return this.side;
    }

    Glide.Easing easing() {
        return this.easing;
    }
}
