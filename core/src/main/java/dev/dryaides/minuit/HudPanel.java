package dev.dryaides.minuit;

/**
 * A mini panel on the HUD: an optional title over a rule, then up to {@code maxLines} lines of text, in the theme's
 * panel. It sizes itself to its text between a minimum and a maximum width; a line too long is cut with "...".
 * Lines are measured only when one changes. {@link #head} puts a player's face on the left and {@link #stripe} an
 * accent bar on the edge, which makes it a player card.
 *
 * <pre>{@code
 * HudPanel quest = HudLayer.main().add(new HudPanel("mymod", "quest", HudAnchor.MIDDLE_LEFT, 4).title("Quest"));
 * quest.line(0, "Gather 12 oak logs").line(1, "7 / 12");
 * }</pre>
 */
@Incubating
public class HudPanel extends HudPart {

    private static final int PAD = 4;
    private static final int LINE = 10;

    private String title;
    private final String[] lines;
    private final String[] shownLines;
    private final int[] lineColors;
    private String shownTitle;
    private static final int HEAD = 16;
    private static final int STRIPE = 3;

    private AsyncImage head;
    private int stripe;
    private int extra;
    private int minWidth = 60;
    private int maxWidth = 160;
    private boolean measure = true;

    public HudPanel(String modId, String id, HudAnchor anchor, int maxLines) {
        super(modId, id, anchor, 60, 2 * PAD + 8);
        this.lines = new String[Math.max(1, maxLines)];
        this.shownLines = new String[this.lines.length];
        this.lineColors = new int[this.lines.length];
    }

    public HudPanel title(String words) {
        if (words == null ? this.title != null : !words.equals(this.title)) {
            this.title = words;
            this.measure = true;
        }
        return this;
    }

    /** Sets line {@code index}; null hides it. Lines past {@code maxLines} are ignored. */
    public HudPanel line(int index, String words) {
        if (index < 0 || index >= this.lines.length) {
            return this;
        }
        String was = this.lines[index];
        if (words == null ? was != null : !words.equals(was)) {
            this.lines[index] = words;
            this.measure = true;
        }
        return this;
    }

    /**
     * The colour of line {@code index}, such as gold for points or a role's colour; 0 for the theme's soft ink. It is
     * shifted in lightness where needed to stay readable on the panel.
     */
    public HudPanel lineColor(int index, int argb) {
        if (index >= 0 && index < this.lineColors.length) {
            this.lineColors[index] = argb;
        }
        return this;
    }

    /** A face on the left, 16 px, the card's head; null for none. */
    public HudPanel head(AsyncImage skin) {
        if ((skin == null) != (this.head == null)) {
            this.measure = true;
        }
        this.head = skin;
        return this;
    }

    /** An accent bar down the left edge in {@code argb}; 0 for none. */
    public HudPanel stripe(int argb) {
        if ((argb == 0) != (this.stripe == 0)) {
            this.measure = true;
        }
        this.stripe = argb;
        return this;
    }

    /** Width bounds in GUI pixels, panel included. */
    public HudPanel widths(int min, int max) {
        this.minWidth = min;
        this.maxWidth = Math.max(min, max);
        this.measure = true;
        return this;
    }

    @Override
    protected void update(Draw d, float partial) {
        if (fontChanged()) {
            this.measure = true;
        }
        if (!this.measure) {
            return;
        }
        this.measure = false;
        this.extra = (this.stripe != 0 ? STRIPE : 0) + (this.head != null ? HEAD + 3 : 0);
        int room = this.maxWidth - 2 * PAD - this.extra;
        int widest = 0;
        this.shownTitle = this.title == null ? null : d.ellipsize(this.title, room);
        if (this.shownTitle != null) {
            widest = d.width(this.shownTitle);
        }
        int count = 0;
        for (int i = 0; i < this.lines.length; i++) {
            this.shownLines[i] = this.lines[i] == null ? null : d.ellipsize(this.lines[i], room);
            if (this.shownLines[i] != null) {
                widest = Math.max(widest, d.width(this.shownLines[i]));
                count++;
            }
        }
        int height = PAD + (this.shownTitle != null ? LINE + 3 : 0) + Math.max(1, count) * LINE - 2 + PAD;
        if (this.head != null) {
            height = Math.max(height, 2 * PAD + HEAD);
        }
        size(Math.max(this.minWidth, Math.min(this.maxWidth, widest + 2 * PAD + this.extra)), height);
    }

    @Override
    protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        Palette p = theme.palette();
        theme.frame().panel(d, p, x, y, this.w, this.h);
        Insets frame = theme.frame().panelInsets();
        if (this.stripe != 0) {
            // on the frame's inner edge whatever its width, over the panel's whole inner height
            int sx = x + frame.left();
            int sy0 = y + frame.top();
            int sy1 = y + this.h - frame.bottom();
            int inner = theme.frame().corner() - frame.left();
            if (inner >= 2) {
                // a corner rounded well past the frame's width (Soft): the stripe takes the inner curve
                d.scissor(sx, sy0, sx + STRIPE, sy1);
                Shapes.rounded(d, sx, sy0, this.w - frame.left() - frame.right(), sy1 - sy0, inner, this.stripe);
                d.endScissor();
            } else {
                d.fill(sx, sy0, sx + STRIPE, sy1, this.stripe);
            }
            if (frame.left() <= 2 && theme.frame().corner() == 0) {
                // a thin frame that reports no corner has a cut one (Bedrock): its corner pixels go back over the stripe
                for (int cy : new int[] {sy0, sy1 - 1}) {
                    d.scissor(sx, cy, sx + 1, cy + 1);
                    theme.frame().panel(d, p, x, y, this.w, this.h);
                    d.endScissor();
                }
            }
        }
        int left = x + PAD + (this.stripe != 0 ? STRIPE : 0);
        int top = y + PAD;
        if (this.head != null) {
            PlayerHeadComponent.draw(d, p, this.head, left, y + (this.h - HEAD) / 2, HEAD);
            left += HEAD + 3;
        }
        if (this.shownTitle != null) {
            d.text(this.shownTitle, left, top, p.text());
            top += LINE;
            d.fill(left, top - 1, x + this.w - PAD, top, p.surfaceEdge());
            top += 3;
        }
        for (int i = 0; i < this.shownLines.length; i++) {
            String line = this.shownLines[i];
            if (line != null) {
                int tint = this.lineColors[i];
                d.text(line, left, top, tint == 0 ? p.textSoft() : Shapes.readable(tint, p.surface()));
                top += LINE;
            }
        }
    }
}
