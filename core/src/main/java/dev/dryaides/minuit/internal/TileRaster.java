package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.ItemView;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

// Render thread only.
public final class TileRaster extends Draw {

    private static final ImageSource.Pixels MISSING = new ImageSource.Pixels(0, 0, new int[0]);
    private static final Map<String, ImageSource.Pixels> TEXELS = new HashMap<>();
    private static int texelsGeneration = Integer.MIN_VALUE;
    private static volatile ToIntFunction<String> measure;

    public record Run(String text, float x, float y, float scale, int argb) {
    }

    private final List<Run> runs = new ArrayList<>();

    private int w;
    private int h;
    private int[] argb = new int[0];
    private final Deque<float[]> poses = new ArrayDeque<>();
    private final Deque<int[]> clips = new ArrayDeque<>();
    private float dx;
    private float dy;
    private float scale = 1F;

    public void begin(int w, int h) {
        this.w = Math.max(1, w);
        this.h = Math.max(1, h);
        if (this.argb.length < this.w * this.h) {
            this.argb = new int[this.w * this.h];
        } else {
            Arrays.fill(this.argb, 0, this.w * this.h, 0);
        }
        this.poses.clear();
        this.clips.clear();
        this.runs.clear();
        this.dx = 0F;
        this.dy = 0F;
        this.scale = 1F;
    }

    public boolean same(int[] other) {
        int n = this.w * this.h;
        if (other == null || other.length != n) {
            return false;
        }
        for (int i = 0; i < n; i++) {
            if (other[i] != this.argb[i]) {
                return false;
            }
        }
        return true;
    }

    public int[] copy() {
        return Arrays.copyOf(this.argb, this.w * this.h);
    }

    @Override
    protected void rect(int x0, int y0, int x1, int y1, int color) {
        if ((color >>> 24) == 0) {
            return;
        }
        int ax = Math.round(this.dx + x0 * this.scale);
        int ay = Math.round(this.dy + y0 * this.scale);
        int bx = Math.round(this.dx + x1 * this.scale);
        int by = Math.round(this.dy + y1 * this.scale);
        int[] clip = this.clips.peek();
        ax = Math.max(ax, clip == null ? 0 : Math.max(0, clip[0]));
        ay = Math.max(ay, clip == null ? 0 : Math.max(0, clip[1]));
        bx = Math.min(bx, clip == null ? this.w : Math.min(this.w, clip[2]));
        by = Math.min(by, clip == null ? this.h : Math.min(this.h, clip[3]));
        for (int y = ay; y < by; y++) {
            int row = y * this.w;
            for (int x = ax; x < bx; x++) {
                this.argb[row + x] = RasterDraw.over(color, this.argb[row + x]);
            }
        }
    }

    /** The game font's width of a string in font pixels; installed by the port's world pass before it draws. */
    public static void measure(ToIntFunction<String> width) {
        measure = width;
    }

    public List<Run> runs() {
        return this.runs;
    }

    @Override
    protected void string(String text, int x, int y, int color) {
        if (text == null || text.isEmpty() || (color >>> 24) == 0) {
            return;
        }
        float left = this.dx + x * this.scale;
        float top = this.dy + y * this.scale;
        float right = left + width(text) * this.scale;
        float bottom = top + 8 * this.scale;
        int[] clip = this.clips.peek();
        int x0 = clip == null ? 0 : Math.max(0, clip[0]);
        int y0 = clip == null ? 0 : Math.max(0, clip[1]);
        int x1 = clip == null ? this.w : Math.min(this.w, clip[2]);
        int y1 = clip == null ? this.h : Math.min(this.h, clip[3]);
        // a line half out of a scroll box goes rather than spill over its edge: the font cannot be clipped
        if (top < y0 - 1 || bottom > y1 + 1 || left >= x1 || right <= x0 || left < x0 - 1) {
            return;
        }
        String shown = right > x1 + 1 ? cut(text, (int) Math.floor((x1 - left) / this.scale)) : text;
        if (!shown.isEmpty()) {
            this.runs.add(new Run(shown, left, top, this.scale, color));
        }
    }

    @Override
    public int width(String text) {
        if (text == null) {
            return 0;
        }
        ToIntFunction<String> m = measure;
        return m != null ? m.applyAsInt(text) : text.length() * 6;
    }

    @Override
    public String cut(String text, int maxWidth) {
        if (text == null || width(text) <= maxWidth) {
            return text;
        }
        int end = text.length();
        while (end > 0 && width(text.substring(0, end)) > maxWidth) {
            end = text.offsetByCodePoints(end, -1);
        }
        return text.substring(0, end);
    }

    @Override
    public void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH, float alpha) {
        paint(texture, x, y, w, h, u, v, w, h, texW, texH, 0xFFFFFF, alpha);
    }

    @Override
    public void image(String texture, int x, int y, int w, int h, int texW, int texH, float alpha) {
        paint(texture, x, y, w, h, 0, 0, texW, texH, texW, texH, 0xFFFFFF, alpha);
    }

    @Override
    public void blitRegion(String texture, int x, int y, int w, int h, int u, int v, int regionW, int regionH,
                           int texW, int texH, float alpha) {
        paint(texture, x, y, w, h, u, v, regionW, regionH, texW, texH, 0xFFFFFF, alpha);
    }

    @Override
    public void blitTinted(String texture, int x, int y, int w, int h, int u, int v, int regionW, int regionH,
                           int texW, int texH, int argb) {
        paint(texture, x, y, w, h, u, v, regionW, regionH, texW, texH, argb & 0xFFFFFF, (argb >>> 24) / 255F);
    }

    @Override
    public void item(String itemId, int x, int y) {
        ImageSource.Pixels icon = ItemIcon.of(this, itemId, 16);
        if (icon != null) {
            paint(icon, x, y, 16, 16, 0, 0, icon.w(), icon.h(), 0xFFFFFF, 1F);
        }
    }

    @Override
    public void item(ItemView item, int x, int y) {
        item(item.id(), x, y);
    }

    @Override
    public ImageSource.Pixels texels(String texture) {
        ImageSource source = ImageFamily.source();
        if (source == null || texture == null) {
            return null;
        }
        int generation = ImageFamily.generation();
        if (generation != texelsGeneration || TEXELS.size() > 256) {
            TEXELS.clear();
            texelsGeneration = generation;
        }
        ImageSource.Pixels px = TEXELS.get(texture);
        if (px == null) {
            px = source.read(texture);
            TEXELS.put(texture, px == null ? MISSING : px);
        }
        return px == MISSING ? null : px;
    }

    private void paint(String texture, int x, int y, int w, int h, int u, int v, int regionW, int regionH,
                       int texW, int texH, int rgb, float alpha) {
        ImageSource.Pixels px = texels(texture);
        if (px != null && texW > 0 && texH > 0) {
            double sx = px.w() / (double) texW;
            double sy = px.h() / (double) texH;
            paint(px, x, y, w, h, u * sx, v * sy, regionW * sx, regionH * sy, rgb, alpha);
        }
    }

    private void paint(ImageSource.Pixels px, int x, int y, int w, int h, double u, double v, double regionW,
                       double regionH, int rgb, float alpha) {
        float a = faded(alpha);
        if (a <= 0F || w <= 0 || h <= 0 || px.w() == 0) {
            return;
        }
        int ax = Math.round(this.dx + x * this.scale);
        int ay = Math.round(this.dy + y * this.scale);
        int bx = Math.round(this.dx + (x + w) * this.scale);
        int by = Math.round(this.dy + (y + h) * this.scale);
        int[] clip = this.clips.peek();
        int cx0 = Math.max(0, clip == null ? 0 : clip[0]);
        int cy0 = Math.max(0, clip == null ? 0 : clip[1]);
        int cx1 = Math.min(this.w, clip == null ? this.w : clip[2]);
        int cy1 = Math.min(this.h, clip == null ? this.h : clip[3]);
        int dw = Math.max(1, bx - ax);
        int dh = Math.max(1, by - ay);
        for (int ty = Math.max(ay, cy0); ty < Math.min(by, cy1); ty++) {
            int srcY = (int) Math.min(px.h() - 1, Math.max(0, Math.floor(v + (ty - ay + 0.5) * regionH / dh)));
            for (int tx = Math.max(ax, cx0); tx < Math.min(bx, cx1); tx++) {
                int srcX = (int) Math.min(px.w() - 1, Math.max(0, Math.floor(u + (tx - ax + 0.5) * regionW / dw)));
                int texel = px.argb()[srcY * px.w() + srcX];
                int ta = Math.round((texel >>> 24) * a);
                if (ta == 0) {
                    continue;
                }
                int color = (ta << 24) | multiply(texel, rgb);
                this.argb[ty * this.w + tx] = RasterDraw.over(color, this.argb[ty * this.w + tx]);
            }
        }
    }

    private static int multiply(int texel, int rgb) {
        if ((rgb & 0xFFFFFF) == 0xFFFFFF) {
            return texel & 0xFFFFFF;
        }
        int r = (texel >> 16 & 0xFF) * (rgb >> 16 & 0xFF) / 255;
        int g = (texel >> 8 & 0xFF) * (rgb >> 8 & 0xFF) / 255;
        int b = (texel & 0xFF) * (rgb & 0xFF) / 255;
        return r << 16 | g << 8 | b;
    }

    @Override
    protected void pushPose(float x, float y, float scale) {
        this.poses.push(new float[] {this.dx, this.dy, this.scale});
        this.dx += this.scale * x;
        this.dy += this.scale * y;
        this.scale *= scale;
    }

    @Override
    protected void popPose() {
        float[] at = this.poses.poll();
        if (at != null) {
            this.dx = at[0];
            this.dy = at[1];
            this.scale = at[2];
        }
    }

    @Override
    public void scissor(int x0, int y0, int x1, int y1) {
        int[] box = {Math.round(this.dx + x0 * this.scale), Math.round(this.dy + y0 * this.scale),
                Math.round(this.dx + x1 * this.scale), Math.round(this.dy + y1 * this.scale)};
        int[] under = this.clips.peek();
        if (under != null) {
            box[0] = Math.max(box[0], under[0]);
            box[1] = Math.max(box[1], under[1]);
            box[2] = Math.min(box[2], under[2]);
            box[3] = Math.min(box[3], under[3]);
        }
        this.clips.push(box);
    }

    @Override
    public void endScissor() {
        this.clips.poll();
    }

    @Override
    public void tooltip(List<String> lines, int x, int y) {
    }
}
