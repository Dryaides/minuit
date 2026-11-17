package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A tooltip: plain lines, the game's item tooltip, or a card with a header and parts. Immutable; equal content
 * means equal tips, so a tip rebuilt every frame still finds its laid-out form.
 */
@Incubating
public final class Tip {

    /** The game's wrap width for tooltips. */
    public static final int WIDTH = 190;
    /** How many lines a card title wraps to by default. */
    public static final int TITLE_LINES = 2;

    private static final Tip EMPTY = new Tip(null, null, null, null, WIDTH, TITLE_LINES, List.of(), Set.of(), null, 0);

    /** One part of the tip's body, in order. */
    public sealed interface Part permits Text, Line, Row, Hint, Rule, Gap, Item, Custom {
    }

    /** A line with section or {@code &} codes; wraps; each wrapped row centred in the card when {@code centred}. */
    public record Text(String text, boolean centred) implements Part {
    }

    /**
     * Spans that wrap word by word; icons and chips never split. Wrapped rows start after the line's leading icons
     * and chips, under its text.
     */
    public record Line(List<Span> spans, boolean centred) implements Part {
    }

    /** {@code left} wraps; {@code right} is right-aligned, laid right to left, and never wraps. */
    public record Row(Span left, List<Span> right) implements Part {
    }

    /** An {@link InputLine} template drawn as key caps, mouse glyphs and words; words in {@code ink}, null soft. */
    public record Hint(String template, Palette.Role ink, boolean centred) implements Part {
    }

    /** A separator in the theme's line colour; a non-empty {@code label} is centred on it. */
    public record Rule(RuleStyle style, String label) implements Part {
    }

    /** How a {@link Rule} draws: a solid line, short dashes, or a line fading at both ends round a centred mark. */
    @Incubating
    public enum RuleStyle {
        PLAIN, DASHED, ORNAMENT
    }

    /**
     * What a card's frame wears in its decor colour: a coloured border, a glow outside it, marks in its corners, a
     * band behind the header. Each frame family draws them in its own shape.
     */
    @Incubating
    public enum Decor {
        BORDER, GLOW, CORNERS, BAND
    }

    public record Gap(int px) implements Part {
    }

    /** The game's lines and images for the item. */
    public record Item(ItemView item) implements Part {
    }

    public record Custom(TipPart part) implements Part {
    }

    private final IconArt icon;
    private final String title;
    private final String badge;
    private final Palette.Role badgeInk;
    private final int width;
    private final int titleLines;
    private final List<Part> parts;
    private final Set<Decor> decor;
    private final Palette.Role decorRole;
    private final int decorRgb;
    private final int hash;

    private Tip(IconArt icon, String title, String badge, Palette.Role badgeInk, int width, int titleLines,
                List<Part> parts, Set<Decor> decor, Palette.Role decorRole, int decorRgb) {
        this.icon = icon;
        this.title = title;
        this.badge = badge;
        this.badgeInk = badgeInk;
        this.width = width;
        this.titleLines = titleLines;
        this.parts = parts;
        this.decor = decor;
        this.decorRole = decorRole;
        this.decorRgb = decorRgb;
        this.hash = Objects.hash(icon, title, badge, badgeInk, width, titleLines, parts, decor, decorRole, decorRgb);
    }

    /** Lines with section or {@code &} codes, drawn as {@link BaseComponent#tooltip(String...)} draws them. */
    public static Tip of(String... lines) {
        return lines(Arrays.asList(lines));
    }

    public static Tip lines(List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return EMPTY;
        }
        List<Part> parts = new ArrayList<>(lines.size());
        for (String line : lines) {
            parts.add(new Text(line == null ? "" : line, false));
        }
        return new Tip(null, null, null, null, WIDTH, TITLE_LINES, List.copyOf(parts), Set.of(), null, 0);
    }

    /** The game's full item tooltip, as the game builds it. */
    public static Tip item(ItemView item) {
        return new Tip(null, null, null, null, WIDTH, TITLE_LINES, List.of(new Item(item)), Set.of(), null, 0);
    }

    public static Builder card() {
        return new Builder();
    }

    public boolean isEmpty() {
        return this.icon == null && this.title == null && this.badge == null && this.parts.isEmpty();
    }

    /** True when a part holds the game's own content, which a port may hand to the game's tooltip pipeline. */
    public boolean hasGameContent() {
        for (Part part : this.parts) {
            if (part instanceof Item) {
                return true;
            }
        }
        return false;
    }

    public IconArt icon() {
        return this.icon;
    }

    public String title() {
        return this.title;
    }

    public String badge() {
        return this.badge;
    }

    /** The badge's ink; null for the theme's default. */
    public Palette.Role badgeInk() {
        return this.badgeInk;
    }

    /** The wrap width of text and spans. */
    public int width() {
        return this.width;
    }

    /** How many lines a long title wraps to before the last one ends in "...". */
    @Incubating
    public int titleLines() {
        return this.titleLines;
    }

    public List<Part> parts() {
        return this.parts;
    }

    /** The frame's decorations; empty for a plain frame. */
    public Set<Decor> decor() {
        return this.decor;
    }

    /** The decor colour's role; null when {@link #decorRgb} gives it. */
    public Palette.Role decorRole() {
        return this.decorRole;
    }

    /** The decor colour as 0xRRGGBB when {@link #decorRole} is null. */
    public int decorRgb() {
        return this.decorRgb;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Tip t) || this.hash != t.hash) {
            return false;
        }
        return this.width == t.width && this.titleLines == t.titleLines && Objects.equals(this.icon, t.icon) && Objects.equals(this.title, t.title)
            && Objects.equals(this.badge, t.badge) && this.badgeInk == t.badgeInk && this.parts.equals(t.parts)
            && this.decor.equals(t.decor) && this.decorRole == t.decorRole && this.decorRgb == t.decorRgb;
    }

    @Override
    public int hashCode() {
        return this.hash;
    }

    @Incubating
    public static final class Builder {

        private IconArt icon;
        private String title;
        private String badge;
        private Palette.Role badgeInk;
        private int width = WIDTH;
        private int titleLines = TITLE_LINES;
        private boolean centred;
        private final List<Part> parts = new ArrayList<>();
        private Set<Decor> decor = Set.of();
        private Palette.Role decorRole;
        private int decorRgb;

        private Builder() {
        }

        /** The header's picture: an item, a sprite, a head, a {@link Picture}. */
        public Builder icon(IconArt icon) {
            this.icon = icon;
            return this;
        }

        /** Bold, in the accent ink. */
        public Builder title(String title) {
            this.title = title;
            return this;
        }

        /** A pill at the header's right. */
        public Builder badge(String text) {
            return badge(text, null);
        }

        public Builder badge(String text, Palette.Role ink) {
            this.badge = text;
            this.badgeInk = ink;
            return this;
        }

        /** Lines, rows of text and hints added after this are centred in the card. */
        public Builder center() {
            this.centred = true;
            return this;
        }

        /** Back to left-aligned parts, the default. */
        public Builder left() {
            this.centred = false;
            return this;
        }

        /** Section or {@code &} codes allowed. */
        public Builder line(String text) {
            this.parts.add(new Text(text == null ? "" : text, this.centred));
            return this;
        }

        public Builder line(Span... spans) {
            this.parts.add(new Line(List.of(spans), this.centred));
            return this;
        }

        /** Same as {@code line(Span.icon(icon), spans...)}; a null icon adds none. */
        public Builder line(IconArt icon, Span... spans) {
            if (icon == null) {
                return line(spans);
            }
            Span[] all = new Span[spans.length + 1];
            all[0] = Span.icon(icon);
            System.arraycopy(spans, 0, all, 1, spans.length);
            return line(all);
        }

        /** {@code left} wraps in the room the right side leaves; {@code right} reads left to right at the right edge. */
        public Builder row(Span left, Span... right) {
            this.parts.add(new Row(Objects.requireNonNull(left, "left"), List.of(right)));
            return this;
        }

        /** Key hints from an {@link InputLine} template: {@code "{Shift} more details"}, {@code "{mouse:right} Sell"}. */
        public Builder hint(String template) {
            return hint(template, null);
        }

        /** Key hints whose words take {@code ink}, such as {@link Palette.Role#ACCENT} for a footer action. */
        public Builder hint(String template, Palette.Role ink) {
            this.parts.add(new Hint(Objects.requireNonNull(template, "template"), ink, this.centred));
            return this;
        }

        public Builder rule() {
            return rule(RuleStyle.PLAIN, "");
        }

        public Builder rule(RuleStyle style) {
            return rule(style, "");
        }

        /** A rule with {@code label} centred on it, in the soft ink. */
        public Builder rule(String label) {
            return rule(RuleStyle.PLAIN, label);
        }

        public Builder rule(RuleStyle style, String label) {
            this.parts.add(new Rule(style == null ? RuleStyle.PLAIN : style, label == null ? "" : label));
            return this;
        }

        public Builder gap(int px) {
            if (px > 0) {
                this.parts.add(new Gap(px));
            }
            return this;
        }

        /** The game's lines and images for {@code item}, at this point of the card. */
        public Builder item(ItemView item) {
            this.parts.add(new Item(Objects.requireNonNull(item, "item")));
            return this;
        }

        public Builder part(TipPart part) {
            this.parts.add(new Custom(Objects.requireNonNull(part, "part")));
            return this;
        }

        /**
         * Decorates the frame in {@code role}'s colour, kept readable on the face:
         * {@code decor(Palette.Role.GOOD, Decor.BORDER, Decor.BAND)} for an uncommon item.
         */
        public Builder decor(Palette.Role role, Decor... looks) {
            this.decorRole = Objects.requireNonNull(role, "role");
            this.decorRgb = 0;
            return looks(looks);
        }

        /** Decorates the frame in a colour of its own, 0xRRGGBB, such as an item rarity's. */
        public Builder decor(int rgb, Decor... looks) {
            this.decorRole = null;
            this.decorRgb = rgb & 0xFFFFFF;
            return looks(looks);
        }

        private Builder looks(Decor... looks) {
            EnumSet<Decor> set = EnumSet.noneOf(Decor.class);
            for (Decor look : looks) {
                set.add(Objects.requireNonNull(look, "look"));
            }
            this.decor = Set.copyOf(set);
            return this;
        }

        /** The wrap width; {@link #WIDTH} by default. */
        public Builder width(int max) {
            this.width = Math.max(16, max);
            return this;
        }

        /** How many lines a title longer than the card wraps to, bold kept; {@link #TITLE_LINES} by default. */
        @Incubating
        public Builder titleLines(int lines) {
            this.titleLines = Math.max(1, lines);
            return this;
        }

        public Tip build() {
            return new Tip(this.icon, this.title, this.badge, this.badgeInk, this.width, this.titleLines, List.copyOf(this.parts),
                this.decor, this.decorRole, this.decorRgb);
        }
    }
}
