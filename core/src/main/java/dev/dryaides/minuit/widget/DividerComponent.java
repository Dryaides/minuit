package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;

/**
 * A horizontal rule, plain or dashed, with an optional label centred on it.
 *
 * <pre>{@code
 * add(new DividerComponent(at(new Box("rule", 10, 40, 200, 9))));
 * add(new DividerComponent(at(new Box("locked", 10, 60, 200, 9)), "locked").dashed(true));
 * }</pre>
 *
 * <p>The rule runs along the middle of the box. With a label it is drawn on each side, and a label wider than
 * the box is cut with dots. It shows and takes no input.
 */
public class DividerComponent extends BaseComponent {
    /** The height that holds a rule and a line of text. */
    public static final int HEIGHT = 9;

    private static final int DASH = 3;
    private static final int GAP = 2;
    public static final int LABEL_GAP = 4;
    private static final int RULE_ALPHA = 0xB0;

    private String label;
    private boolean dashed;
    private boolean ornament;

    /**
     * A small diamond in the palette's mark colour in the middle of a rule with no label, as under a centred title.
     */
    @Incubating
    public DividerComponent ornament(boolean ornament) {
        this.ornament = ornament;
        return this;
    }

    public DividerComponent(Box box, String label) {
        super(box);
        this.label = label == null ? "" : label;
    }

    public DividerComponent(Box box) {
        this(box, "");
    }

    public DividerComponent label(String label) {
        this.label = label == null ? "" : label;
        return this;
    }

    public String label() {
        return label;
    }

    /** True for short dashes in place of a solid line. */
    public DividerComponent dashed(boolean dashed) {
        this.dashed = dashed;
        return this;
    }

    @Override
    public DividerComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    @Override
    protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
        if (w <= 0 || h <= 0) {
            return;
        }
        Palette p = t.palette();
        int rule = Shapes.alpha(active() ? p.textFaint() : p.disabled(), RULE_ALPHA);
        int lineY = y + h / 2;
        if (label.isEmpty() && ornament) {
            int cx = x + w / 2;
            int mark = active() ? p.markInk() : p.disabled();
            for (int r = -2; r <= 2; r++) {
                int half = 2 - Math.abs(r);
                d.fill(cx - half, lineY + r, cx + half + 1, lineY + r + 1, mark);
            }
            line(d, x, cx - 5, lineY, rule, dashed);
            line(d, cx + 6, x + w, lineY, rule, dashed);
            return;
        }
        if (label.isEmpty()) {
            line(d, x, x + w, lineY, rule, dashed);
            return;
        }
        int room = Math.max(0, w - 2 * LABEL_GAP);
        String shown = d.ellipsize(label, room);
        int textW = Math.max(0, d.width(shown) - 1);
        int left = x + (w - textW) / 2;
        int ink = active() ? p.textSoft() : p.disabledText();
        d.text(shown, left, RowLook.textY(y, h) + h % 2, ink);
        line(d, x, left - LABEL_GAP, lineY, rule, dashed);
        line(d, left + textW + LABEL_GAP, x + w, lineY, rule, dashed);
    }

    public static void line(Draw d, int from, int to, int at, int color, boolean dashed) {
        if (to <= from) {
            return;
        }
        if (!dashed) {
            d.fill(from, at, to, at + 1, color);
            return;
        }
        for (int dx = from; dx < to; dx += DASH + GAP) {
            d.fill(dx, at, Math.min(dx + DASH, to), at + 1, color);
        }
    }
}
