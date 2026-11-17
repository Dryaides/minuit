package dev.dryaides.minuit;

/**
 * A piece of a {@link Tip} line: a run of text in a theme ink or a fixed colour, a half-size icon, a chip (a
 * filled pill such as a rarity or a tier number) or key caps ({@link #keys}).
 * Icons, chips and caps never split when the line wraps.
 *
 * @param role  the theme ink, contrast-checked on the popup face; null when {@code rgb} sets the colour. On an icon,
 *              {@link Palette.Role#TEXT_FAINT} greys it ({@link #dim()})
 * @param rgb   0xRRGGBB, used when {@code role} is null; an unreadable colour falls back to the line ink.
 *              On an icon it is a tint and on a chip a fill, with the top byte set ({@link #tint(int)},
 *              {@link #chip(String, int)})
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

    /**
     * An icon inside the line fitted to {@code iconSize} GUI px (8 at most, the line's icon box) by the place rule:
     * each texel lands on whole screen pixels at every GUI scale, where {@link #icon(IconArt)} halves the art. A
     * 16x16 drawing at {@code iconSize} 8 shows 8 px at GUI scale 2 and 4, about 5 px at 3.
     */
    @Incubating
    public static Span icon(IconArt icon, int iconSize) {
        if (icon == null) {
            throw new IllegalArgumentException("icon");
        }
        int room = Math.max(1, Math.min(TipLayout.INLINE_ICON, iconSize));
        return new Span("", null, 0, 0, new PlacedIcon(icon, room), null);
    }

    /**
     * A pass or fail mark: the theme's {@link Icon#CHECK} in {@link Palette.Role#GOOD}, or its {@link Icon#CLOSE} in
     * {@link Palette.Role#BAD}, placed at 8 px. Put it after a requirement: {@code line(Span.of("Level 20 "),
     * Span.mark(false))}.
     */
    @Incubating
    public static Span mark(boolean pass) {
        return new Span("", pass ? Palette.Role.GOOD : Palette.Role.BAD, 0, 0,
                new ThemedIcon(pass ? Icon.CHECK : Icon.CLOSE, null), null);
    }

    /**
     * An amount of money: the currency's icon (its own, else the theme's {@link Icon#COIN}) placed at 8 px, then
     * {@code currency.text(amount)} in the line's ink. Never split. {@link #tint} colours the icon only.
     */
    @Incubating
    public static Span amount(Currency currency, long amount) {
        if (currency == null) {
            throw new IllegalArgumentException("currency");
        }
        return new Span(currency.text(amount), null, 0, 0, new ThemedIcon(Icon.COIN, currency), null);
    }

    /**
     * This icon drawn in {@code role}'s ink instead of the line's: a glyph takes it, an item or a sprite keeps its
     * own colours. Only for icon spans ({@link #icon}, {@link #mark}, {@link #amount}).
     */
    @Incubating
    public Span tint(Palette.Role role) {
        if (this.icon == null || role == null) {
            throw new IllegalArgumentException("tint needs an icon span and a role");
        }
        return new Span(this.text, role, 0, this.style, this.icon, this.chip);
    }

    /** As {@link #tint(Palette.Role)} in a fixed colour, 0xRRGGBB, moved in lightness until it reads on the popup. */
    @Incubating
    public Span tint(int rgb) {
        if (this.icon == null) {
            throw new IllegalArgumentException("tint needs an icon span");
        }
        return new Span(this.text, null, OWN | rgb, this.style, this.icon, this.chip);
    }

    /**
     * {@code text} on a pill filled with {@code rgb} (0xRRGGBB, opaque) in white or near-black, whichever reads more
     * on it, as buttons choose their ink.
     */
    @Incubating
    public static Span chip(String text, int rgb) {
        return new Span(text, null, OWN | rgb, 0, null, Palette.Role.SECTION);
    }

    /**
     * A level pill such as "IV" of a level out of {@code max}: the lowest third filled {@link Palette.Role#GOOD}, the
     * middle {@link Palette.Role#LINK}, the top {@link Palette.Role#BAD}. Put it after the line's words:
     * {@code line(Span.of("Sharpness "), Span.level("IV", 4, 5))}.
     */
    @Incubating
    public static Span level(String text, int level, int max) {
        if (max < 1) {
            throw new IllegalArgumentException("max");
        }
        int third = (Math.max(1, Math.min(max, level)) - 1) * 3 / max;
        return chip(text, third == 0 ? Palette.Role.GOOD : third == 1 ? Palette.Role.LINK : Palette.Role.BAD);
    }

    /** {@code word} in square brackets in {@code role}'s ink: "[Legendary]". */
    @Incubating
    public static Span bracketed(String word, Palette.Role role) {
        return of("[" + word + "]", role);
    }

    /** {@code word} in square brackets in a fixed colour, 0xRRGGBB. */
    @Incubating
    public static Span bracketed(String word, int rgb) {
        return rgb("[" + word + "]", rgb);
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

    /** A fixed colour of the span's own on an icon (its tint) or a chip (its fill), kept apart from an unset 0. */
    boolean ownColour() {
        return this.role == null && (this.rgb & OWN) != 0;
    }

    private static final int OWN = 0xFF000000;
}
