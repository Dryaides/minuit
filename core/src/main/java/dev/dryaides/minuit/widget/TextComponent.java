package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.RichText;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Heading;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Accent;

/**
 * Plain text in a theme text role or a fixed colour: one line cut with an ellipsis, or wrapped to the box width.
 * Its height is always the height of its lines, so a {@link StackComponent} lays it out like any other child.
 * The plain twin of {@link RichTextComponent}, which reads formatting codes and links.
 *
 * <pre>{@code
 * stack.add(new TextComponent(new Box("title", 0, 0, 0, 0), "Audio").heading(Heading.SECTION));
 * stack.add(new TextComponent(new Box("hint", 0, 0, 0, 0), "Applies to every world.").tint(Palette.Role.TEXT_SOFT).wrap(true));
 * }</pre>
 */
public class TextComponent extends BaseComponent {

    @Incubating
    public enum Align { LEFT, CENTER, RIGHT }

    /** Pixels per line of text. */
    public static final int LINE = SurfaceLook.LINE;

    private String text;
    private Palette.Role role = Palette.Role.TEXT;
    private boolean roleSet;
    private int color;
    private Heading heading;
    private Align align = Align.LEFT;
    private boolean alignSet;
    private Palette.Role plateRole;
    private int plateColor;
    private boolean wrap;
    private TextStyle textStyle = TextStyle.DEFAULT;
    private TextLayout laid;
    private TextStyle laidStyle;
    private boolean laidPlated;
    private int linesW = -1;
    private int linesFont = -1;
    private int linesStyle = -1;
    private int drawnStyle = -1;

    public TextComponent(Box box, String text) {
        super(box);
        this.text = text == null ? "" : text;
        this.h = preferredHeight();
    }

    @Incubating
    public TextComponent text(String text) {
        this.text = text == null ? "" : text;
        this.linesW = -1;
        this.h = preferredHeight();
        return this;
    }

    @Incubating
    public String text() {
        return this.text;
    }

    /** The palette role the text is drawn in, {@link Palette.Role#TEXT} by default; clears a {@link #tint(int)}. */
    @Incubating
    public TextComponent tint(Palette.Role role) {
        this.role = role == null ? Palette.Role.TEXT : role;
        this.roleSet = role != null;
        this.color = 0;
        return this;
    }

    /** A fixed ARGB colour over the role; 0 goes back to the role. */
    @Incubating
    public TextComponent tint(int argb) {
        this.color = argb;
        return this;
    }

    /**
     * Draws the text as a heading level: the theme gives its ink and style; a {@link #tint(int)} or a
     * {@link #tint(Palette.Role)} still sets the ink. Null for plain
     * text, the default.
     */
    @Incubating
    public TextComponent heading(Heading heading) {
        this.heading = heading;
        this.drawnStyle = -1;
        this.linesW = -1;
        this.h = preferredHeight();
        return this;
    }

    @Incubating
    public TextComponent align(Align align) {
        this.align = align == null ? Align.LEFT : align;
        this.alignSet = align != null;
        this.textStyle = this.textStyle.withAlign(switch (this.align) {
            case CENTER -> TextStyle.Align.CENTER;
            case RIGHT -> TextStyle.Align.RIGHT;
            default -> TextStyle.Align.LEFT;
        });
        return this;
    }

    /**
     * How wrapped lines are laid out ({@link #wrap}): alignment, justify included, spacing, indents, the last-line rule,
     * a line limit. Its alignment replaces {@link #align}; a single line takes LEFT, CENTER or RIGHT from it.
     */
    @Incubating
    public TextComponent textStyle(TextStyle style) {
        this.textStyle = style == null ? TextStyle.DEFAULT : style;
        this.align = switch (this.textStyle.align()) {
            case CENTER -> Align.CENTER;
            case RIGHT -> Align.RIGHT;
            default -> Align.LEFT;
        };
        this.alignSet = true;
        this.linesW = -1;
        this.h = preferredHeight();
        return this;
    }

    @Incubating
    public TextStyle textStyle() {
        return this.textStyle;
    }

    /**
     * Sets the text on a plate filled with the palette role {@code role}: a label on an accent, which never reacts
     * to the mouse. The text is centred unless an {@link #align} was set, and its ink is white or near-black,
     * whichever reads on the fill, as on a button, unless a {@link #tint} was set. The box grows by
     * {@link #PLATE_PAD} above and below the lines. Null removes the plate.
     */
    @Incubating
    public TextComponent plate(Palette.Role role) {
        this.plateRole = role;
        this.plateColor = 0;
        this.h = preferredHeight();
        return this;
    }

    /** {@link #plate(Palette.Role)} with a fixed ARGB fill; 0 removes the plate. */
    @Incubating
    public TextComponent plate(int argb) {
        this.plateColor = argb;
        this.plateRole = null;
        this.h = preferredHeight();
        return this;
    }

    /** Pixels between a {@link #plate}'s edge and the text, above and below. */
    public static final int PLATE_PAD = 4;

    private static final int PLATE_SIDE = 4;

    private boolean plated() {
        return this.plateColor != 0 || this.plateRole != null;
    }

    /** False by default: one line, cut with an ellipsis. True wraps at the box width, nothing lost. */
    @Incubating
    public TextComponent wrap(boolean wrap) {
        this.wrap = wrap;
        this.linesW = -1;
        this.h = preferredHeight();
        return this;
    }

    /** The height of the text's lines at the current width: one {@link #LINE}, or one per wrapped line. */
    @Incubating
    public int preferredHeight() {
        return linesHeight(this.heading == null ? 0 : headingStyle()) + (plated() ? 2 * PLATE_PAD : 0);
    }

    private int headingStyle() {
        if (this.drawnStyle >= 0) {
            return this.drawnStyle;
        }
        return this.heading == Heading.SUBSECTION ? 0 : RichText.BOLD;
    }

    private int linesHeight(int style) {
        TextLayout l = layout(style);
        return l == null ? LINE : l.height() + LINE - 8;
    }

    private TextLayout layout(int style) {
        if (!this.wrap || this.w <= 0) {
            return null;
        }
        int width = plated() ? Math.max(1, this.w - 2 * PLATE_SIDE) : this.w;
        boolean plated = plated();
        if (this.laid == null || this.linesW != width || this.linesFont != TextMeasure.fontGeneration() || this.linesStyle != style
                || this.laidStyle != this.textStyle || this.laidPlated != plated) {
            TextStyle effective = plated && !this.alignSet ? this.textStyle.withAlign(TextStyle.Align.CENTER) : this.textStyle;
            this.laid = TextLayout.lay(TextMeasure.draw(), this.text, style, width, LINE, effective);
            this.linesW = width;
            this.linesFont = TextMeasure.fontGeneration();
            this.linesStyle = style;
            this.laidStyle = this.textStyle;
            this.laidPlated = plated;
        }
        return this.laid;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        int style = this.heading == null ? 0 : this.heading.style(theme);
        this.drawnStyle = this.heading == null ? -1 : style;
        TextLayout laid = layout(style);
        boolean plated = plated();
        int pad = plated ? PLATE_PAD : 0;
        int side = plated ? PLATE_SIDE : 0;
        this.h = (laid == null ? LINE : laid.height() + LINE - 8) + 2 * pad;
        int fill = 0;
        if (plated) {
            fill = this.plateColor != 0 ? this.plateColor : theme.palette().get(this.plateRole);
            theme.frame().plate(d, theme.palette(), this.x, this.y, this.w, this.h, fill, 0);
        }
        int ink = this.color != 0 ? this.color
                : plated && !this.roleSet ? (Accent.whiteOn(fill) ? 0xFFFFFFFF : 0xFF09090B)
                : this.heading != null && !this.roleSet ? this.heading.ink(theme) : theme.palette().get(this.role);
        int left = this.x + side;
        int y = this.y + pad;
        if (laid != null) {
            for (TextLayout.Line line : laid.lines()) {
                for (TextLayout.Placed p : line.runs()) {
                    d.styled(p.run().text(), left + p.x(), y + line.y(), ink, style);
                }
                d.laidCut(line, left, y);
            }
            return;
        }
        Align along = plated && !this.alignSet ? Align.CENTER : this.align;
        int room = this.w - 2 * side;
        TitleFont title = this.heading == null ? null : this.heading.font(theme);
        if (title != null && title.width(this.text) <= room) {
            int tw = title.width(this.text);
            int tx = switch (along) {
                case CENTER -> left + (room - tw) / 2;
                case RIGHT -> left + room - tw;
                default -> left;
            };
            this.h = title.lineHeight() + 2 * pad;
            title.draw(d, this.text, tx, y, ink);
            return;
        }
        String drawn = d.ellipsize(this.text, room);
        int lw = d.styledWidth(drawn, style);
        int x = switch (along) {
            case CENTER -> left + (room - lw) / 2;
            case RIGHT -> left + room - lw;
            default -> left;
        };
        d.styled(drawn, x, y, ink, style);
    }
}
