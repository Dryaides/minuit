/*
 * Portions derived from Just Replay (gui/ui/Paint.java), Copyright 2026 vyrriox,
 * licensed under the Apache License, Version 2.0 (LICENSE-APACHE-2.0 at the repository root).
 * Modified: drawn through minuit's Draw and ImageSource, with a pixel fallback.
 */
package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.ImageSource;

import java.util.HashMap;
import java.util.Map;

/**
 * Rounded rectangles, rings and soft shadows drawn in screen pixels: each shape is a small texture of side
 * {@code 2c+1} whose alpha comes from a signed distance, baked once per (kind, c, r, param) through the installed
 * {@link ImageSource}, and drawn as a nine-slice under {@code push(0, 0, 1 / pixelScale)}: corners 1:1, edges and
 * centre stretch the middle texel. A renderer with no image source, no tint or no known GUI scale gets the pixel
 * shapes of {@link Shapes}. Coordinates and radii are in the current units; render thread only.
 */
@Incubating
public final class RoundShapes {

    private static final int FILL = 0;
    private static final int RING = 1;
    private static final int SOFT = 2;

    private static final Map<Long, String> BAKED = new HashMap<>();
    private static int seen = ImageFamily.generation();
    private static final int[] BOXES = new int[9 * 8];

    private RoundShapes() {
    }

    /** A filled rounded rectangle. */
    public static void fill(Draw d, int x, int y, int w, int h, float radius, int color) {
        fill(d, x, y, w, h, radius, color, color);
    }

    /** A filled rounded rectangle shaded from {@code top} to {@code bottom}. */
    public static void fill(Draw d, int x, int y, int w, int h, float radius, int top, int bottom) {
        if (w <= 0 || h <= 0 || (top >>> 24) == 0 && (bottom >>> 24) == 0) {
            return;
        }
        int s = scale(d);
        if (s == 0) {
            Shapes.rounded(d, x, y, w, h, Math.round(radius), Shapes.mix(top, bottom, 0.5F));
            return;
        }
        int x0 = x * s, y0 = y * s, x1 = (x + w) * s, y1 = (y + h) * s;
        int r = Math.min(Math.round(radius * s), Math.min(x1 - x0, y1 - y0) / 2);
        nineSlice(d, shape(FILL, r, r, 0), r, x0, y0, x1, y1, s, top, bottom);
    }

    /** A hairline border inside the box, half a GUI pixel thick, at least one screen pixel. */
    public static void ring(Draw d, int x, int y, int w, int h, float radius, int color) {
        ring(d, x, y, w, h, radius, color, color);
    }

    public static void ring(Draw d, int x, int y, int w, int h, float radius, int top, int bottom) {
        if (w <= 0 || h <= 0) {
            return;
        }
        int s = scale(d);
        if (s == 0) {
            Shapes.ring(d, x, y, w, h, Math.round(radius), Shapes.mix(top, bottom, 0.5F));
            return;
        }
        int x0 = x * s, y0 = y * s, x1 = (x + w) * s, y1 = (y + h) * s;
        int min = Math.min(x1 - x0, y1 - y0);
        int t = Math.max(1, Math.round(s * 0.5F));
        if (min < 2 * t + 1) {
            nineSlice(d, shape(FILL, 0, 0, 0), 0, x0, y0, x1, y1, s, top, bottom);
            return;
        }
        int r = Math.min(Math.round(radius * s), min / 2);
        int c = Math.max(r, t);
        nineSlice(d, shape(RING, c, r, t), c, x0, y0, x1, y1, s, top, bottom);
    }

    /** A 1 px ring around a part of {@code frame}: {@link #ring} when the family is smooth, else {@link Shapes#ring}. */
    public static void ringFor(FrameStyle frame, Draw d, int x, int y, int w, int h, int r, int color) {
        if (frame.smooth()) {
            ring(d, x, y, w, h, r, color);
        } else {
            Shapes.ring(d, x, y, w, h, r, color);
        }
    }

    /** A soft shadow spreading {@code blur} units around the box. */
    public static void shadow(Draw d, int x, int y, int w, int h, float radius, float blur, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) {
            return;
        }
        int s = scale(d);
        if (s == 0) {
            Shapes.rounded(d, x, y + 1, w, h, Math.round(radius), Shapes.alpha(color, (color >>> 24) / 2));
            return;
        }
        int b = Math.max(1, Math.round(blur * s));
        int x0 = x * s, y0 = y * s, x1 = (x + w) * s, y1 = (y + h) * s;
        int r = Math.min(Math.round(radius * s), Math.min(x1 - x0, y1 - y0) / 2);
        int c = r + b;
        nineSlice(d, shape(SOFT, c, c, b), c, x0 - b, y0 - b, x1 + b, y1 + b, s, color, color);
    }

    /** A disc of diameter {@code side}. */
    public static void circle(Draw d, int x, int y, int side, int color) {
        fill(d, x, y, side, side, side / 2F, color);
    }

    /** Screen pixels per unit, or 0 when this renderer cannot draw baked shapes. */
    private static int scale(Draw d) {
        if (!d.tints() || ImageFamily.source() == null) {
            return 0;
        }
        return d.pixelScale();
    }

    /**
     * The nine tiles of a {@code 2c+1} texture over the screen box; a vertical shade goes out as horizontal
     * bands of tiles, each in the colour at its middle, at most 16 bands over the middle row.
     */
    private static void nineSlice(Draw d, String texture, int c, int x0, int y0, int x1, int y1, int s,
                                  int top, int bottom) {
        if (texture == null) {
            d.push(0, 0, 1F / s);
            d.gradient(x0, y0, x1, y1, top, top, bottom, bottom);
            d.pop();
            return;
        }
        int n = 2 * c + 1;
        int[] xs = {x0, x0 + c, x1 - c, x1};
        int[] ys = {y0, y0 + c, y1 - c, y1};
        int[] us = {0, c, c + 1};
        int[] spans = {c, 1, c};
        d.push(0, 0, 1F / s);
        if (top == bottom) {
            int count = 0;
            for (int j = 0; j < 3; j++) {
                for (int i = 0; i < 3; i++) {
                    count = tile(xs, ys, us, spans, i, j, count);
                }
            }
            d.blitTintedTiles(texture, BOXES, count, n, n, top);
        } else {
            // Every band textured: a vertex-colour fill beside tinted tiles lands a shade off on some renderers.
            int h = y1 - y0;
            row(d, texture, n, xs, ys, us, spans, 0, Shapes.mix(top, bottom, (ys[1] - y0) / 2F / h));
            row(d, texture, n, xs, ys, us, spans, 2, Shapes.mix(top, bottom, (ys[2] + y1 - 2F * y0) / 2F / h));
            int mid = ys[2] - ys[1];
            int bands = Math.max(1, Math.min(16, mid / 6));
            int from = ys[1];
            for (int k = 1; k <= bands && mid > 0; k++) {
                int to = ys[1] + mid * k / bands;
                bandRow(d, texture, n, xs, us, spans, from, to, Shapes.mix(top, bottom, (from + to - 2F * y0) / 2F / h));
                from = to;
            }
        }
        d.pop();
    }

    /** The middle row's tiles over screen rows {@code from} to {@code to}, in one colour. */
    private static void bandRow(Draw d, String texture, int n, int[] xs, int[] us, int[] spans, int from, int to, int argb) {
        int[] ys = {from, from, to, to};
        int count = 0;
        for (int i = 0; i < 3; i++) {
            count = tile(xs, ys, us, spans, i, 1, count);
        }
        if (count > 0) {
            d.blitTintedTiles(texture, BOXES, count, n, n, argb);
        }
    }

    private static void row(Draw d, String texture, int n, int[] xs, int[] ys, int[] us, int[] spans, int j, int argb) {
        int count = 0;
        for (int i = 0; i < 3; i++) {
            count = tile(xs, ys, us, spans, i, j, count);
        }
        d.blitTintedTiles(texture, BOXES, count, n, n, argb);
    }

    private static int tile(int[] xs, int[] ys, int[] us, int[] spans, int i, int j, int count) {
        int w = xs[i + 1] - xs[i];
        int h = ys[j + 1] - ys[j];
        if (w <= 0 || h <= 0) {
            return count;
        }
        int at = count * 8;
        BOXES[at] = xs[i];
        BOXES[at + 1] = ys[j];
        BOXES[at + 2] = w;
        BOXES[at + 3] = h;
        BOXES[at + 4] = us[i];
        BOXES[at + 5] = us[j];
        BOXES[at + 6] = spans[i];
        BOXES[at + 7] = spans[j];
        return count + 1;
    }

    /** The baked texture of one shape, or null when the source could not take it. */
    private static String shape(int kind, int c, int r, int param) {
        int generation = ImageFamily.generation();
        if (seen != generation) {
            seen = generation;
            BAKED.clear();
        }
        long key = (long) kind << 48 | (long) c << 32 | (long) r << 16 | param;
        String id = BAKED.get(key);
        if (id != null) {
            return id;
        }
        ImageSource src = ImageFamily.source();
        if (src == null) {
            return null;
        }
        id = src.bake("round/" + kind + "_" + c + "_" + r + "_" + param, pixels(kind, c, r, param));
        BAKED.put(key, id);
        return id;
    }

    /** White texels whose alpha is the coverage of the shape: filled, a ring {@code param} thick, or a blob fading over {@code param}. */
    static ImageSource.Pixels pixels(int kind, int c, int r, int param) {
        int n = 2 * c + 1;
        int[] out = new int[n * n];
        float half = n / 2F;
        float inner = half - r;
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                float qx = Math.abs(i + 0.5F - half) - inner;
                float qy = Math.abs(j + 0.5F - half) - inner;
                float ox = Math.max(qx, 0F);
                float oy = Math.max(qy, 0F);
                float sd = (float) Math.sqrt(ox * ox + oy * oy) + Math.min(Math.max(qx, qy), 0F) - r;
                float a;
                if (kind == FILL) {
                    a = clamp(0.5F - sd);
                } else if (kind == RING) {
                    a = clamp(0.5F - sd) - clamp(0.5F - (sd + param));
                } else {
                    float t = clamp(-sd / (2F * param));
                    a = t * t * (3F - 2F * t);
                }
                out[j * n + i] = Math.round(clamp(a) * 255F) << 24 | 0xFFFFFF;
            }
        }
        return new ImageSource.Pixels(n, n, out);
    }

    private static float clamp(float v) {
        return v < 0F ? 0F : Math.min(v, 1F);
    }
}
