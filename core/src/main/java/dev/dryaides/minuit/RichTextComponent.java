package dev.dryaides.minuit;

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
    private int maxLines = Integer.MAX_VALUE;
    private boolean centered;
    private final LinkAreas links = new LinkAreas();
    private List<RichText> wrapped;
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

    /** At most {@code max} lines; the rest is left out. */
    public RichTextComponent lines(int max) {
        this.maxLines = Math.max(1, max);
        return this;
    }

    public RichTextComponent centered() {
        this.centered = true;
        return this;
    }

    public RichText text() {
        return this.text;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        int base = this.color != 0 ? this.color : p.text();
        this.links.clear();
        if (this.wrapped == null || this.wrappedW != this.w || this.wrappedBy != d.getClass() || this.wrappedFont != TextMeasure.fontGeneration()) {
            this.wrapped = this.text.wrap(d, this.w);
            this.wrappedW = this.w;
            this.wrappedBy = d.getClass();
            this.wrappedFont = TextMeasure.fontGeneration();
        }
        List<RichText> lines = this.wrapped;
        int y = this.y;
        for (int i = 0; i < lines.size() && i < this.maxLines; i++) {
            RichText line = lines.get(i);
            int x = this.centered ? this.x + (this.w - line.width(d)) / 2 : this.x;
            this.links.line(d, line, x, y, base, p.linkInk(), Ink.seen(p, p.surface() | 0xFF000000), mx, my, hovered);
            y += LINE;
        }
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        String url = isOver(mx, my) ? this.links.at(mx, my) : null;
        return url != null ? List.of(url) : super.tooltipAt(mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        return this.active && button == 0 && isOver(mx, my) && this.links.open(mx, my);
    }
}
