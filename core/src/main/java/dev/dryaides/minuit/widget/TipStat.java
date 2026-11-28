package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.internal.TipLayout;
import dev.dryaides.minuit.theme.Palette;
import java.util.ArrayList;
import java.util.List;

/**
 * One stat line of a {@link Tip}: a label in the soft ink, a value in an ink from its sign, an optional icon at
 * either end and an optional pass or fail mark. Added with {@link Tip.Builder#stat(TipStat)}; in the game's own box
 * the inks are the game's (grey label, white value, green bonus, red malus).
 * <pre>{@code
 * Tip.card().stat(TipStat.of("Defense", "+15").icon(shield))
 *           .stat(TipStat.of("Health", "+3").valueFirst())
 *           .stat(TipStat.of("Level", "20").mark(false))
 * }</pre>
 */
@Incubating
public final class TipStat {
    private final String label;
    private final String value;
    private final IconArt icon;
    private final Palette.Role iconTint;
    private final boolean iconAfter;
    private final boolean valueFirst;
    private final Palette.Role ink;
    private final Boolean mark;

    private TipStat(String label, String value, IconArt icon, Palette.Role iconTint, boolean iconAfter,
                    boolean valueFirst, Palette.Role ink, Boolean mark) {
        this.label = label;
        this.value = value;
        this.icon = icon;
        this.iconTint = iconTint;
        this.iconAfter = iconAfter;
        this.valueFirst = valueFirst;
        this.ink = ink;
        this.mark = mark;
    }

    /** {@code label} then {@code value}: "Defense +15". Either may be empty. */
    @Incubating
    public static TipStat of(String label, String value) {
        return new TipStat(label == null ? "" : label, value == null ? "" : value, null, null, false, false, null, null);
    }

    /** An icon before the line, in the line's ink, placed at 8 px. */
    @Incubating
    public TipStat icon(IconArt art) {
        return new TipStat(label, value, art, null, false, valueFirst, ink, mark);
    }

    /** An icon before the line, in {@code tint}'s ink (a glyph takes it, an item keeps its colours). */
    @Incubating
    public TipStat icon(IconArt art, Palette.Role tint) {
        return new TipStat(label, value, art, tint, false, valueFirst, ink, mark);
    }

    /** The icon at the end of the line instead, before a mark. */
    @Incubating
    public TipStat iconAfter(IconArt art) {
        return new TipStat(label, value, art, null, true, valueFirst, ink, mark);
    }

    /** The value before the label: "+3 Health". */
    @Incubating
    public TipStat valueFirst() {
        return new TipStat(label, value, icon, iconTint, iconAfter, true, ink, mark);
    }

    /** The value in the bonus ink whatever its sign. */
    @Incubating
    public TipStat good() {
        return new TipStat(label, value, icon, iconTint, iconAfter, valueFirst, Palette.Role.GOOD, mark);
    }

    /** The value in the malus ink whatever its sign. */
    @Incubating
    public TipStat bad() {
        return new TipStat(label, value, icon, iconTint, iconAfter, valueFirst, Palette.Role.BAD, mark);
    }

    /** The value in the main ink whatever its sign. */
    @Incubating
    public TipStat plain() {
        return new TipStat(label, value, icon, iconTint, iconAfter, valueFirst, Palette.Role.TEXT, mark);
    }

    /** A pass or fail mark at the end of the line ({@link Span#mark}): a requirement met or not. */
    @Incubating
    public TipStat mark(boolean pass) {
        return new TipStat(label, value, icon, iconTint, iconAfter, valueFirst, ink, pass);
    }

    /**
     * The ink a value takes from its sign: {@link Palette.Role#GOOD} when it starts with "+", {@link Palette.Role#BAD}
     * when it starts with "-" or the minus sign and a digit, {@link Palette.Role#TEXT} for anything else ("3",
     * "3-5", "Mage").
     */
    @Incubating
    public static Palette.Role signInk(String value) {
        if (value == null || value.isEmpty()) {
            return Palette.Role.TEXT;
        }
        char c = value.charAt(0);
        if (c == '+') {
            return Palette.Role.GOOD;
        }
        if ((c == '-' || c == '−') && value.length() > 1 && Character.isDigit(value.charAt(1))) {
            return Palette.Role.BAD;
        }
        return Palette.Role.TEXT;
    }

    /** The spans of this line, for {@link Tip.Builder#line(Span...)} or a row of one's own. */
    @Incubating
    public List<Span> spans() {
        List<Span> out = new ArrayList<>(6);
        Span art = icon == null ? null : iconTint == null ? Span.icon(icon, TipLayout.INLINE_ICON)
                : Span.icon(icon, TipLayout.INLINE_ICON).tint(iconTint);
        if (art != null && !iconAfter) {
            out.add(art);
            out.add(Span.of(" ", Palette.Role.TEXT));
        }
        Span v = Span.of(value, ink != null ? ink : signInk(value));
        Span l = Span.of(label, Palette.Role.TEXT_SOFT);
        boolean both = !label.isEmpty() && !value.isEmpty();
        out.add(valueFirst ? v : l);
        if (both) {
            out.add(Span.of(" ", Palette.Role.TEXT));
        }
        out.add(valueFirst ? l : v);
        if (art != null && iconAfter) {
            out.add(Span.of(" ", Palette.Role.TEXT));
            out.add(art);
        }
        if (mark != null) {
            out.add(Span.of(" ", Palette.Role.TEXT));
            out.add(Span.mark(mark));
        }
        out.removeIf(s -> !s.isIcon() && !s.isChip() && s.text().isEmpty());
        return out;
    }
}
