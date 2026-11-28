package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.internal.Maths;

/**
 * An icon drawn pixel by pixel in the text colour, so it needs no texture atlas. 'X' is a pixel, 'h' a
 * half-tone pixel: the same colour at half its alpha. '1', '2' and '3' (incubating) are the ink stepped a quarter,
 * a half and three quarters of the way to black, for inner detail and a shaded lower edge.
 */
public record Glyph(String... rows) implements IconArt {

    /** The flight path marker, 16x16: a ring with a stub left, right and up; pin it on the direction of travel. Incubating. */
    @Incubating
    public static final Glyph FLIGHT_PATH = IconGlyphs16.FLIGHT_PATH;

    /** The retrograde twin of {@link #FLIGHT_PATH}, 16x16: the same ring with an X inside; pin it opposite the direction of travel. Incubating. */
    @Incubating
    public static final Glyph FLIGHT_PATH_RETRO = IconGlyphs16.FLIGHT_PATH_RETRO;

    @Override
    public int width() {
        return this.rows[0].length();
    }

    @Override
    public int height() {
        return this.rows.length;
    }

    @Override
    public void draw(Draw d, int x, int y, int color, float alpha) {
        int a = Math.round(((color >>> 24) == 0 ? 255 : color >>> 24) * Maths.clamp(alpha, 0F, 1F));
        int tinted = (a << 24) | (color & 0xFFFFFF);
        int n = fillRuns(RUNS.get(), 0, x, y, 'X', tinted);
        n = fillRuns(RUNS.get(), n, x, y, 'h', ((a / 2) << 24) | (color & 0xFFFFFF));
        for (int level = 1; level <= 3; level++) {
            n = fillRuns(RUNS.get(), n, x, y, (char) ('0' + level), (a << 24) | shade(color, level));
        }
        d.fills(RUNS.get(), n);
    }

    /** This thread's run buffer, x0, y0, x1, y1, argb per run, grown as a larger glyph needs; a frame allocates nothing. */
    private static final ThreadLocal<int[]> RUNS = ThreadLocal.withInitial(() -> new int[5 * 64]);

    static int shade(int color, int level) {
        int keep = 4 - level;
        int r = ((color >> 16) & 0xFF) * keep / 4;
        int g = ((color >> 8) & 0xFF) * keep / 4;
        int b = (color & 0xFF) * keep / 4;
        return (r << 16) | (g << 8) | b;
    }

    /** This glyph turned clockwise by {@code quarters} quarter turns, pixel for pixel. */
    @Incubating
    public Glyph turned(int quarters) {
        Glyph g = this;
        for (int q = Math.floorMod(quarters, 4); q > 0; q--) {
            int w = g.width();
            int h = g.height();
            String[] out = new String[w];
            for (int col = 0; col < w; col++) {
                StringBuilder line = new StringBuilder(h);
                for (int row = h - 1; row >= 0; row--) {
                    line.append(g.rows[row].charAt(col));
                }
                out[col] = line.toString();
            }
            g = new Glyph(out);
        }
        return g;
    }

    private int fillRuns(int[] runs, int n, int x, int y, char mark, int tinted) {
        for (int row = 0; row < this.rows.length; row++) {
            String line = this.rows[row];
            int start = -1;
            for (int col = 0; col <= line.length(); col++) {
                boolean on = col < line.length() && line.charAt(col) == mark;
                if (on && start < 0) {
                    start = col;
                } else if (!on && start >= 0) {
                    if ((n + 1) * 5 > runs.length) {
                        runs = java.util.Arrays.copyOf(runs, runs.length * 2);
                        RUNS.set(runs);
                    }
                    int at = n * 5;
                    runs[at] = x + start;
                    runs[at + 1] = y + row;
                    runs[at + 2] = x + col;
                    runs[at + 3] = y + row + 1;
                    runs[at + 4] = tinted;
                    n++;
                    start = -1;
                }
            }
        }
        return n;
    }
}
