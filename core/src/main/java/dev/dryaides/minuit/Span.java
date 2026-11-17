package dev.dryaides.minuit;

/**
 * A piece of a {@link Tip} line: a run of text in a theme ink or a fixed colour, a half-size icon, a chip (a
 * filled pill such as a rarity or a tier number) or key caps ({@link #keys}).
 * Icons, chips and caps never split when the line wraps.
 *
 * @param role  the theme ink, contrast-checked on the popup face; null when {@code rgb} sets the colour. On an icon,
 *              {@link Palette.Role#TEXT_FAINT} greys it ({@link #dim()})
 * @param rgb   0xRRGGBB, used when {@code role} is null; an unreadable colour falls back to the line ink
 * @param style {@link RichText#BOLD}, {@link RichText#ITALIC} and the rest, or 0
 * @param icon  an 8 px icon in the line, else null
 * @param chip  the fill of a chip around {@code text}, else null
 */
@Incubating
public record Span(String text, Palette.Role role, int rgb, int style, IconArt icon, Palette.Role chip) {

    public Span {
        if (text == null) {
            throw new IllegalArgumentException("text");
        }
        if (role != null) {
            rgb = 0;
        }
    }

    public static Span of(String text, Palette.Role role) {
        return new Span(text, role == null ? Palette.Role.TEXT : role, 0, 0, null, null);
    }

    public static Span rgb(String text, int rgb) {
        return new Span(text, null, rgb & 0xFFFFFF, 0, null, null);
    }

    /** A half-size (8 px) icon inside the line: an item, a sprite, a head. */
    public static Span icon(IconArt icon) {
        if (icon == null) {
            throw new IllegalArgumentException("icon");
        }
        return new Span("", null, 0, 0, icon, null);
    }

    /** {@code text} on a pill filled with {@code fill}'s colour, in an ink that reads on it. */
    public static Span chip(String text, Palette.Role fill) {
        return new Span(text, Palette.Role.TEXT, 0, 0, null, fill == null ? Palette.Role.SECTION : fill);
    }

    /**
     * Key caps and mouse glyphs inside the line, in {@link InputLine} form: {@code Span.keys("{Ctrl+F}")},
     * {@code Span.keys("{mouse:right}")}, so a help line mixes words and caps:
     * {@code line(Span.of("Press ", TEXT_SOFT), Span.keys("{E}"), Span.of(" to open", TEXT_SOFT))}. Never split; a row
     * holding caps is drawn taller to fit them.
     */
    public static Span keys(String template) {
        if (template == null || template.isEmpty()) {
            throw new IllegalArgumentException("template");
        }
        return new Span("", null, 0, 0, new InlineKeys(InputLine.parse(template)), null);
    }

    public Span bold() {
        return new Span(this.text, this.role, this.rgb, this.style | RichText.BOLD, this.icon, this.chip);
    }

    public Span italic() {
        return new Span(this.text, this.role, this.rgb, this.style | RichText.ITALIC, this.icon, this.chip);
    }

    /** Greyed: a missing set piece, an inactive tier. Text and chips take the faint ink, icons fade. */
    public Span dim() {
        return new Span(this.text, Palette.Role.TEXT_FAINT, 0, this.style, this.icon, this.chip);
    }

    boolean isIcon() {
        return this.icon != null;
    }

    boolean isChip() {
        return this.chip != null;
    }

    boolean dimmed() {
        return this.role == Palette.Role.TEXT_FAINT;
    }
}
