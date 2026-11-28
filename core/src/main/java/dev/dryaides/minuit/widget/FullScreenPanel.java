package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;

/**
 * A panel that owns the whole window ({@link FullScreen}): a face framed or edge to edge, a header with a title and a
 * hint bar at the bottom, at the player's face opacity. A screen of any kind extends it and fills {@link #body}: a
 * map takes it whole, a list takes {@link #columns}. Every box it hands out is in screen coordinates, ready for
 * a widget without {@link #at}.
 */
public class FullScreenPanel extends PanelComponent {

    private final FullScreen.Mode mode;
    private final Box frame;
    private final HintBarComponent hints;
    private String title;
    private boolean plaque;
    private FullScreen.Look look = FullScreen.Look.NONE;
    private Theme baseTheme;

    protected FullScreenPanel(FullScreen.Mode mode, Theme theme, Words words, int screenW, int screenH) {
        super(FullScreen.theme(theme), words, FullScreen.frame(mode, screenW, screenH).x(),
                FullScreen.frame(mode, screenW, screenH).y());
        this.mode = mode;
        this.baseTheme = theme;
        this.frame = FullScreen.frame(mode, screenW, screenH);
        this.hints = add(new HintBarComponent(FullScreen.hints(this.theme, mode, this.frame)));
    }

    public FullScreen.Mode mode() {
        return this.mode;
    }

    public Box frame() {
        return this.frame;
    }

    /** Between the header and the hint bar. */
    public Box body() {
        return FullScreen.body(this.frame, true);
    }

    public Box column(int width) {
        return FullScreen.column(body(), width);
    }

    public Box[] columns(int min, int max, int most) {
        return FullScreen.columns(body(), min, max, most);
    }

    @Override
    public int width() {
        return this.frame.w();
    }

    @Override
    public int height() {
        return this.frame.h();
    }

    @Override
    public boolean fullScreen() {
        return true;
    }

    /** The title at the header's left, after the back arrow. */
    public FullScreenPanel title(String title) {
        this.title = title;
        this.plaque = false;
        return this;
    }

    /**
     * The title on a raised plate: centred on the top edge when framed, centred in the header edge to edge. With
     * {@link FullScreen.Look#barsOnly} the header bar is the plate, so the title sits centred in it, unbordered.
     */
    public FullScreenPanel plaque(String title) {
        this.title = title;
        this.plaque = true;
        return this;
    }

    /** A key cap and its verb in the hint bar, keys in {@link InputLine} syntax: a reminder, no action. */
    public FullScreenPanel hint(String keys, String verb) {
        return hint(keys, verb, null);
    }

    /** As {@link #hint(String, String)}; a click on it runs {@code run}, and so does its key when no widget takes it. */
    public FullScreenPanel hint(String keys, String verb, Runnable run) {
        this.hints.hint(keys, verb, run);
        return this;
    }

    /** This screen's own defaults for face opacity, dim, blur and background; the player's settings apply on top. */
    @Incubating
    public FullScreenPanel look(FullScreen.Look look) {
        this.look = java.util.Objects.requireNonNull(look, "look");
        super.retheme(FullScreen.theme(this.baseTheme, look));
        return this;
    }

    @Incubating
    public FullScreen.Look look() {
        return this.look;
    }

    @Override
    public void retheme(Theme theme) {
        this.baseTheme = theme;
        super.retheme(FullScreen.theme(theme, this.look));
    }

    /** Edge to edge, the theme tab sits at the header's left end, so the back arrow and the title move past it. */
    @Override
    protected int headerOffset() {
        return FullScreen.headerOffset(this.mode);
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        return super.keyPressed(key, shift) || this.hints.press(key);
    }

    @Override
    public boolean charTyped(int codepoint) {
        return super.charTyped(codepoint) || this.hints.typed(codepoint);
    }

    @Override
    protected void drawBackground(Draw d, int mx, int my) {
        FullScreen.drawFrame(d, this.theme, this.mode, this.frame, true, this.look.isBarsOnly());
        if (this.title == null) {
            return;
        }
        Palette p = this.theme.palette();
        Box header = FullScreen.header(this.theme, this.mode, this.frame);
        int textY = this.frame.y() + (FullScreen.HEADER - 8) / 2;
        TitleFont font = this.theme.frame().titleFont();
        if (!this.plaque) {
            if (font != null && font.width(this.title) <= header.w() - titleX()) {
                font.draw(d, this.title, this.frame.x() + titleX(), this.frame.y() + (FullScreen.HEADER - font.capHeight() + 1) / 2, p.text());
            } else {
                d.text(this.title, this.frame.x() + titleX(), textY, p.text());
            }
            return;
        }
        if (this.look.isBarsOnly()) {
            if (font != null && font.width(this.title) <= header.w()) {
                font.draw(d, this.title, header.x() + (header.w() - font.width(this.title)) / 2,
                        this.frame.y() + (FullScreen.HEADER - font.capHeight() + 1) / 2, p.text());
            } else {
                d.text(this.title, header.x() + (header.w() - d.width(this.title)) / 2, textY, p.text());
            }
            return;
        }
        if (font != null && font.width(this.title) + 12 > header.w()) {
            font = null;
        }
        int w = (font != null ? font.width(this.title) : d.width(this.title)) + 12;
        int h = 14;
        int x = header.x() + (header.w() - w) / 2;
        int y = this.mode == FullScreen.Mode.FRAMED ? this.frame.y() - h / 2 : this.frame.y() + (FullScreen.HEADER - h) / 2;
        this.theme.frame().panel(d, p, x, y, w, h);
        if (font != null) {
            font.draw(d, this.title, x + 6, y + (h - font.capHeight() + 1) / 2, p.text());
        } else {
            d.text(this.title, x + 6, y + (h - 8) / 2, p.text());
        }
    }
}
