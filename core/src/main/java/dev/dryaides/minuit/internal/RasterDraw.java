package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Draw;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * A {@link Draw} that paints fills into an ARGB pixel array, one pixel per GUI pixel, blending source over what is
 * there and keeping alpha, so a frame drawn on a clear image comes out as a texture. Text draws nothing. Textures it
 * cannot read (a {@link #blit}, an image family's parts) and the game's own parts ({@link #guiPart}) mark the image
 * {@link #borrowed()}: the caller keeps the game's art for it. Not API.
 */
public final class RasterDraw extends Draw {

    private final int w;
    private final int h;
    private final int[] argb;
    private final Deque<int[]> poses = new ArrayDeque<>();
    private final Deque<int[]> clips = new ArrayDeque<>();
    private int dx;
    private int dy;
    private boolean borrowed;

    public RasterDraw(int w, int h) {
        this(w, h, new int[w * h]);
    }

    /** Paints over {@code argb}, {@code w} by {@code h}, in place. */
    public RasterDraw(int w, int h, int[] argb) {
        this.w = w;
        this.h = h;
        this.argb = argb;
    }

    /** The pixels, row by row; the array itself, not a copy. */
    public int[] pixels() {
        return this.argb;
    }

    /** True when something drawn here came from art this Draw cannot paint. */
    public boolean borrowed() {
        return this.borrowed;
    }

    @Override
    protected void rect(int x0, int y0, int x1, int y1, int color) {
        int ax = x0 + this.dx;
        int ay = y0 + this.dy;
        int bx = x1 + this.dx;
        int by = y1 + this.dy;
        int[] clip = this.clips.peek();
        int cx0 = clip == null ? 0 : clip[0];
        int cy0 = clip == null ? 0 : clip[1];
        int cx1 = clip == null ? this.w : clip[2];
        int cy1 = clip == null ? this.h : clip[3];
        ax = Math.max(ax, Math.max(0, cx0));
        ay = Math.max(ay, Math.max(0, cy0));
        bx = Math.min(bx, Math.min(this.w, cx1));
        by = Math.min(by, Math.min(this.h, cy1));
        if ((color >>> 24) == 0) {
            return;
        }
        for (int y = ay; y < by; y++) {
            int row = y * this.w;
            for (int x = ax; x < bx; x++) {
                this.argb[row + x] = over(color, this.argb[row + x]);
            }
        }
    }

    /** Porter-Duff source over, alpha kept: a translucent fill on a clear pixel stays translucent. */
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
        this.borrowed = true;
    }

    @Override
    public boolean guiPart(GuiPart part, int x, int y, int w, int h, float alpha) {
        this.borrowed = true;
        return false;
    }

    @Override
    protected void pushPose(float x, float y, float scale) {
        this.poses.push(new int[] {this.dx, this.dy});
        if (scale != 1F) {
            this.borrowed = true;
        }
        this.dx += Math.round(x);
        this.dy += Math.round(y);
    }

    @Override
    protected void popPose() {
        int[] at = this.poses.poll();
        if (at != null) {
            this.dx = at[0];
            this.dy = at[1];
        }
    }

    @Override
    public void scissor(int x0, int y0, int x1, int y1) {
        int[] box = {x0 + this.dx, y0 + this.dy, x1 + this.dx, y1 + this.dy};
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
