package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.SeriesPalette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.OfficialPalettes;
import java.util.Arrays;

final class DataLook {
    static final int COLOURS = SeriesColors.COUNT;
    private static final int TEXT_WASH = 0x28;

    private DataLook() {
    }

    static int seriesColour(Theme theme, int order) {
        return SeriesColors.color(theme.palette(), order);
    }

    static int seriesColour(Theme theme, SeriesPalette scheme, int order) {
        return SeriesColors.color(theme.palette(), scheme, order);
    }

    static int opaque(int color) {
        return color | 0xFF000000;
    }

    static int back(Palette p) {
        return opaque(p.surface());
    }

    private static Palette plotFrom;
    private static Palette plotPalette;

    static int plotFace(Palette p) {
        return back(p);
    }

    static synchronized Palette plotPalette(Palette p) {
        if (plotFrom != p) {
            plotPalette = OfficialPalettes.derive(p, new Palette(p.frame(), p.frameDark(), p.frameLight(), p.trim(), p.surface(),
                    p.surfaceEdge(), p.section(), p.surface(), p.wellEdge(), p.text(), p.textSoft(), p.textFaint(), p.raised(),
                    p.raisedHover(), p.raisedText(), p.primary(), p.primaryHover(), p.primaryText(), p.accent(),
                    p.accentDeep(), p.good(), p.warn(), p.bad(), p.destructive(), p.destructiveHover(),
                    p.destructiveText(), p.track(), p.disabled(), p.disabledText(), p.shadow(), p.link(), p.backdrop(), p.line(), p.mark(), p.slot()));
            plotFrom = p;
        }
        return plotPalette;
    }

    static int ink(Palette p, boolean active) {
        return active ? bestInk(p, back(p)) : p.disabledText();
    }

    static int softInk(Palette p, boolean active) {
        return active ? Ink.soft(p, back(p)) : p.disabledText();
    }

    static int bestInk(Palette p, int under) {
        return Ink.on(p, under);
    }

    static int readable(Palette p, int color) {
        return Ink.readable(p, color, back(p), Ink.MARK);
    }

    static int wash(Palette p) {
        return Shapes.alpha(opaque(bestInk(p, back(p))), TEXT_WASH);
    }

    static int faded(Palette p, int color) {
        return Shapes.mix(opaque(color), back(p), 0.55F);
    }

    static double turnOf(double dx, double dy) {
        double turn = Math.atan2(dx, -dy) / (2D * Math.PI);
        return turn < 0D ? turn + 1D : turn;
    }

    static void cells(Draw d, int left, int top, int side, int[] cells, int[] colours) {
        int[][] s = CELL_SCRATCH.get();
        if (s[1].length < side + 1) {
            s[1] = new int[side + 1];
            s[2] = new int[side + 1];
        }
        int[] rects = s[0];
        int[] prev = s[1];
        int[] cur = s[2];
        int n = 0;
        int prevN = 0;
        int at = 0;
        for (int row = 0; row < side; row++) {
            int curN = 0;
            int p = 0;
            int runColor = 0;
            int runFrom = 0;
            for (int col = 0; col <= side; col++) {
                int color = 0;
                if (col < side) {
                    int cell = cells[at++];
                    color = cell < 0 ? 0 : colours[cell];
                }
                if (color != runColor) {
                    if (runColor >>> 24 != 0) {
                        int x0 = left + runFrom;
                        int x1 = left + col;
                        while (p < prevN && rects[prev[p] * 5] < x0) {
                            p++;
                        }
                        int k = p < prevN ? prev[p] : -1;
                        if (k >= 0 && rects[k * 5] == x0 && rects[k * 5 + 2] == x1 && rects[k * 5 + 4] == runColor) {
                            rects[k * 5 + 3] = top + row + 1;
                        } else {
                            if ((n + 1) * 5 > rects.length) {
                                rects = Arrays.copyOf(rects, rects.length * 2);
                                s[0] = rects;
                            }
                            k = n++;
                            rects[k * 5] = x0;
                            rects[k * 5 + 1] = top + row;
                            rects[k * 5 + 2] = x1;
                            rects[k * 5 + 3] = top + row + 1;
                            rects[k * 5 + 4] = runColor;
                        }
                        cur[curN++] = k;
                    }
                    runColor = color;
                    runFrom = col;
                }
            }
            int[] swap = prev;
            prev = cur;
            cur = swap;
            prevN = curN;
        }
        if (n > 0) {
            d.fills(rects, n);
        }
    }

    /** This thread's buffers for {@link #cells}: the runs, x0, y0, x1, y1, argb each, and two rows of run indices. */
    private static final ThreadLocal<int[][]> CELL_SCRATCH =
            ThreadLocal.withInitial(() -> new int[][] {new int[5 * 256], new int[0], new int[0]});

    static void outline(Draw d, int left, int top, int width, int height, int color) {
        d.fill(left, top, left + width, top + 1, color);
        d.fill(left, top + height - 1, left + width, top + height, color);
        d.fill(left, top + 1, left + 1, top + height - 1, color);
        d.fill(left + width - 1, top + 1, left + width, top + height - 1, color);
    }

    static void art(Draw d, String[] rows, int left, int top, int color) {
        for (int row = 0; row < rows.length; row++) {
            String line = rows[row];
            for (int col = 0; col < line.length(); col++) {
                if (line.charAt(col) == '#') {
                    d.fill(left + col, top + row, left + col + 1, top + row + 1, color);
                }
            }
        }
    }

    static String number(double value) {
        if (value != value) {
            return "-";
        }
        return ChartComponent.plain(value, Math.abs(value) >= 100D ? 0 : 1, true);
    }

    static void tick(Draw d, double cx, double cy, double sx, double sy, double from, double to, int ink, int shadow) {
        double big = Math.max(Math.abs(sx), Math.abs(sy));
        int count = (int) Math.round((to - from) * big) + 1;
        double ox = cx + sx * to;
        double oy = cy + sy * to;
        double stepX = sx / big;
        double stepY = sy / big;
        for (int pass = shadow != 0 ? 0 : 1; pass < 2; pass++) {
            int shift = pass == 0 ? 1 : 0;
            int colour = pass == 0 ? shadow : ink;
            for (int k = 0; k < count; k++) {
                int px = (int) Math.round(ox - stepX * k) + shift;
                int py = (int) Math.round(oy - stepY * k) + shift;
                d.fill(px, py, px + 1, py + 1, colour);
            }
        }
    }
}
