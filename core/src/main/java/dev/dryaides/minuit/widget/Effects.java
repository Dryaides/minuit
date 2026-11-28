package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Glide;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.Slide;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.FrameStyle;

/** The effects a widget can run on a state; see {@link BaseComponent#effect}. */
public final class Effects {
    private Effects() {
    }

    /**
     * The widget's face rises {@code px} whole pixels over the family's drop shadow at its resting box. Its layout box
     * stays where it is. On {@link On#HOVER} it drops back while a press is held. Under {@link MotionStyle#BOUNCY} a
     * rise swings 1 px past its end and back.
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
     * A line {@code px} whole pixels wide around the widget, outside its box, in the family's
     * {@link FrameStyle#ringAround} shape, in the primary colour unless {@link Effect#color} names another. It fades
     * in and out over its time. Bleed: px on each side. Of two outlines shown at once, the wider is drawn.
     */
    @Incubating
    public static Effect outline(int px) {
        return new Effect(Effect.Kind.OUTLINE, Math.max(0, px), Effect.DEFAULT_MS, Glide.Easing.OUT_CUBIC);
    }

    /**
     * A light {@code px} whole pixels deep around the widget, in the family's {@link FrameStyle#ringAround} shape,
     * strongest at the box and fainter on each row outward; primary colour unless {@link Effect#color} names another.
     * It fades in and out over its time. Bleed: px on each side.
     */
    @Incubating
    public static Effect glow(int px) {
        return new Effect(Effect.Kind.GLOW, Math.max(0, px), Effect.DEFAULT_MS, Glide.Easing.OUT_CUBIC);
    }

    /**
     * The widget's frame drawn {@code px} whole pixels larger on each side; its words, icons and pictures keep their
     * size and place. Only a widget that draws its frame in {@link BaseComponent#effectFrameBox} grows (the card does;
     * a cell of a grid or a list does not). Under {@link MotionStyle#BOUNCY} it swings 1 px past and back. Bleed: px
     * on each side.
     */
    @Incubating
    public static Effect grow(int px) {
        return new Effect(Effect.Kind.GROW, Math.max(0, px), Effect.DEFAULT_MS, Glide.Easing.OUT_CUBIC);
    }

    /**
     * For {@link BaseComponent#fire}: the widget shakes sideways in whole pixels, {@code px} right, {@code px} left,
     * 1 right, then rests, in four equal steps over its time (240 ms by default). Under {@link MotionStyle#NONE} it
     * stays still and shows a 1 px outline in the palette's bad colour for that time instead. Bleed: px left and right.
     */
    @Incubating
    public static Effect shake(int px) {
        return new Effect(Effect.Kind.SHAKE, Math.max(1, px), SHAKE_MS, Glide.Easing.LINEAR);
    }

    /**
     * For {@link BaseComponent#fire}: a 1 px ring in the family's {@link FrameStyle#ringAround} shape leaves the box,
     * grows to {@code px} pixels out and fades over its time (450 ms by default, as a badge's pulse), in the primary
     * colour unless {@link Effect#color} names another. Nothing under {@link MotionStyle#NONE}. Bleed: px on each side.
     * {@link #glow} fired the same way shows at full and fades out over its time.
     */
    @Incubating
    public static Effect pulse(int px) {
        return new Effect(Effect.Kind.PULSE, Math.max(1, px), PULSE_MS, Glide.Easing.OUT_CUBIC);
    }

    private static final int SHAKE_MS = 240;
    private static final int PULSE_MS = 450;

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
