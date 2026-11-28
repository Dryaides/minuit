package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.RichText;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.List;

/**
 * Text with the game's formatting codes ({@link RichText}), wrapped to the box. A link is underlined in
 * the accent, lighter under the pointer, shows its URL as tooltip and opens through the host's link opener on a
 * click. A raw URL in the text shows as a short link ({@link RichText}).
 */
public class RichTextComponent extends BaseComponent {

    /** Opens a web link; the host asks the player first, as the game's chat links do. */
    @FunctionalInterface
    public interface LinkOpener {
        void open(String url);
    }

    private static final int LINE = 10;

    private final RichText text;
    private int color;
    private TextStyle style = TextStyle.DEFAULT;
    private final LinkAreas links = new LinkAreas();
    private TextLayout wrapped;
    private TextStyle wrappedStyle;
    private int wrappedW = -1;
    private Class<?> wrappedBy;
    private int wrappedFont = -1;

    public RichTextComponent(Box box, String formatted) {
        super(box);
        this.text = RichText.parse(formatted);
    }

    /** The colour of text without a colour code; the theme's text colour by default. */
    public RichTextComponent color(int argb) {
        this.color = argb;
        return this;
    }

    /** At most {@code max} lines, the last one ending in "..." when text is left out: {@link TextStyle#withMaxLines}. */
    public RichTextComponent lines(int max) {
        this.style = this.style.withMaxLines(Math.max(1, max));
        return this;
    }

    /** {@link TextStyle.Align#CENTER}. */
    public RichTextComponent centered() {
        this.style = this.style.withAlign(TextStyle.Align.CENTER);
        return this;
    }

    /** Alignment, spacing, indents, the last-line rule and a line limit; {@link TextStyle#DEFAULT} until set. */
    @Incubating
    public RichTextComponent style(TextStyle style) {
        this.style = style == null ? TextStyle.DEFAULT : style;
        return this;
    }

    @Incubating
    public TextStyle style() {
        return this.style;
    }

    /**
     * The height this text takes wrapped to {@code width}, {@link #lines} applied: what to give the box so nothing
     * is cut and nothing is left empty under it.
     */
    @Incubating
    public int naturalHeight(int width) {
        return lay(TextMeasure.draw(), width).height() + LINE - 8;
    }

    public RichText text() {
        return this.text;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        int base = this.color != 0 ? this.color : p.text();
        this.links.clear();
        if (this.wrapped == null || this.wrappedW != this.w || this.wrappedBy != d.getClass() || this.wrappedFont != TextMeasure.fontGeneration()
                || this.wrappedStyle != this.style) {
            this.wrapped = lay(d, this.w);
            this.wrappedW = this.w;
            this.wrappedBy = d.getClass();
            this.wrappedFont = TextMeasure.fontGeneration();
            this.wrappedStyle = this.style;
        }
        int under = Ink.seen(p, p.surface() | 0xFF000000);
        for (TextLayout.Line line : this.wrapped.lines()) {
            this.links.line(d, line, this.x, this.y, base, p.linkInk(), under, mx, my, hovered);
        }
    }

    private TextLayout lay(Draw d, int width) {
        return TextLayout.lay(d, this.text, width, LINE, this.style);
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        String url = isOver(mx, my) ? this.links.at(mx, my) : null;
        return url != null ? List.of(url) : super.tooltipAt(mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        return this.active() && button == 0 && isOver(mx, my) && this.links.open(mx, my);
    }
}
