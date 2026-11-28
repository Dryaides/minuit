package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.draw.Picture;
import dev.dryaides.minuit.theme.Decor;
import dev.dryaides.minuit.theme.Palette;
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
public final class Tip {

    /** The game's wrap width for tooltips. */
    public static final int WIDTH = 190;
    /** How many lines a card title wraps to by default. */
    public static final int TITLE_LINES = 2;

    private static final Tip EMPTY = new Tip(null, null, null, null, WIDTH, TITLE_LINES, List.of(), Set.of(), null, 0);

    /** One part of the tip's body, in order. */
    public sealed interface Part permits Text, Line, Row, Hint, Rule, Gap, Item, Custom {
    }

    /**
     * A line with section or {@code &} codes; wraps as {@code style} lays it; each wrapped row centred in the card when
     * {@code centred}.
     */
    public record Text(String text, boolean centred, TextStyle style) implements Part {
        @Incubating
        public Text {
            style = style == null ? TextStyle.DEFAULT : style;
        }

        public Text(String text, boolean centred) {
            this(text, centred, TextStyle.DEFAULT);
        }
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
     * band behind the header, a solid bar behind the header ({@code BAR}, the title's ink then picked to read on
     * it). Each frame family draws them in its own shape.
     */
    @Incubating
    public enum Decor {
        BORDER, GLOW, CORNERS, BAND, BAR
    }

    public record Gap(int px) implements Part {
    }

    /** The game's lines and images for the item. */
    public record Item(ItemView item) implements Part {
    }

    @Incubating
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
    private final boolean iconFramed;
    private final String subtitle;
    private final Palette.Role titleInk;
    private final int titleRgb;
    private final Palette.Role badgeFill;
    private final int badgeFillRgb;
    private final List<Part> longParts;
    private final Tip longForm;
    private final Extra extra;
    private final int hash;

    private record Extra(String frameName, boolean shine, Span titleChip, String cornerLetter, IconArt cornerIcon) {
        static final Extra NONE = new Extra(null, false, null, null, null);
    }

    private Tip(IconArt icon, String title, String badge, Palette.Role badgeInk, int width, int titleLines,
                List<Part> parts, Set<Decor> decor, Palette.Role decorRole, int decorRgb) {
        this(icon, title, badge, badgeInk, width, titleLines, parts, decor, decorRole, decorRgb, false, null, null, NONE,
            null, NONE, null, Extra.NONE);
    }

    private Tip(IconArt icon, String title, String badge, Palette.Role badgeInk, int width, int titleLines,
                List<Part> parts, Set<Decor> decor, Palette.Role decorRole, int decorRgb, boolean iconFramed,
                String subtitle, Palette.Role titleInk, int titleRgb, Palette.Role badgeFill, int badgeFillRgb,
                List<Part> longParts, Extra extra) {
        this.extra = extra;
        this.iconFramed = iconFramed;
        this.subtitle = subtitle;
        this.titleInk = titleInk;
        this.titleRgb = titleRgb;
        this.badgeFill = badgeFill;
        this.badgeFillRgb = badgeFillRgb;
        this.longParts = longParts;
        this.longForm = longParts == null ? null : new Tip(icon, title, badge, badgeInk, width, titleLines, longParts,
            decor, decorRole, decorRgb, iconFramed, subtitle, titleInk, titleRgb, badgeFill, badgeFillRgb, null, extra);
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
        this.hash = Objects.hash(icon, title, badge, badgeInk, width, titleLines, parts, decor, decorRole, decorRgb)
            * 31 + Objects.hash(iconFramed, subtitle, titleInk, titleRgb, badgeFill, badgeFillRgb, longParts, extra);
    }

    private static final int NONE = -1;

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

    /**
     * This tip with each of {@code more} under its own parts, a gap before each, their titles as plain lines and
     * their other header fields left out; held parts are dropped. For a port that draws several tips in one box.
     */
    @Internal
    public Tip under(List<Tip> more) {
        if (more == null || more.isEmpty()) {
            return this;
        }
        List<Part> all = new ArrayList<>(this.parts);
        for (Tip tip : more) {
            all.add(new Gap(3));
            if (tip.title != null) {
                all.add(new Text(tip.title, false));
            }
            all.addAll(tip.parts);
        }
        return new Tip(this.icon, this.title, this.badge, this.badgeInk, this.width, this.titleLines, List.copyOf(all),
            this.decor, this.decorRole, this.decorRgb, this.iconFramed, this.subtitle, this.titleInk, this.titleRgb,
            this.badgeFill, this.badgeFillRgb, null, this.extra);
    }

    /** This tip with {@code icon} as its picture and {@code parts} as its body, held parts dropped; the rest of the header kept. */
    @Internal
    public Tip withBody(IconArt icon, List<Part> parts) {
        return new Tip(icon, this.title, this.badge, this.badgeInk, this.width, this.titleLines, List.copyOf(parts),
            this.decor, this.decorRole, this.decorRgb, this.iconFramed, this.subtitle, this.titleInk, this.titleRgb,
            this.badgeFill, this.badgeFillRgb, null, this.extra);
    }

    /**
     * This tip's short form with at most {@code max} of its parts, key hints left out, header kept; null
     * {@code more} or an empty one adds nothing, else {@code more} closes the parts when some were cut. For a
     * compact card that shows a tip in little room.
     */
    @Internal
    public Tip firstParts(int max, Part more) {
        List<Part> kept = new ArrayList<>();
        boolean cut = false;
        for (Part part : this.parts) {
            if (part instanceof Hint) {
                continue;
            }
            if (kept.size() == max) {
                cut = true;
                break;
            }
            kept.add(part);
        }
        if (cut && more != null && !kept.isEmpty()) {
            kept.set(kept.size() - 1, more);
        }
        return new Tip(this.icon, this.title, this.badge, this.badgeInk, this.width, this.titleLines, List.copyOf(kept),
            this.decor, this.decorRole, this.decorRgb, this.iconFramed, this.subtitle, this.titleInk, this.titleRgb,
            this.badgeFill, this.badgeFillRgb, null, this.extra);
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

    /** The short form's parts, the ones shown while the expand key is up; see {@link #parts(boolean)}. */
    public List<Part> parts() {
        return this.parts;
    }

    /**
     * The parts of either form: with {@code held}, every part in order, the ones added after {@link Builder#held()}
     * among them; without, the parts shown in both forms and the expand hint where the first held run starts.
     */
    @Incubating
    public List<Part> parts(boolean held) {
        return held && this.longParts != null ? this.longParts : this.parts;
    }

    /** True when some parts show only while the expand key (Shift) is held. */
    @Incubating
    public boolean hasHeld() {
        return this.longParts != null;
    }

    /**
     * This tip in one form, as a tip with no held parts: itself for the short form, else the long form, built once
     * with the tip. For a renderer that does not read keys.
     */
    @Incubating
    public Tip form(boolean held) {
        return held && this.longForm != null ? this.longForm : this;
    }

    /** True when the header's picture sits in a framed square. */
    @Incubating
    public boolean iconFramed() {
        return this.iconFramed;
    }

    /** The line under the title, beside the picture; null for none. */
    @Incubating
    public String subtitle() {
        return this.subtitle;
    }

    /** The title's ink role; null when {@link #titleRgb} gives it or for the default accent. */
    @Incubating
    public Palette.Role titleInk() {
        return this.titleInk;
    }

    /** The title's ink as 0xRRGGBB, or -1 when {@link #titleInk} or the default gives it. */
    @Incubating
    public int titleRgb() {
        return this.titleRgb;
    }

    /** The badge pill's fill role; null when {@link #badgeFillRgb} gives it or for the default. */
    @Incubating
    public Palette.Role badgeFill() {
        return this.badgeFill;
    }

    /** The badge pill's fill as 0xRRGGBB, or -1 when {@link #badgeFill} or the default gives it. */
    @Incubating
    public int badgeFillRgb() {
        return this.badgeFillRgb;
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

    /** The frame's name for pack art ({@link TipFrame#named}); null for none. */
    @Incubating
    public String frameName() {
        return this.extra.frameName();
    }

    /** Whether a light sweeps the frame when the tip shows ({@link TipFrame#shine}). */
    @Incubating
    public boolean shine() {
        return this.extra.shine();
    }

    /** The pill before the title; null for none. */
    @Incubating
    public Span titleChip() {
        return this.extra.titleChip();
    }

    /** The letter in the mark over the frame's bottom right corner; null when an icon or nothing is there. */
    @Incubating
    public String cornerLetter() {
        return this.extra.cornerLetter();
    }

    /** The picture in the mark over the frame's bottom right corner; null when a letter or nothing is there. */
    @Incubating
    public IconArt cornerIcon() {
        return this.extra.cornerIcon();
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
            && this.decor.equals(t.decor) && this.decorRole == t.decorRole && this.decorRgb == t.decorRgb
            && this.iconFramed == t.iconFramed && Objects.equals(this.subtitle, t.subtitle) && this.titleInk == t.titleInk
            && this.titleRgb == t.titleRgb && this.badgeFill == t.badgeFill && this.badgeFillRgb == t.badgeFillRgb
            && Objects.equals(this.longParts, t.longParts) && this.extra.equals(t.extra);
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
        private TextStyle textStyle = TextStyle.DEFAULT;
        private final List<Part> parts = new ArrayList<>();
        private Set<Decor> decor = Set.of();
        private Palette.Role decorRole;
        private int decorRgb;
        private boolean iconFramed;
        private String subtitle;
        private Palette.Role titleInk;
        private int titleRgb = NONE;
        private Palette.Role badgeFill;
        private int badgeFillRgb = NONE;
        private final List<Integer> heldRuns = new ArrayList<>();
        private boolean expandHintSet;
        private String expandHint;
        private String frameName;
        private boolean shine;
        private Span titleChip;
        private String cornerLetter;
        private IconArt cornerIcon;

        private Builder() {
        }

        /**
         * The header's picture in a framed square 22 px high, the head's height: the family's icon frame, or a
         * 1 px ring in the game's box. The picture is drawn at 16 px in its middle.
         */
        @Incubating
        public Builder iconFramed(IconArt icon) {
            this.icon = icon;
            this.iconFramed = icon != null;
            return this;
        }

        /** A line under the title, beside the picture, in the soft ink; null for none. */
        @Incubating
        public Builder subtitle(String text) {
            this.subtitle = text;
            return this;
        }

        /** The title's ink, kept readable on the face or the bar; {@link Palette.Role#ACCENT} by default. */
        @Incubating
        public Builder titleInk(Palette.Role role) {
            this.titleInk = Objects.requireNonNull(role, "role");
            this.titleRgb = NONE;
            return this;
        }

        /** The title's ink as 0xRRGGBB, moved in lightness only if it does not read. */
        @Incubating
        public Builder titleInk(int rgb) {
            this.titleInk = null;
            this.titleRgb = rgb & 0xFFFFFF;
            return this;
        }

        /** The badge pill's fill; its words take white or near-black, whichever reads, unless {@code badge(text, ink)}. */
        @Incubating
        public Builder badgeFill(Palette.Role role) {
            this.badgeFill = Objects.requireNonNull(role, "role");
            this.badgeFillRgb = NONE;
            return this;
        }

        /** The badge pill's fill as 0xRRGGBB. */
        @Incubating
        public Builder badgeFill(int rgb) {
            this.badgeFill = null;
            this.badgeFillRgb = rgb & 0xFFFFFF;
            return this;
        }

        /**
         * Parts added after this show only while the expand key (Shift) is held, as {@link #center()} centres them;
         * the short form shows the expand hint where the first held run starts.
         */
        @Incubating
        public Builder held() {
            if (this.heldRuns.size() % 2 == 0) {
                this.heldRuns.add(this.parts.size());
            }
            return this;
        }

        /** Back to parts shown in both forms, the default. */
        @Incubating
        public Builder always() {
            if (this.heldRuns.size() % 2 == 1) {
                this.heldRuns.add(this.parts.size());
            }
            return this;
        }

        /**
         * The hint the short form shows where the held parts start, an {@link InputLine} template in the soft ink;
         * null for none. By default the lang entry {@code minuit.tip.more}, "{Shift} More".
         */
        @Incubating
        public Builder expandHint(String template) {
            this.expandHintSet = true;
            this.expandHint = template;
            return this;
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
            this.parts.add(new Text(text == null ? "" : text, this.centred, this.textStyle));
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

        /** A stat line: label, value in an ink from its sign, icons and mark as {@code stat} holds them. */
        @Incubating
        public Builder stat(TipStat stat) {
            return line(Objects.requireNonNull(stat, "stat").spans().toArray(new Span[0]));
        }

        /** Same as {@code stat(TipStat.of(label, value).icon(icon))}; a null icon adds none. */
        @Incubating
        public Builder stat(IconArt icon, String label, String value) {
            TipStat s = TipStat.of(label, value);
            return stat(icon == null ? s : s.icon(icon));
        }

        /** A value line: {@code label} in the soft ink, then one amount of {@code currency}. */
        @Incubating
        public Builder money(String label, Currency currency, long amount) {
            return money(label, Span.amount(currency, amount));
        }

        /**
         * A value line: {@code label} in the soft ink, then {@code amounts} ({@link Span#amount}) a space apart, as
         * "Value: 3 gold 12 silver 40 copper" with each currency's icon.
         */
        @Incubating
        public Builder money(String label, Span... amounts) {
            List<Span> all = new ArrayList<>(2 * amounts.length + 1);
            if (label != null && !label.isEmpty()) {
                all.add(Span.of(label, Palette.Role.TEXT_SOFT));
            }
            for (Span a : amounts) {
                if (!all.isEmpty()) {
                    all.add(Span.of(" ", Palette.Role.TEXT));
                }
                all.add(a);
            }
            return line(all.toArray(new Span[0]));
        }

        /**
         * Tags on one row, a space apart ({@link Span#chip}, {@link Span#level}): a tag that would pass the tip's
         * width starts the next row, never cut.
         */
        @Incubating
        public Builder tags(Span... tags) {
            List<Span> all = new ArrayList<>(2 * tags.length);
            for (Span t : tags) {
                if (!all.isEmpty()) {
                    all.add(Span.of(" ", Palette.Role.TEXT));
                }
                all.add(t);
            }
            return line(all.toArray(new Span[0]));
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
         * A component drawn at this point of the card, at its own box's size, in the box's theme (Vanilla inside the
         * game's own box). It only shows: no hover, click or keys reach it. The tip compares the component by
         * identity, so a tip returned every frame keeps its layout when it holds the same component.
         */
        @Incubating
        public Builder component(BaseComponent component) {
            return part(new TipComponent(Objects.requireNonNull(component, "component")));
        }

        /**
         * Decorates the frame in {@code role}'s colour, kept readable on the face:
         * {@code decor(Palette.Role.GOOD, Decor.BORDER, Decor.BAND)} for an uncommon item.
         */
        public Builder decor(Palette.Role role, Decor... looks) {
            return frame(TipFrame.of(role).looks(looks));
        }

        /** Decorates the frame in a colour of its own, 0xRRGGBB, such as an item rarity's. */
        public Builder decor(int rgb, Decor... looks) {
            return frame(TipFrame.of(rgb).looks(looks));
        }

        /** The frame this tip wears, in place of any {@link #decor} or frame set before. */
        @Incubating
        public Builder frame(TipFrame frame) {
            Objects.requireNonNull(frame, "frame");
            this.decorRole = frame.role();
            this.decorRgb = frame.rgb();
            this.decor = frame.looks();
            this.frameName = frame.name();
            this.shine = frame.shines();
            return this;
        }

        /** One pill before the title, such as a rarity or kind tag: {@code titleChip(Span.chip("RARE", Role.LINK))}. */
        @Incubating
        public Builder titleChip(Span chip) {
            this.titleChip = chip;
            return this;
        }

        /**
         * A square in the decor colour over the frame's bottom right corner, straddling its edge, holding
         * {@code letter} (its first character is shown) in an ink that reads on it. Drawn in a family frame; the
         * game's own box has no room outside its edge and leaves it out.
         */
        @Incubating
        public Builder cornerMark(String letter) {
            this.cornerLetter = letter == null || letter.isEmpty() ? null : letter.substring(0, letter.offsetByCodePoints(0, 1));
            this.cornerIcon = null;
            return this;
        }

        /** As {@link #cornerMark(String)} with a picture, drawn at 8 px. */
        @Incubating
        public Builder cornerMark(IconArt icon) {
            this.cornerIcon = icon;
            this.cornerLetter = null;
            return this;
        }

        /**
         * {@code from}'s header and frame, in place of any set before: picture (framed or not), title, title lines,
         * subtitle, title ink, title chip, badge with its ink and fill, corner mark, frame (colour, looks, name, shine)
         * and wrap width. Parts are not copied.
         */
        @Incubating
        public Builder header(Tip from) {
            Objects.requireNonNull(from, "from");
            this.icon = from.icon;
            this.iconFramed = from.iconFramed;
            this.title = from.title;
            this.titleLines = from.titleLines;
            this.subtitle = from.subtitle;
            this.titleInk = from.titleInk;
            this.titleRgb = from.titleRgb;
            this.badge = from.badge;
            this.badgeInk = from.badgeInk;
            this.badgeFill = from.badgeFill;
            this.badgeFillRgb = from.badgeFillRgb;
            this.decor = from.decor;
            this.decorRole = from.decorRole;
            this.decorRgb = from.decorRgb;
            this.width = from.width;
            this.frameName = from.extra.frameName();
            this.shine = from.extra.shine();
            this.titleChip = from.extra.titleChip();
            this.cornerLetter = from.extra.cornerLetter();
            this.cornerIcon = from.extra.cornerIcon();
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

        /** How text lines added after this wrap; {@link TextStyle#DEFAULT} by default. CENTER centres as {@link #center}. */
        @Incubating
        public Builder textStyle(TextStyle style) {
            this.textStyle = style == null ? TextStyle.DEFAULT : style;
            return this;
        }

        public Tip build() {
            List<Part> all = List.copyOf(this.parts);
            boolean[] held = heldMask(all.size());
            if (held == null) {
                return new Tip(this.icon, this.title, this.badge, this.badgeInk, this.width, this.titleLines, all,
                    this.decor, this.decorRole, this.decorRgb, this.iconFramed, this.subtitle, this.titleInk,
                    this.titleRgb, this.badgeFill, this.badgeFillRgb, null, extra());
            }
            String hint = this.expandHintSet ? this.expandHint : BaseComponent.text(null,
                dev.dryaides.minuit.internal.port.Platform.words(), "minuit.tip.more", "{Shift} More");
            List<Part> shown = new ArrayList<>(all.size());
            boolean hinted = false;
            for (int i = 0; i < all.size(); i++) {
                if (!held[i]) {
                    shown.add(all.get(i));
                } else if (!hinted) {
                    hinted = true;
                    if (hint != null && !hint.isEmpty()) {
                        shown.add(new Hint(hint, null, false));
                    }
                }
            }
            return new Tip(this.icon, this.title, this.badge, this.badgeInk, this.width, this.titleLines,
                List.copyOf(shown), this.decor, this.decorRole, this.decorRgb, this.iconFramed, this.subtitle,
                this.titleInk, this.titleRgb, this.badgeFill, this.badgeFillRgb, all, extra());
        }

        private Extra extra() {
            if (this.frameName == null && !this.shine && this.titleChip == null && this.cornerLetter == null
                && this.cornerIcon == null) {
                return Extra.NONE;
            }
            return new Extra(this.frameName, this.shine, this.titleChip, this.cornerLetter, this.cornerIcon);
        }

        private boolean[] heldMask(int n) {
            boolean[] held = new boolean[n];
            boolean any = false;
            for (int r = 0; r < this.heldRuns.size(); r += 2) {
                int end = r + 1 < this.heldRuns.size() ? this.heldRuns.get(r + 1) : n;
                for (int i = this.heldRuns.get(r); i < end; i++) {
                    held[i] = true;
                    any = true;
                }
            }
            return any ? held : null;
        }
    }
}
