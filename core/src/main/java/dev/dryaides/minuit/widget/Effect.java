package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Glide;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.Slide;
import dev.dryaides.minuit.theme.Palette;

/**
 * One effect a widget runs on a state, built by {@link Effects}: what it draws, how far, how long, how it eases.
 * Immutable; {@link #ms}, {@link #easing} and {@link #color} return a new one. Defaults: 90 ms,
 * {@link Glide.Easing#OUT_CUBIC}.
 */
public final class Effect {
    static final int DEFAULT_MS = 90;
    static final int VISIBLE_MS = 300;

    enum Kind {
        LIFT,
        TINT,
        FADE,
        SLIDE,
        OUTLINE,
        GLOW,
        GROW,
        SHAKE,
        PULSE
    }

    private final Kind kind;
    private final float amount;
    private final int ms;
    private final Glide.Easing easing;
    private final Slide side;
    private final Palette.Role role;

    Effect(Kind kind, float amount, int ms, Glide.Easing easing) {
        this(kind, amount, ms, easing, null, null);
    }

    Effect(Kind kind, float amount, int ms, Glide.Easing easing, Slide side) {
        this(kind, amount, ms, easing, side, null);
    }

    private Effect(Kind kind, float amount, int ms, Glide.Easing easing, Slide side, Palette.Role role) {
        this.side = side;
        this.kind = kind;
        this.amount = amount;
        this.ms = Math.max(0, ms);
        this.easing = easing == null ? Glide.Easing.OUT_CUBIC : easing;
        this.role = role;
    }

    /** The same effect over {@code ms} milliseconds; 0 shows its end state at once. */
    @Incubating
    public Effect ms(int ms) {
        return new Effect(this.kind, this.amount, ms, this.easing, this.side, this.role);
    }

    /** The same effect with another curve. */
    @Incubating
    public Effect easing(Glide.Easing easing) {
        return new Effect(this.kind, this.amount, this.ms, easing, this.side, this.role);
    }

    /** The same effect drawn in the palette's {@code role}; null for its own colour. Only an outline and a glow have one. */
    @Incubating
    public Effect color(Palette.Role role) {
        return new Effect(this.kind, this.amount, this.ms, this.easing, this.side, role);
    }

    /** The pixels it may draw outside the widget's box, per side. */
    @Incubating
    public Insets bleed() {
        int px = Math.round(this.amount);
        switch (this.kind) {
            case LIFT:
                return new Insets(px, 0, 0, px);
            case SLIDE:
                return new Insets(this.side.dirY() < 0 ? px : 0, this.side.dirX() < 0 ? px : 0,
                        this.side.dirX() > 0 ? px : 0, this.side.dirY() > 0 ? px : 0);
            case OUTLINE:
            case GLOW:
            case GROW:
            case PULSE:
                return new Insets(px, px, px, px);
            case SHAKE:
                return new Insets(0, px, px, 0);
            default:
                return Insets.NONE;
        }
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

    int color(Palette p) {
        return p.get(this.role == null ? Palette.Role.PRIMARY : this.role);
    }
}
