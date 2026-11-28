package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.draw.Draw;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class RasterDraw extends Draw {

    private final int w;
    private final int h;
    private final int scale;
    private final float ramp;
    private final int[] argb;
    private final Deque<float[]> poses = new ArrayDeque<>();
    private final Deque<int[]> clips = new ArrayDeque<>();
    private final Map<String, ImageSource.Pixels> baked = new HashMap<>();
    private float tx;
    private float ty;
    private float k;
    private boolean borrowed;

    public RasterDraw(int w, int h) {
        this(w, h, new int[w * h]);
    }

    public RasterDraw(int w, int h, int[] argb) {
        this(w, h, 1, 1F, argb);
    }

    public RasterDraw(int w, int h, int scale, float ramp) {
        this(w, h, scale, ramp, new int[w * scale * h * scale]);
    }

    private RasterDraw(int w, int h, int scale, float ramp, int[] argb) {
        this.w = w * scale;
        this.h = h * scale;
        this.scale = scale;
        this.ramp = ramp;
        this.argb = argb;
        this.k = scale;
    }

    public int[] pixels() {
        return this.argb;
    }

    public int scale() {
        return this.scale;
    }

    public float ramp() {
        return this.ramp;
    }

    public boolean borrowed() {
        return this.borrowed;
    }

    public String bake(String key, Supplier<ImageSource.Pixels> image) {
        String id = "raster/" + key;
        this.baked.computeIfAbsent(id, unused -> image.get());
        return id;
    }

    @Override
    public int guiScale() {
        return this.scale > 1 ? this.scale : 0;
    }

    @Override
    public boolean tints() {
        return this.scale > 1;
    }

    private int texelX(float x) {
        return Math.round(this.tx + x * this.k);
    }

    private int texelY(float y) {
        return Math.round(this.ty + y * this.k);
    }

    @Override
    protected void rect(int x0, int y0, int x1, int y1, int color) {
        if ((color >>> 24) == 0) {
            return;
        }
        int[] box = clipped(texelX(x0), texelY(y0), texelX(x1), texelY(y1));
        for (int y = box[1]; y < box[3]; y++) {
            int row = y * this.w;
            for (int x = box[0]; x < box[2]; x++) {
                this.argb[row + x] = over(color, this.argb[row + x]);
            }
        }
    }

    private int[] clipped(int ax, int ay, int bx, int by) {
        int[] clip = this.clips.peek();
        int cx0 = clip == null ? 0 : clip[0];
        int cy0 = clip == null ? 0 : clip[1];
        int cx1 = clip == null ? this.w : clip[2];
        int cy1 = clip == null ? this.h : clip[3];
        return new int[] {Math.max(ax, Math.max(0, cx0)), Math.max(ay, Math.max(0, cy0)),
                Math.min(bx, Math.min(this.w, cx1)), Math.min(by, Math.min(this.h, cy1))};
    }

    static int over(int src, int dst) {
        int sa = src >>> 24;
        if (sa == 255) {
            return src;
        }
        int da = dst >>> 24;
        int oa = sa + da * (255 - sa) / 255;
        if (oa == 0) {
            return 0;
        }
        int out = oa << 24;
        for (int s = 0; s <= 16; s += 8) {
            int sc = src >> s & 0xFF;
            int dc = dst >> s & 0xFF;
            int c = (sc * sa + dc * da * (255 - sa) / 255) / oa;
            out |= Math.min(255, c) << s;
        }
        return out;
    }

    @Override
    protected void string(String text, int x, int y, int color) {
    }

    @Override
    public int width(String text) {
        return text == null ? 0 : text.length() * 6;
    }

    @Override
    public String cut(String text, int maxWidth) {
        return text;
    }

    @Override
    public void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH, float alpha) {
        blitTinted(texture, x, y, w, h, u, v, w, h, texW, texH, white(alpha));
    }

    @Override
    public void blitRegion(String texture, int x, int y, int w, int h, int u, int v, int regionW, int regionH,
                           int texW, int texH, float alpha) {
        blitTinted(texture, x, y, w, h, u, v, regionW, regionH, texW, texH, white(alpha));
    }

    private static int white(float alpha) {
        return Math.round(Math.max(0F, Math.min(1F, alpha)) * 255F) << 24 | 0xFFFFFF;
    }

    @Override
    public void blitTinted(String texture, int x, int y, int w, int h, int u, int v, int regionW, int regionH,
                           int texW, int texH, int argb) {
        ImageSource.Pixels image = this.baked.get(texture);
        if (image == null) {
            image = ImageFamily.pixels(texture);
        }
        if (image == null) {
            this.borrowed = true;
            return;
        }
        int sx = Math.max(1, image.w() / Math.max(1, texW));
        int sy = Math.max(1, image.h() / Math.max(1, texH));
        int ax = texelX(x);
        int ay = texelY(y);
        int bw = texelX(x + w) - ax;
        int bh = texelY(y + h) - ay;
        if (bw <= 0 || bh <= 0 || (argb >>> 24) == 0) {
            return;
        }
        int[] box = clipped(ax, ay, ax + bw, ay + bh);
        int ta = argb >>> 24;
        for (int py = box[1]; py < box[3]; py++) {
            int sv = (v + (int) ((py - ay + 0.5F) * regionH / bh)) * sy;
            int row = py * this.w;
            for (int px = box[0]; px < box[2]; px++) {
                int su = (u + (int) ((px - ax + 0.5F) * regionW / bw)) * sx;
                int c = image.argb()[sv * image.w() + su];
                int a = (c >>> 24) * ta / 255;
                if (a == 0) {
                    continue;
                }
                int out = a << 24;
                for (int s = 0; s <= 16; s += 8) {
                    out |= (c >> s & 0xFF) * (argb >> s & 0xFF) / 255 << s;
                }
                this.argb[row + px] = over(out, this.argb[row + px]);
            }
        }
    }

    @Override
    public boolean guiPart(GuiPart part, int x, int y, int w, int h, float alpha) {
        this.borrowed = true;
        return false;
    }

    @Override
    protected void pushPose(float x, float y, float scale) {
        this.poses.push(new float[] {this.tx, this.ty, this.k});
        if (this.scale == 1) {
            if (scale != 1F) {
                this.borrowed = true;
            }
            this.tx += Math.round(x);
            this.ty += Math.round(y);
            return;
        }
        this.tx += x * this.k;
        this.ty += y * this.k;
        this.k *= scale;
    }

    @Override
    protected void popPose() {
        float[] at = this.poses.poll();
        if (at != null) {
            this.tx = at[0];
            this.ty = at[1];
            this.k = at[2];
        }
    }

    @Override
    public void scissor(int x0, int y0, int x1, int y1) {
        int[] box = {texelX(x0), texelY(y0), texelX(x1), texelY(y1)};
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
