package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Theme;

/**
 * A centre title and subtitle on the HUD that fade in, stay and fade out, as the game's own title does but in white
 * with the game's text shadow, whatever the theme, and with times in milliseconds. The title is drawn at twice the size over a smaller subtitle, with no
 * panel. {@link #show} starts it; the part is hidden once it has faded out. Under reduced motion it appears and
 * leaves without fading.
 *
 * <pre>{@code
 * HudTitle title = HudLayer.main().add(new HudTitle("mymod", "title", HudAnchor.CENTER));
 * title.show("Round 2", "Hide!", 300, 2000, 500);
 * }</pre>
 */
public class HudTitle extends HudPart {

    private static final int GAP = 4;
    private static final int TITLE_H = 16;
    private int titleH = TITLE_H;
    private static final int FONT_CAPS = 20;
    private static final int FONT_ROW = FONT_CAPS + 2;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int SOFT_WHITE = 0xFFE6E6E6;
    private static final int SHADOW = 0xFF3F3F3F;

    private String title = "";
    private String subtitle = "";
    private long fadeIn;
    private long stay;
    private long fadeOut;
    private long startMs = Long.MIN_VALUE;
    private boolean measure;
    private int titleWidth;
    private int subtitleWidth;

    public HudTitle(String modId, String id, HudAnchor anchor) {
        super(modId, id, anchor, 1, 1);
        this.visible = this::active;
    }

    /** Shows {@code title} over {@code subtitle} (either may be null) from now, with the three times in milliseconds. */
    public HudTitle show(String title, String subtitle, long fadeInMs, long stayMs, long fadeOutMs) {
        this.title = title == null ? "" : title;
        this.subtitle = subtitle == null ? "" : subtitle;
        this.fadeIn = Math.max(0L, fadeInMs);
        this.stay = Math.max(0L, stayMs);
        this.fadeOut = Math.max(0L, fadeOutMs);
        this.startMs = BaseComponent.clock().getAsLong();
        this.measure = true;
        return this;
    }

    /** Ends it at once. */
    public HudTitle clear() {
        this.startMs = Long.MIN_VALUE;
        return this;
    }

    /** Whether it is between {@link #show} and the end of its fade out. */
    public boolean active() {
        return this.startMs != Long.MIN_VALUE
                && BaseComponent.clock().getAsLong() - this.startMs < this.fadeIn + this.stay + this.fadeOut;
    }

    private float opacity(long elapsed) {
        if (BaseComponent.reducedMotion()) {
            return 1F;
        }
        if (elapsed < this.fadeIn) {
            return elapsed / (float) this.fadeIn;
        }
        if (elapsed < this.fadeIn + this.stay) {
            return 1F;
        }
        long out = elapsed - this.fadeIn - this.stay;
        return out < this.fadeOut ? 1F - out / (float) this.fadeOut : 0F;
    }

    @Override
    protected void update(Draw d, float partial) {
        if (fontChanged()) {
            this.measure = true;
        }
        if (this.measure) {
            this.measure = false;
            this.titleWidth = d.width(this.title) * 2;
            this.subtitleWidth = d.width(this.subtitle);
            boolean both = !this.title.isEmpty() && !this.subtitle.isEmpty();
            int rows = (this.title.isEmpty() ? 0 : this.titleH) + (this.subtitle.isEmpty() ? 0 : 8) + (both ? GAP : 0);
            size(Math.max(1, Math.max(this.titleWidth, this.subtitleWidth)), Math.max(1, rows));
        }
    }

    @Override
    protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        int alpha = Math.round(opacity(BaseComponent.clock().getAsLong() - this.startMs) * 255F);
        if (alpha < 8) {
            return;
        }
        int top = y;
        if (!this.title.isEmpty()) {
            TitleFont font = theme.frame().titleFont();
            int rowH = font != null ? FONT_ROW : TITLE_H;
            if (rowH != this.titleH) {
                this.titleH = rowH;
                this.measure = true;
            }
            if (font != null) {
                int fw = font.width(this.title, FONT_CAPS);
                int fx = x + (this.w - fw) / 2;
                int fy = top;
                font.draw(d, this.title, fx + 2, fy + 2, Shapes.alpha(SHADOW, alpha), FONT_CAPS);
                font.draw(d, this.title, fx, fy, Shapes.alpha(WHITE, alpha), FONT_CAPS);
            } else {
                d.push(x + (this.w - this.titleWidth) / 2, top, 2F);
                d.text(this.title, 1, 1, Shapes.alpha(SHADOW, alpha));
                d.text(this.title, 0, 0, Shapes.alpha(WHITE, alpha));
                d.pop();
            }
            top += rowH + GAP;
        }
        if (!this.subtitle.isEmpty()) {
            int left = x + (this.w - this.subtitleWidth) / 2;
            d.text(this.subtitle, left + 1, top + 1, Shapes.alpha(SHADOW, alpha));
            d.text(this.subtitle, left, top, Shapes.alpha(SOFT_WHITE, alpha));
        }
    }
}
