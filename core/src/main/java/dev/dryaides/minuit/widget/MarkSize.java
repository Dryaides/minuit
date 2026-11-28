package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;

/**
 * Which drawing of a kit mark (check, arrow, caret, close cross) a widget uses: the 9x9 glyph or the 16x16 drawing.
 * The choice follows the room the row gives, never the GUI scale, so a place shows the same drawing at every scale.
 * Set per widget with {@link BaseComponent#markSize}.
 */
@Incubating
public enum MarkSize {
    /** The 16x16 drawing in rows of {@link #LARGE_ROW} GUI px or more, the 9x9 glyph in thinner rows. */
    AUTO,
    /** Always the 9x9 glyph. */
    SMALL,
    /** Always the 16x16 drawing, shrunk to the row less 2 px in a row under {@link #LARGE_ROW}. */
    LARGE;

    /** The thinnest row that holds the 16x16 drawing unshrunk with a pixel above and below. */
    public static final int LARGE_ROW = 18;

    /** Whether a row {@code row} GUI px tall takes the 16x16 drawing. */
    public boolean large(int row) {
        return this == LARGE || this == AUTO && row >= LARGE_ROW;
    }
}
