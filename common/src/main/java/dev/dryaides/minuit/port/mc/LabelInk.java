package dev.dryaides.minuit.port.mc;

/**
 * A widget's label collector that writes in a set ink instead of the game's white ({@code WidgetLabelInkMixin}).
 * Not API.
 */
public interface LabelInk {

    /** Writes the collector's text in {@code argb}'s colour, its own alpha kept; 0 keeps the game's white. */
    void minuit$ink(int argb);
}
