package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.OfficialPalettes;
import java.util.Arrays;

/**
 * What the data widgets (donut, gauge, sparkline, heatmap, steps, timeline, kanban) draw the same way: the
 * {@link SeriesColors}, the inks on the panel's surface, and pictures made of whole pixels.
 */
final class DataLook {
    static final int COLOURS = SeriesColors.COUNT;
    private static final int TEXT_WASH = 0x28;

    private DataLook() {
    }

    /** The chart's colour for this place in its order. */
    static int seriesColour(Theme theme, int order) {
        return SeriesColors.color(theme.palette(), order);
    }

    /** The same in a chosen scheme. */
    static int seriesColour(Theme theme, SeriesPalette scheme, int order) {
        return SeriesColors.color(theme.palette(), scheme, order);
    }

    static int opaque(int color) {
        return color | 0xFF000000;
    }

    /** The surface as a solid colour, for judging contrast: a see-through family is judged on its own tint. */
    static int back(Palette p) {
        return opaque(p.surface());
    }

    private static Palette plotFrom;
    private static Palette plotPalette;

    /**
     * The face a chart plots on: the panel's surface (an inventory's grey in a light variant, the dark panel in a
     * dark one), as solid colour. A dark well under the data only hides it.
     */
    static int plotFace(Palette p) {
        return back(p);
    }

    /** {@code p} with its well turned into the {@link #plotFace}, for the frame's sunken plot and the inks on it. */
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

    /** The text on the panel's surface. */
    static int ink(Palette p, boolean active) {
        return active ? bestInk(p, back(p)) : p.disabledText();
    }

    /** The quieter text on the panel's surface; the plain one when the quieter one would be too weak. */
    static int softInk(Palette p, boolean active) {
        return active ? Ink.soft(p, back(p)) : p.disabledText();
    }

    /** The palette's ink that stands out most on a solid colour. */
    static int bestInk(Palette p, int under) {
        return Ink.on(p, under);
    }

    /** A colour moved towards the text until a shape of it reads on the surface. */
    static int readable(Palette p, int color) {
        return Ink.readable(p, color, back(p), Ink.MARK);
    }

    /** A well of nothing: the part of a shape that is not filled in. */
    static int wash(Palette p) {
        return Shapes.alpha(opaque(bestInk(p, back(p))), TEXT_WASH);
    }

    /** A colour faded for a disabled widget. */
    static int faded(Palette p, int color) {
        return Shapes.mix(opaque(color), back(p), 0.55F);
    }

    /** The clockwise turn from the top, from 0 to 1. */
    static double turnOf(double dx, double dy) {
        double turn = Math.atan2(dx, -dy) / (2D * Math.PI);
        return turn < 0D ? turn + 1D : turn;
    }

    /**
     * Draws a square picture of cells, one a pixel, as horizontal runs: runs never overlap, so a translucent colour
     * stays even and no seam can show between two rectangles of a curve. A run equal to one in the row above extends
     * it down, and all go out as one {@link Draw#fills} group. A cell of -1 is left out, and so is a colour with no
     * alpha. A frame allocates nothing.
     */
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

    /** A one pixel outline, corners included once, so a translucent colour stays even. */
    static void outline(Draw d, int left, int top, int width, int height, int color) {
        d.fill(left, top, left + width, top + 1, color);
        d.fill(left, top + height - 1, left + width, top + height, color);
        d.fill(left, top + 1, left + 1, top + height - 1, color);
        d.fill(left + width - 1, top + 1, left + width, top + height - 1, color);
    }

    /** A small picture from strings, {@code #} for a pixel. */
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

    /** A number without the locale's marks and without a useless ".0". */
    static String number(double value) {
        if (value != value) {
            return "-";
        }
        return ChartComponent.plain(value, Math.abs(value) >= 100D ? 0 : 1, true);
    }
}
