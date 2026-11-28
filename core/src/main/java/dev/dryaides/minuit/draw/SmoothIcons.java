/*
 * Portions derived from Just Replay (gui/ui/Icons.java), Copyright 2026 vyrriox,
 * licensed under the Apache License, Version 2.0 (LICENSE-APACHE-2.0 at the repository root).
 * Modified: mapped onto minuit's Icon set, one texture per icon and size baked through ImageSource.
 */
package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.ImageSource;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * The icons a {@link FrameStyle#smooth() smooth} family wears: each a signed distance on a 24 unit grid (rounded
 * strokes), rasterised once per screen pixel size so it stays sharp at any GUI scale, strokes never under one
 * screen pixel. An icon keeps its glyph's box; with no image source, no tint or no known GUI scale it draws its
 * glyph. Icons with no drawing here keep their glyph. Render thread only.
 */
@Incubating
public final class SmoothIcons {

    private interface Sdf {
        float d(float x, float y);
    }

    private static final Map<Icon, IconArt> ART = new EnumMap<>(Icon.class);
    private static final Map<String, String> BAKED = new HashMap<>();
    private static int seen = ImageFamily.generation();
    private static float hw = 1F;

    private SmoothIcons() {
    }

    /** The smooth art of {@code icon}, or its glyph when it has none. */
    public static IconArt of(Icon icon) {
        IconArt art = ART.get(icon);
        if (art == null) {
            Sdf sdf = define(icon);
            art = sdf == null ? icon.glyph() : new Art(icon, sdf);
            ART.put(icon, art);
        }
        return art;
    }

    private record Art(Icon icon, Sdf sdf) implements IconArt {
        @Override
        public int width() {
            return this.icon.glyph().width();
        }

        @Override
        public int height() {
            return this.icon.glyph().height();
        }

        @Override
        public void draw(Draw d, int x, int y, int color, float alpha) {
            int s = d.tints() ? d.pixelScale() : 0;
            ImageSource src = ImageFamily.source();
            int side = Math.max(width(), height());
            String texture = s == 0 || src == null ? null : texture(src, this, side * s);
            if (texture == null) {
                this.icon.glyph().draw(d, x, y, color, alpha);
                return;
            }
            int a = Math.round(((color >>> 24) == 0 ? 255 : color >>> 24) * Math.max(0F, Math.min(alpha, 1F)));
            int px = side * s;
            d.push(0, 0, 1F / s);
            d.blitTinted(texture, x * s + (width() - side) * s / 2, y * s + (height() - side) * s / 2, px, px,
                    0, 0, px, px, px, px, a << 24 | color & 0xFFFFFF);
            d.pop();
        }
    }

    private static String texture(ImageSource src, Art art, int px) {
        int generation = ImageFamily.generation();
        if (seen != generation) {
            seen = generation;
            BAKED.clear();
        }
        String key = "icon/" + art.icon().name().toLowerCase(java.util.Locale.ROOT) + "_" + px;
        String id = BAKED.get(key);
        if (id == null) {
            id = src.bake(key, raster(art.sdf(), px));
            BAKED.put(key, id);
        }
        return id;
    }

    private static ImageSource.Pixels raster(Sdf sdf, int px) {
        hw = Math.max(1F, 0.62F * 24F / px);
        float zoom = (24F + 2F * Math.max(0F, hw - 1F)) / 24F;
        float unit = 24F * zoom / px;
        int[] out = new int[px * px];
        for (int j = 0; j < px; j++) {
            for (int i = 0; i < px; i++) {
                float gx = 12F + ((i + 0.5F) * unit - 12F * zoom);
                float gy = 12F + ((j + 0.5F) * unit - 12F * zoom);
                float a = clamp(0.5F - sdf.d(gx, gy) / unit);
                out[j * px + i] = Math.round(a * 255F) << 24 | 0xFFFFFF;
            }
        }
        return new ImageSource.Pixels(px, px, out);
    }

    private static Sdf define(Icon icon) {
        return switch (icon) {
            case PLAY -> round(fill(8, 6, 18.5F, 12, 8, 18), 1.2F);
            case PAUSE -> union(box(6, 5, 4.5F, 14, 1.3F), box(13.5F, 5, 4.5F, 14, 1.3F));
            case STOP -> box(6, 6, 12, 12, 2.5F);
            case SKIP_START -> union(round(fill(18, 6.5F, 10, 12, 18, 17.5F), 1F), box(5.5F, 5.5F, 2.8F, 13, 1.2F));
            case SKIP_END -> union(round(fill(6, 6.5F, 14, 12, 6, 17.5F), 1F), box(15.7F, 5.5F, 2.8F, 13, 1.2F));
            case REWIND -> union(round(fill(12, 7, 4.5F, 12, 12, 17), 0.8F), round(fill(20, 7, 12.5F, 12, 20, 17), 0.8F));
            case FAST_FORWARD -> union(round(fill(12, 7, 19.5F, 12, 12, 17), 0.8F), round(fill(4, 7, 11.5F, 12, 4, 17), 0.8F));
            case TRASH -> union(seg(3.5F, 6.5F, 20.5F, 6.5F), open(9, 6.5F, 9, 3.8F, 15, 3.8F, 15, 6.5F),
                    open(5.5F, 6.5F, 6.6F, 20.2F, 17.4F, 20.2F, 18.5F, 6.5F), seg(10, 10.5F, 10, 16), seg(14, 10.5F, 14, 16));
            case EYE -> union(ellipse(12, 12, 10, 6.5F), ring(12, 12, 3));
            case PLUS -> union(seg(12, 5, 12, 19), seg(5, 12, 19, 12));
            case SETTINGS -> gear();
            case FOLDER -> closed(3, 19, 21, 19, 21, 8.5F, 12, 8.5F, 10, 5.5F, 3, 5.5F);
            case SPEAKER -> union(speaker(), arc(12.5F, 12, 4.5F, -50, 50), arc(12.5F, 12, 8.5F, -50, 50));
            case MUTE -> union(speaker(), seg(16, 9.5F, 21, 14.5F), seg(21, 9.5F, 16, 14.5F));
            case DOWNLOAD -> union(seg(12, 3.5F, 12, 15), open(7.5F, 10.5F, 12, 15, 16.5F, 10.5F), open(4, 14, 4, 20, 20, 20, 20, 14));
            case SHARE -> union(seg(12, 15, 12, 3.5F), open(7.5F, 8, 12, 3.5F, 16.5F, 8), open(4, 14, 4, 20, 20, 20, 20, 14));
            case CHECK -> open(5, 12.5F, 10, 17.5F, 19.5F, 7);
            case CLOSE -> union(seg(6, 6, 18, 18), seg(18, 6, 6, 18));
            case PREV -> open(15, 5, 8, 12, 15, 19);
            case NEXT -> open(9, 5, 16, 12, 9, 19);
            case CARET -> open(5, 9, 12, 16, 19, 9);
            case SEARCH -> union(ring(10.5F, 10.5F, 6.5F), seg(15.5F, 15.5F, 20.5F, 20.5F));
            case SORT -> union(seg(7, 4, 7, 20), open(3.5F, 16.5F, 7, 20, 10.5F, 16.5F), seg(17, 20, 17, 4),
                    open(13.5F, 7.5F, 17, 4, 20.5F, 7.5F));
            case PIN -> union(ring(12, 10, 2.8F), arc(12, 10, 7.5F, 140, 400), seg(6.25F, 14.8F, 12, 21.5F), seg(17.75F, 14.8F, 12, 21.5F));
            case TARGET -> union(ring(12, 12, 7.5F), disc(12, 12, 1.8F), seg(12, 1.5F, 12, 5.5F), seg(12, 18.5F, 12, 22.5F),
                    seg(1.5F, 12, 5.5F, 12), seg(18.5F, 12, 22.5F, 12));
            case BOLT -> closed(13, 2.5F, 4, 13.5F, 12, 13.5F, 11, 21.5F, 20, 10.5F, 12, 10.5F);
            case DOT -> disc(12, 12, 4);
            case ARROW_UP -> union(seg(12, 19, 12, 5), open(6, 11, 12, 5, 18, 11));
            case ARROW_DOWN -> union(seg(12, 5, 12, 19), open(6, 13, 12, 19, 18, 13));
            case ARROW_LEFT, BACK -> union(seg(19, 12, 5, 12), open(11, 6, 5, 12, 11, 18));
            case ARROW_RIGHT -> union(seg(5, 12, 19, 12), open(13, 6, 19, 12, 13, 18));
            case FILM -> union(strokeBox(3.5F, 3.5F, 17, 17, 2.5F), seg(8, 3.5F, 8, 20.5F), seg(16, 3.5F, 16, 20.5F),
                    seg(3.5F, 12, 20.5F, 12), seg(3.5F, 7.75F, 8, 7.75F), seg(3.5F, 16.25F, 8, 16.25F),
                    seg(16, 7.75F, 20.5F, 7.75F), seg(16, 16.25F, 20.5F, 16.25F));
            case SAVE -> union(strokeBox(3.5F, 3.5F, 17, 17, 2.5F), open(7.5F, 3.5F, 7.5F, 8.5F, 15, 8.5F, 15, 3.5F),
                    strokeBox(7, 13, 10, 7.5F, 1));
            case PENCIL -> union(closed(15.5F, 4, 20, 8.5F, 8.5F, 20, 4, 20, 4, 15.5F), seg(13, 6.5F, 17.5F, 11));
            default -> null;
        };
    }

    private static Sdf speaker() {
        return closed(3.5F, 9.5F, 7.5F, 9.5F, 12.5F, 5, 12.5F, 19, 7.5F, 14.5F, 3.5F, 14.5F);
    }

    private static Sdf gear() {
        Sdf[] parts = new Sdf[10];
        parts[0] = ring(12, 12, 3);
        parts[1] = ring(12, 12, 6.5F);
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45 + 22.5);
            float c = (float) Math.cos(a);
            float s = (float) Math.sin(a);
            Sdf tooth = seg(12 + 7.2F * c, 12 + 7.2F * s, 12 + 9.6F * c, 12 + 9.6F * s);
            parts[2 + i] = (x, y) -> tooth.d(x, y) - hw * 0.35F;
        }
        return union(parts);
    }

    private static Sdf union(Sdf... parts) {
        return (x, y) -> {
            float d = Float.MAX_VALUE;
            for (Sdf p : parts) {
                d = Math.min(d, p.d(x, y));
            }
            return d;
        };
    }

    private static Sdf round(Sdf shape, float radius) {
        return (x, y) -> shape.d(x, y) - radius;
    }

    private static float segDistance(float x, float y, float ax, float ay, float bx, float by) {
        float px = x - ax;
        float py = y - ay;
        float ex = bx - ax;
        float ey = by - ay;
        float t = clamp((px * ex + py * ey) / Math.max(1e-6F, ex * ex + ey * ey));
        float dx = px - ex * t;
        float dy = py - ey * t;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    private static Sdf seg(float ax, float ay, float bx, float by) {
        return (x, y) -> segDistance(x, y, ax, ay, bx, by) - hw;
    }

    private static Sdf open(float... p) {
        return (x, y) -> {
            float d = Float.MAX_VALUE;
            for (int i = 0; i + 3 < p.length; i += 2) {
                d = Math.min(d, segDistance(x, y, p[i], p[i + 1], p[i + 2], p[i + 3]));
            }
            return d - hw;
        };
    }

    private static Sdf closed(float... p) {
        return (x, y) -> {
            float d = Float.MAX_VALUE;
            int n = p.length / 2;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                d = Math.min(d, segDistance(x, y, p[2 * i], p[2 * i + 1], p[2 * j], p[2 * j + 1]));
            }
            return d - hw;
        };
    }

    private static Sdf fill(float... p) {
        return (x, y) -> {
            int n = p.length / 2;
            float dx0 = x - p[0];
            float dy0 = y - p[1];
            float d = dx0 * dx0 + dy0 * dy0;
            float s = 1F;
            for (int i = 0, j = n - 1; i < n; j = i, i++) {
                float vix = p[2 * i];
                float viy = p[2 * i + 1];
                float ex = p[2 * j] - vix;
                float ey = p[2 * j + 1] - viy;
                float wx = x - vix;
                float wy = y - viy;
                float t = clamp((wx * ex + wy * ey) / Math.max(1e-6F, ex * ex + ey * ey));
                float bx = wx - ex * t;
                float by = wy - ey * t;
                d = Math.min(d, bx * bx + by * by);
                boolean c1 = y >= viy;
                boolean c2 = y < p[2 * j + 1];
                boolean c3 = ex * wy > ey * wx;
                if (c1 && c2 && c3 || !c1 && !c2 && !c3) {
                    s = -s;
                }
            }
            return s * (float) Math.sqrt(d);
        };
    }

    private static Sdf disc(float cx, float cy, float r) {
        return (x, y) -> (float) Math.hypot(x - cx, y - cy) - r;
    }

    private static Sdf ring(float cx, float cy, float r) {
        return (x, y) -> Math.abs((float) Math.hypot(x - cx, y - cy) - r) - hw;
    }

    private static Sdf ellipse(float cx, float cy, float rx, float ry) {
        float k = Math.min(rx, ry);
        return (x, y) -> Math.abs(((float) Math.hypot((x - cx) / rx, (y - cy) / ry) - 1F) * k) - hw;
    }

    private static Sdf arc(float cx, float cy, float r, float a0, float a1) {
        float ax = cx + r * (float) Math.cos(Math.toRadians(a0));
        float ay = cy + r * (float) Math.sin(Math.toRadians(a0));
        float bx = cx + r * (float) Math.cos(Math.toRadians(a1));
        float by = cy + r * (float) Math.sin(Math.toRadians(a1));
        float sweep = a1 - a0;
        return (x, y) -> {
            float dx = x - cx;
            float dy = y - cy;
            float angle = (float) Math.toDegrees(Math.atan2(dy, dx));
            float rel = ((angle - a0) % 360 + 360) % 360;
            float d = rel <= sweep ? Math.abs((float) Math.hypot(dx, dy) - r)
                    : Math.min((float) Math.hypot(x - ax, y - ay), (float) Math.hypot(x - bx, y - by));
            return d - hw;
        };
    }

    private static float boxDistance(float x, float y, float bx, float by, float w, float h, float r) {
        float hx = w / 2;
        float hy = h / 2;
        float qx = Math.abs(x - (bx + hx)) - (hx - r);
        float qy = Math.abs(y - (by + hy)) - (hy - r);
        float ox = Math.max(qx, 0);
        float oy = Math.max(qy, 0);
        return (float) Math.sqrt(ox * ox + oy * oy) + Math.min(Math.max(qx, qy), 0) - r;
    }

    private static Sdf strokeBox(float bx, float by, float w, float h, float r) {
        return (x, y) -> Math.abs(boxDistance(x, y, bx, by, w, h, r)) - hw;
    }

    private static Sdf box(float bx, float by, float w, float h, float r) {
        return (x, y) -> boxDistance(x, y, bx, by, w, h, r);
    }

    private static float clamp(float v) {
        return v < 0F ? 0F : Math.min(v, 1F);
    }
}
