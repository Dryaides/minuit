package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;

/**
 * A mini panel on the HUD: an optional title over a rule, then up to {@code maxLines} lines of text, in the theme's
 * panel. It sizes itself to its text between a minimum and a maximum width; a line too long is cut with "...".
 * Lines are measured only when one changes. {@link #head} puts a player's face on the left and {@link #tint} a
 * frame in a colour, which makes it a player card.
 *
 * <pre>{@code
 * HudPanel quest = HudLayer.main().add(new HudPanel("mymod", "quest", HudAnchor.MIDDLE_LEFT, 4).title("Quest"));
 * quest.line(0, "Gather 12 oak logs").line(1, "7 / 12");
 * }</pre>
 */
public class HudPanel extends HudPart {

    private static final int PAD = 4;
    private static final int LINE = 10;

    private String title;
    private final String[] lines;
    private final String[] shownLines;
    private final int[] lineColors;
    private String shownTitle;
    private int titleH = LINE;
    private static final int HEAD = 16;

    private AsyncImage head;
    private int tint;
    private int titleColour;
    private IconArt icon;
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

    /** The frame tinted toward {@code argb} (a team colour), still in the theme's shape; 0 for none. */
    public HudPanel tint(int argb) {
        this.tint = argb;
        return this;
    }

    /** The title in {@code argb}, kept readable on the panel; 0 for the theme's ink. */
    public HudPanel titleColour(int argb) {
        this.titleColour = argb;
        return this;
    }

    /** An icon before the title (an item or a sprite); null for none. */
    public HudPanel icon(IconArt icon) {
        if ((icon == null) != (this.icon == null)) {
            this.measure = true;
        }
        this.icon = icon;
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
        this.extra = this.head != null ? HEAD + 3 : 0;
        int room = this.maxWidth - 2 * PAD - this.extra;
        int widest = 0;
        int iconW = this.icon == null ? 0 : this.icon.width() + 3;
        this.titleH = this.icon == null ? LINE : Math.max(LINE, this.icon.height() + 1);
        this.shownTitle = this.title == null ? null : d.ellipsize(this.title, room - iconW);
        if (this.shownTitle != null) {
            widest = d.width(this.shownTitle) + iconW;
        }
        int count = 0;
        for (int i = 0; i < this.lines.length; i++) {
            this.shownLines[i] = this.lines[i] == null ? null : d.ellipsize(this.lines[i], room);
            if (this.shownLines[i] != null) {
                widest = Math.max(widest, d.width(this.shownLines[i]));
                count++;
            }
        }
        int height = PAD + (this.shownTitle != null ? this.titleH + 3 : 0) + Math.max(1, count) * LINE - 2 + PAD;
        if (this.head != null) {
            height = Math.max(height, 2 * PAD + HEAD);
        }
        size(Math.max(this.minWidth, Math.min(this.maxWidth, widest + 2 * PAD + this.extra)), height);
    }

    @Override
    protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        Palette p = theme.palette();
        Palette framed = FrameTint.of(p, this.tint);
        theme.frame().panel(d, framed, x, y, this.w, this.h);
        int left = x + PAD;
        int top = y + PAD;
        if (this.head != null) {
            PlayerHeadComponent.draw(d, p, this.head, left, y + (this.h - HEAD) / 2, HEAD);
            left += HEAD + 3;
        }
        if (this.shownTitle != null) {
            int at = left;
            if (this.icon != null) {
                this.icon.draw(d, at, top + (this.titleH - this.icon.height()) / 2, p.text(), 1F);
                at += this.icon.width() + 3;
            }
            int ink = this.titleColour == 0 ? p.text() : Shapes.readable(this.titleColour, p.surface());
            d.text(this.shownTitle, at, top + (this.titleH - 8) / 2, ink);
            top += this.titleH;
            d.fill(left, top - 1, x + this.w - PAD, top, framed.surfaceEdge());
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
