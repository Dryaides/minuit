package dev.dryaides.minuit;

/** The effects a widget can run on a state; see {@link BaseComponent#effect}. */
@Incubating
public final class Effects {
    private Effects() {
    }

    /**
     * The widget's face rises {@code px} whole pixels over the family's drop shadow at its resting box. Its layout box
     * stays where it is. On {@link On#HOVER} it drops back while a press is held.
     */
    @Incubating
    public static Effect lift(int px) {
        return new Effect(Effect.Kind.LIFT, Math.max(0, px), Effect.DEFAULT_MS, Glide.Easing.OUT_CUBIC);
    }

    /**
     * A wash of the palette's text colour in the family's plate shape, 1 px inside the box, at {@code strength} (1 is a
     * hovered row's wash). It comes in over its time each time the state starts and goes at once when it ends. Of two
     * tints shown at once, the stronger is drawn.
     */
    @Incubating
    public static Effect tint(float strength) {
        return new Effect(Effect.Kind.TINT, Math.max(0F, strength), Effect.DEFAULT_MS, Glide.Easing.OUT_CUBIC);
    }

    /**
     * For {@link On#APPEAR} and {@link On#DISAPPEAR}: the whole widget fades in from nothing, or out to nothing, through
     * {@link Draw#pushAlpha}. Items and entities inside it draw opaque throughout.
     */
    @Incubating
    public static Effect fade() {
        return new Effect(Effect.Kind.FADE, 1F, Effect.DEFAULT_MS, Glide.Easing.OUT_CUBIC);
    }

    /**
     * For {@link On#APPEAR} and {@link On#DISAPPEAR}: the widget comes in from {@code px} whole pixels toward
     * {@code from}, or goes back there, on a {@link Glide}. With {@link #fade} in the same call both share one clock,
     * the longer of the two times and the first one's curve.
     */
    @Incubating
    public static Effect slide(Slide from, int px) {
        return new Effect(Effect.Kind.SLIDE, Math.max(0, px), Effect.DEFAULT_MS, Glide.Easing.OUT_CUBIC,
                from == null ? Slide.DOWN : from);
    }
}
