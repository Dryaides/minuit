package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;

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
@Incubating
public class TextComponent extends BaseComponent {

    @Incubating
    public enum Align { LEFT, CENTER, RIGHT }

    /** Pixels per line of text. */
    public static final int LINE = SurfaceLook.LINE;

    private String text;
    private Palette.Role role = Palette.Role.TEXT;
    private int color;
    private Heading heading;
    private Align align = Align.LEFT;
    private boolean wrap;
    private List<String> lines = List.of();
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
     * Draws the text as a heading level: the theme gives its ink and style; a {@link #tint(int)} still sets the ink. Null for plain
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
        return this;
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
        return lines(this.heading == null ? 0 : headingStyle()).size() * LINE;
    }

    /** The style the theme gave the heading at the last frame; before one, the default family's rule. */
    private int headingStyle() {
        if (this.drawnStyle >= 0) {
            return this.drawnStyle;
        }
        return this.heading == Heading.SECTION ? RichText.BOLD : 0;
    }

    private List<String> lines(int style) {
        if (!this.wrap || this.w <= 0) {
            return List.of(this.text);
        }
        if (this.linesW != this.w || this.linesFont != TextMeasure.fontGeneration() || this.linesStyle != style) {
            this.lines = wrapAll(this.text, this.w, (style & RichText.BOLD) != 0);
            this.linesW = this.w;
            this.linesFont = TextMeasure.fontGeneration();
            this.linesStyle = style;
        }
        return this.lines;
    }

    /** {@link Draw#wrapAll} measured with the bold pixel per glyph when {@code bold}. */
    static List<String> wrapAll(String text, int maxWidth, boolean bold) {
        if (!bold) {
            return TextMeasure.wrapAll(text, maxWidth);
        }
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (boldWidth(candidate) <= maxWidth) {
                line.setLength(0);
                line.append(candidate);
                continue;
            }
            if (!line.isEmpty()) {
                out.add(line.toString());
                line.setLength(0);
            }
            String rest = word;
            while (rest.length() > 1 && boldWidth(rest) > maxWidth) {
                int cut = 1;
                while (cut < rest.length() && boldWidth(rest.substring(0, cut + 1)) <= maxWidth) {
                    cut++;
                }
                out.add(rest.substring(0, cut));
                rest = rest.substring(cut);
            }
            line.append(rest);
        }
        if (!line.isEmpty() || out.isEmpty()) {
            out.add(line.toString());
        }
        return out;
    }

    private static int boldWidth(String s) {
        return TextMeasure.width(s) + s.codePointCount(0, s.length());
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        int style = this.heading == null ? 0 : this.heading.style(theme);
        this.drawnStyle = this.heading == null ? -1 : style;
        List<String> shown = lines(style);
        this.h = shown.size() * LINE;
        int ink = this.color != 0 ? this.color
                : this.heading != null ? this.heading.ink(theme) : theme.palette().get(this.role);
        int y = this.y;
        for (String line : shown) {
            String drawn = this.wrap ? line : d.ellipsize(line, this.w);
            int lw = d.styledWidth(drawn, style);
            int x = switch (this.align) {
                case CENTER -> this.x + (this.w - lw) / 2;
                case RIGHT -> this.x + this.w - lw;
                default -> this.x;
            };
            d.styled(drawn, x, y, ink, style);
            y += LINE;
        }
    }
}
