package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Redraw;

/**
 * One line that answers an action in place, "Saved" or "Name already taken", and goes away by itself: a mark in
 * the variant's colour and the text in a readable shade of it, fading out over its last {@link #FADE_MS}. A new
 * notice replaces the one shown. A click on it dismisses it, except on the line {@link PanelComponent#notice} makes, which lets a click on a widget
 * under it through; a text too long for the box is cut with "..." and
 * shown whole as the tip. Nothing shows until the first {@link #show}.
 *
 * <pre>{@code
 * NoticeComponent notice = add(new NoticeComponent(at(new Box("notice", 10, 150, 200, NoticeComponent.HEIGHT))));
 * notice.show(AlertComponent.Variant.SUCCESS, words.get("mymod.saved"));
 * }</pre>
 *
 * <p>{@link PanelComponent#notice} gives every panel one at a standard place without a box of its own.
 */
public class NoticeComponent extends BaseComponent {

    /** The line's height: one text line and a pixel above and below. */
    public static final int HEIGHT = 10;
    /** How long the fade at the end of a notice lasts. */
    public static final int FADE_MS = 300;
    /** How long a notice stays by default: errors longer, as the player has to read and act on them. */
    public static final int DEFAULT_MS = 4000;
    /** How long an {@code ERROR} notice stays by default. */
    public static final int ERROR_MS = 7000;

    private AlertComponent.Variant variant = AlertComponent.Variant.INFO;
    private String text;
    private long shownAt = -1;
    private int lifeMs;

    @Incubating
    public NoticeComponent(Box box) {
        super(box);
    }

    /** Shows {@code text} for {@link #DEFAULT_MS}, or {@link #ERROR_MS} for an error. */
    @Incubating
    public NoticeComponent show(AlertComponent.Variant variant, String text) {
        return show(variant, text, variant == AlertComponent.Variant.ERROR ? ERROR_MS : DEFAULT_MS);
    }

    /** Shows {@code text} for {@code ms}; 0 or less keeps it until {@link #clear} or the next notice. */
    @Incubating
    public NoticeComponent show(AlertComponent.Variant variant, String text, int ms) {
        this.variant = variant == null ? AlertComponent.Variant.INFO : variant;
        this.text = text == null || text.isEmpty() ? null : text;
        this.lifeMs = ms;
        this.shownAt = this.text == null ? -1 : clock().getAsLong();
        Redraw.ask();
        return this;
    }

    /** Takes the notice away at once, with no fade. */
    @Incubating
    public NoticeComponent clear() {
        this.text = null;
        this.shownAt = -1;
        Redraw.ask();
        return this;
    }

    /** The text shown now, or null once it has gone. */
    @Incubating
    public String text() {
        return showing() ? this.text : null;
    }

    @Incubating
    public AlertComponent.Variant variant() {
        return this.variant;
    }

    private boolean showing() {
        if (this.text == null) {
            return false;
        }
        if (this.lifeMs > 0 && clock().getAsLong() - this.shownAt >= this.lifeMs) {
            this.text = null;
            return false;
        }
        return true;
    }

    private float opacity() {
        if (this.lifeMs <= 0 || reducedMotion()) {
            return 1F;
        }
        long left = this.lifeMs - (clock().getAsLong() - this.shownAt);
        return left >= FADE_MS ? 1F : Math.max(0F, left / (float) FADE_MS);
    }

    static int tone(Palette p, AlertComponent.Variant variant) {
        return switch (variant) {
            case SUCCESS -> p.good();
            case WARNING -> p.warn();
            case ERROR -> p.bad();
            case INFO -> p.textSoft();
        };
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (!showing()) {
            return;
        }
        if (this.lifeMs > 0) {
            Redraw.ask();
        }
        Palette p = theme.palette();
        int a = Math.round(opacity() * 255);
        int mark = tone(p, this.variant);
        int ink = this.active() ? Ink.readable(p, mark, p.surface() | 0xFF000000, Ink.TEXT) : p.disabledText();
        int ty = this.y + (this.h - 8) / 2;
        d.fill(this.x, ty, this.x + 2, ty + 8, Shapes.alpha(this.active() ? mark : p.disabledText(), a * (mark >>> 24) / 255));
        d.textFit(this.text, this.x + 5, ty, this.w - 5, Shapes.alpha(ink, a * (ink >>> 24) / 255));
    }

    @Override
    public boolean isOver(double mx, double my) {
        return showing() && super.isOver(mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active() || button != 0 || !isOver(mx, my)) {
            return false;
        }
        clear();
        return true;
    }
}
