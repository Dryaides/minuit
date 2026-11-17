package dev.dryaides.minuit;

/**
 * Heading levels as theme tokens: the theme's {@link FrameStyle} decides each level's ink and style, so headings
 * drawn through this enum follow the family the player picked.
 *
 * <pre>{@code
 * int w = Heading.SECTION.draw(d, theme, "Audio", x, y);
 * Heading.SUBSECTION.draw(d, theme, "Input device", x, y + 12);
 * }</pre>
 */
@Incubating
public enum Heading {
    /** A section of a page: bold body ink by default. */
    SECTION,
    /** A part of a section: plain secondary ink by default. */
    SUBSECTION;

    public int ink(Theme t) {
        return t.frame().headingInk(t.palette(), this);
    }

    /** {@link RichText#BOLD} and the other style flags of this level in {@code t}. */
    public int style(Theme t) {
        return t.frame().headingStyle(this);
    }

    public int width(Draw d, Theme t, String text) {
        return d.styledWidth(text, style(t));
    }

    /** Draws {@code text} at this level with its top left at ({@code x}, {@code y}); returns its width. */
    public int draw(Draw d, Theme t, String text, int x, int y) {
        int style = style(t);
        d.styled(text, x, y, ink(t), style);
        return d.styledWidth(text, style);
    }
}
