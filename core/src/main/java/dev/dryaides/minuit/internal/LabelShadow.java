package dev.dryaides.minuit.internal;

/**
 * The ink of the button or slider label being drawn, 0 outside one: the label mixins set it around the game's
 * label draw, and {@code PanelTextMixin} reads it where the text's shadow flag is decided.
 */
public final class LabelShadow {
    public static int ink;

    private LabelShadow() {
    }
}
