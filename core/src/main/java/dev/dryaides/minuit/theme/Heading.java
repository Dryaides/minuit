package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.RichText;
import dev.dryaides.minuit.widget.TextComponent;
import dev.dryaides.minuit.widget.TitleFont;

/**
 * Heading levels as theme tokens: the theme's {@link FrameStyle} decides each level's ink and style, so headings
 * drawn through this enum follow the family the player picked.
 *
 * <pre>{@code
 * int w = Heading.SECTION.draw(d, theme, "Audio", x, y);
 * Heading.SUBSECTION.draw(d, theme, "Input device", x, y + 12);
 * Heading.TITLE.draw(d, theme, "ENCHANTED ITEMS", x, y);   // the theme's title font, if it names one
 * }</pre>
 */
public enum Heading {
    /** A section of a page: bold body ink by default. */
    SECTION,
    /** A part of a section: plain secondary ink by default. */
    SUBSECTION,
    /**
     * A title above sections: the theme's {@link FrameStyle#titleFont() title font} at its own size (capital top at
     * the given y), or, in a theme with none, drawn exactly as {@link #SECTION}.
     */
    TITLE;

    /** The title font this level draws with in {@code t}, or null for the body font. */
    @Incubating
    public TitleFont font(Theme t) {
        return this == TITLE ? t.frame().titleFont() : null;
    }

    /** The height of one line of this level in {@code t}: the title font's line, else the body font's 9 px. */
    public int lineHeight(Theme t) {
        TitleFont f = font(t);
        return f == null ? TextComponent.LINE : f.lineHeight();
    }

    public int ink(Theme t) {
        return t.frame().headingInk(t.palette(), this);
    }

    /** {@link RichText#BOLD} and the other style flags of this level in {@code t}. */
    public int style(Theme t) {
        return t.frame().headingStyle(this);
    }

    public int width(Draw d, Theme t, String text) {
        TitleFont f = font(t);
        if (f != null) {
            return f.width(text);
        }
        return d.styledWidth(text, style(t));
    }

    /** Draws {@code text} at this level with its top left at ({@code x}, {@code y}); returns its width. */
    public int draw(Draw d, Theme t, String text, int x, int y) {
        TitleFont f = font(t);
        if (f != null) {
            return f.draw(d, text, x, y, ink(t));
        }
        int style = style(t);
        d.styled(text, x, y, ink(t), style);
        return d.styledWidth(text, style);
    }
}
