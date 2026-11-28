package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;

/**
 * A key-hint panel on the HUD: an optional title over a rule, then up to {@code maxLines} {@link InputLine}s that
 * mix key caps, mouse glyphs and words. It sizes itself to the widest line, not under a minimum width; a line is
 * never cut, so keep the words short. A line is parsed only when it changes.
 *
 * <pre>{@code
 * HudKeyHints keys = HudLayer.main().add(new HudKeyHints("mymod", "keys", HudAnchor.BOTTOM_LEFT, 3).title("Paint"));
 * keys.line(0, "{mouse:left} paint").line(1, "{Ctrl+Z} undo").line(2, "{mouse:scroll-up} brush size");
 * }</pre>
 */
public class HudKeyHints extends HudPart {

    private static final int PAD = 4;
    private static final int ROW = KbdComponent.HEIGHT + 1;
    private static final int LINE = 10;
    private static final int STATUS_GAP = 8;

    private String title;
    private final String[] templates;
    private final InputLine[] lines;
    private final String[] status;
    private final int[] statusInk;
    private int minWidth = 60;
    private boolean measure = true;

    public HudKeyHints(String modId, String id, HudAnchor anchor, int maxLines) {
        super(modId, id, anchor, 60, 2 * PAD + KbdComponent.HEIGHT);
        this.templates = new String[Math.max(1, maxLines)];
        this.lines = new InputLine[this.templates.length];
        this.status = new String[this.templates.length];
        this.statusInk = new int[this.templates.length];
    }

    /**
     * A word against the right edge of line {@code index} ("ready", "3 s"), in {@code color} as 0xAARRGGBB or
     * 0xRRGGBB, or the soft text colour when 0; null removes it. The panel widens to hold the line and the word.
     */
    @Incubating
    public HudKeyHints status(int index, String word, int color) {
        if (index < 0 || index >= this.status.length) {
            return this;
        }
        String was = this.status[index];
        if (word == null ? was != null : !word.equals(was) || color != this.statusInk[index]) {
            this.status[index] = word;
            this.statusInk[index] = color;
            this.measure = true;
        }
        return this;
    }

    public HudKeyHints title(String words) {
        if (words == null ? this.title != null : !words.equals(this.title)) {
            this.title = words;
            this.measure = true;
        }
        return this;
    }

    /** Sets line {@code index} from a template (see {@link InputLine#parse}); null hides it. */
    public HudKeyHints line(int index, String template) {
        if (index < 0 || index >= this.templates.length) {
            return this;
        }
        String was = this.templates[index];
        if (template == null ? was != null : !template.equals(was)) {
            this.templates[index] = template;
            this.lines[index] = template == null ? null : InputLine.parse(template);
            this.measure = true;
        }
        return this;
    }

    public HudKeyHints minWidth(int min) {
        this.minWidth = min;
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
        int widest = this.title == null ? 0 : d.width(this.title);
        int count = 0;
        for (int i = 0; i < this.lines.length; i++) {
            InputLine line = this.lines[i];
            if (line != null) {
                String word = this.status[i];
                widest = Math.max(widest, line.width() + (word == null ? 0 : STATUS_GAP + d.width(word)));
                count++;
            }
        }
        int height = PAD + (this.title != null ? LINE + 3 : 0) + Math.max(1, count) * ROW - 1 + PAD;
        size(Math.max(this.minWidth, widest + 2 * PAD), height);
    }

    @Override
    protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        Palette p = theme.palette();
        theme.frame().panel(d, p, x, y, this.w, this.h);
        int left = x + PAD;
        int top = y + PAD;
        if (this.title != null) {
            d.text(this.title, left, top, p.text());
            top += LINE;
            d.fill(left, top - 1, x + this.w - PAD, top, p.surfaceEdge());
            top += 3;
        }
        for (int i = 0; i < this.lines.length; i++) {
            InputLine line = this.lines[i];
            if (line != null) {
                line.draw(d, theme, left, top, p.textSoft());
                String word = this.status[i];
                if (word != null) {
                    int ink = this.statusInk[i] == 0 ? p.textSoft() : this.statusInk[i] | 0xFF000000;
                    d.text(word, x + this.w - PAD - d.width(word), top + (KbdComponent.HEIGHT - 8) / 2, ink);
                }
                top += ROW;
            }
        }
    }
}
