package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;

/**
 * A screen's title line: an optional icon in the accent, the title, then a count in the soft ink right after it
 * ("Replays  4 replays"). One line, left-aligned; the count is dropped before the title is cut.
 *
 * <pre>{@code
 * add(new TitleCountComponent(new Box("title", 8, 8, 200, 10), "Replays").icon(Icon.FILM).count(n + " replays"));
 * }</pre>
 */
@Incubating
public class TitleCountComponent extends BaseComponent {
    private static final int GAP = 4;
    private static final int COUNT_GAP = 6;
    private static final int SCRIM = 0xFF0B0F16;

    private String title;
    private String count = "";
    private Icon icon;
    private boolean onScreen;

    public TitleCountComponent(Box box, String title) {
        super(box);
        this.title = title == null ? "" : title;
    }

    public TitleCountComponent title(String title) {
        this.title = title == null ? "" : title;
        return this;
    }

    /** The soft text after the title; null or empty shows none. */
    public TitleCountComponent count(String count) {
        this.count = count == null ? "" : count;
        return this;
    }

    /** A built-in icon before the title, in the theme's art and the accent; null shows none. */
    public TitleCountComponent icon(Icon icon) {
        this.icon = icon;
        return this;
    }

    /**
     * The line sits straight on a full-screen backdrop (the dimmed, blurred world) rather than on a panel: its inks
     * are then picked to read on that dark scrim, so a light theme's dark text does not vanish.
     */
    public TitleCountComponent onScreen(boolean onScreen) {
        this.onScreen = onScreen;
        return this;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        int under = this.onScreen ? SCRIM : p.surface();
        int ink = this.active() ? Ink.on(p, under) : p.disabledText();
        int soft = this.active() ? Ink.soft(p, under) : p.disabledText();
        int mark = this.onScreen ? Shapes.readable(p.accent(), under) : p.accent();
        int left = this.x;
        int right = this.x + this.w;
        int textY = this.y + Math.max(0, (this.h - 8) / 2);
        if (this.icon != null) {
            IconArt art = ItemArt.fitted(theme.icon(this.icon), Math.max(8, this.h));
            art.draw(d, left, this.y + (this.h - art.height()) / 2, this.active() ? mark : p.disabledText(), 1F);
            left += art.width() + GAP;
        }
        int tw = TextMeasure.width(this.title);
        if (left + tw > right) {
            d.text(d.ellipsize(this.title, Math.max(0, right - left)), left, textY, ink);
            return;
        }
        d.text(this.title, left, textY, ink);
        left += tw + COUNT_GAP;
        if (!this.count.isEmpty() && left + TextMeasure.width(this.count) <= right) {
            d.text(this.count, left, textY, soft);
        }
    }
}
