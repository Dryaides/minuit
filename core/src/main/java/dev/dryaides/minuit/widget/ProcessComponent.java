package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Maths;

/**
 * The furnace's progress arrow or its burn flame: a shape in the track colour that fills with
 * {@link #fraction}, the arrow from left to right and the flame from the bottom up. The shape grows with the box;
 * the furnace's 22 by 15 arrow and 14 by 14 flame are the sizes to start from.
 *
 * <pre>{@code
 * ProcessComponent arrow = add(new ProcessComponent(at(new Box("arrow", 80, 30, 22, 15)), ProcessComponent.Kind.ARROW));
 * arrow.fraction = 0.68F;
 * }</pre>
 */
@Incubating
public class ProcessComponent extends BaseComponent {

    public enum Kind { ARROW, FLAME }

    private static final String[] FLAME = {
            "....#....",
            "....##...",
            "...###...",
            "..####.#.",
            "..#######",
            ".########",
            ".########",
            ".########",
            ".########",
            "..######.",
            "...####..",
    };

    private final Kind kind;
    private float fraction;
    private int color;

    public ProcessComponent(Box box, Kind kind) {
        super(box);
        this.kind = kind;
    }

    /** Sets {@link #fraction}: 0 to 1, clamped when drawn. */
    @Incubating
    public ProcessComponent fraction(float fraction) {
        this.fraction = fraction;
        return this;
    }

    @Incubating
    public float fraction() {
        return this.fraction;
    }

    /** Sets {@link #color}; 0 takes the theme's accent. */
    @Incubating
    public ProcessComponent color(int color) {
        this.color = color;
        return this;
    }

    @Incubating
    public int color() {
        return this.color;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        float f = Maths.clamp(this.fraction, 0F, 1F);
        int fill = this.color != 0 ? this.color : p.accent();
        if (this.kind == Kind.ARROW) {
            arrow(d, this.x, this.y, this.w, this.h, p.track(), 0, this.w);
            int cut = Math.round(f * this.w);
            if (cut > 0) {
                arrow(d, this.x, this.y, this.w, this.h, fill, 0, cut);
            }
        } else {
            int scale = Math.max(1, Math.min(this.w / 9, this.h / FLAME.length));
            int fx = this.x + (this.w - 9 * scale) / 2;
            int fy = this.y + (this.h - FLAME.length * scale) / 2;
            int total = FLAME.length * scale;
            int lit = Math.round(f * total);
            flame(d, fx, fy, scale, p.track(), 0, total);
            if (lit > 0) {
                flame(d, fx, fy, scale, fill, total - lit, total);
            }
        }
    }

    static void arrow(Draw d, int x, int y, int w, int h, int color, int from, int to) {
        double half = (h - 1) / 2.0;
        int shaft = Math.max(1, (h / 3) | 1);
        int head = Math.max(2, h / 2 + 1);
        for (int r = 0; r < h; r++) {
            double off = Math.abs(r - half);
            boolean onShaft = off <= shaft / 2.0;
            int left = onShaft ? 0 : w - head;
            int right = w - (int) Math.round(off * head / (half + 0.5));
            int a = Math.max(left, from);
            int b = Math.min(right, to);
            if (b > a) {
                d.fill(x + a, y + r, x + b, y + r + 1, color);
            }
        }
    }

    private static void flame(Draw d, int x, int y, int scale, int color, int fromY, int toY) {
        for (int r = 0; r < FLAME.length; r++) {
            int top = Math.max(r * scale, fromY);
            int bottom = Math.min((r + 1) * scale, toY);
            if (bottom <= top) {
                continue;
            }
            String row = FLAME[r];
            int c = 0;
            while (c < row.length()) {
                if (row.charAt(c) != '#') {
                    c++;
                    continue;
                }
                int start = c;
                while (c < row.length() && row.charAt(c) == '#') {
                    c++;
                }
                d.fill(x + start * scale, y + top, x + c * scale, y + bottom, color);
            }
        }
    }
}
