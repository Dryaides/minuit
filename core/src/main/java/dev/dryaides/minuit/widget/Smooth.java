package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import java.util.Arrays;

final class Smooth {
    static final int MAX_CELLS = 640_000;
    private static final int RUN = 5;
    private static final int[][] LADDERS = new int[9][];

    private int w;
    private int h;
    private int sub = 1;
    private int levels = 4;
    private float[] cov = new float[0];
    private int[] grid = new int[0];
    private int[] runs = new int[RUN * 64];
    private int runCount;
    private int[] other = new int[RUN * 64];
    private int[] out = new int[0];
    private int[] prevRow = new int[0];
    private int[] curRow = new int[0];
    private int clipL;
    private int clipT;
    private int clipR;
    private int clipB;

    static int scale(Draw d) {
        return scaleOf(d.pixelScale());
    }

    static int scaleOf(int gs) {
        return Math.max(1, Math.min(8, gs));
    }

    static int[] ladder(int gs) {
        int scale = Math.max(1, Math.min(8, gs));
        int[] known = LADDERS[scale];
        if (known != null) {
            return known;
        }
        int[] steps = new int[16];
        int n = 0;
        if (scale > 1) {
            steps[n++] = scale;
            steps[n++] = 6;
            steps[n++] = scale;
            steps[n++] = 3;
            for (int s = scale / 2; s > 1; s--) {
                if (scale % s == 0) {
                    steps[n++] = s;
                    steps[n++] = 3;
                    break;
                }
            }
            steps[n++] = 1;
            steps[n++] = 4;
        } else {
            steps[n++] = 1;
            steps[n++] = 6;
            steps[n++] = 1;
            steps[n++] = 3;
        }
        steps[n++] = 1;
        steps[n++] = 2;
        int[] made = Arrays.copyOf(steps, n);
        LADDERS[scale] = made;
        return made;
    }


    void begin(int w, int h, int sub, int levels) {
        this.w = Math.max(0, w);
        this.h = Math.max(0, h);
        this.sub = Math.max(1, sub);
        this.levels = Math.max(1, levels);
        int cells = this.w * this.h;
        if (cov.length < cells) {
            cov = new float[cells];
            grid = new int[cells];
        }
        Arrays.fill(cov, 0, cells, 0F);
        Arrays.fill(grid, 0, cells, 0);
        unclip();
        runCount = 0;
    }

    int width() { return w; }
    int height() { return h; }
    int sub() { return sub; }
    int levels() { return levels; }

    void clip(int left, int top, int right, int bottom) {
        clipL = Math.max(0, left);
        clipT = Math.max(0, top);
        clipR = Math.min(w, right);
        clipB = Math.min(h, bottom);
    }

    void unclip() {
        clipL = 0;
        clipT = 0;
        clipR = w;
        clipB = h;
    }

    void cover(int x, int y, float c) {
        if (x < clipL || y < clipT || x >= clipR || y >= clipB || c <= 0F) {
            return;
        }
        int at = y * w + x;
        if (c > cov[at]) {
            cov[at] = c > 1F ? 1F : c;
        }
    }

    float coverage(int x, int y) {
        return x < 0 || y < 0 || x >= w || y >= h ? 0F : cov[y * w + x];
    }

    void capsule(double ax, double ay, double bx, double by, double r) {
        int x0 = Math.max(clipL, (int) Math.floor(Math.min(ax, bx) - r - 1D));
        int x1 = Math.min(clipR - 1, (int) Math.ceil(Math.max(ax, bx) + r + 1D));
        int y0 = Math.max(clipT, (int) Math.floor(Math.min(ay, by) - r - 1D));
        int y1 = Math.min(clipB - 1, (int) Math.ceil(Math.max(ay, by) + r + 1D));
        double dx = bx - ax;
        double dy = by - ay;
        double len2 = dx * dx + dy * dy;
        for (int y = y0; y <= y1; y++) {
            double py = y + 0.5D - ay;
            int at = y * w;
            for (int x = x0; x <= x1; x++) {
                double px = x + 0.5D - ax;
                double t = len2 <= 0D ? 0D : (px * dx + py * dy) / len2;
                t = t < 0D ? 0D : t > 1D ? 1D : t;
                double ex = px - dx * t;
                double ey = py - dy * t;
                double c = r + 0.5D - Math.sqrt(ex * ex + ey * ey);
                if (c > 0D) {
                    float f = c >= 1D ? 1F : (float) c;
                    if (f > cov[at + x]) {
                        cov[at + x] = f;
                    }
                }
            }
        }
    }

    void disc(double cx, double cy, double r) {
        capsule(cx, cy, cx, cy, r);
    }

    void column(int x, double top, double bottom, float strength) {
        if (x < clipL || x >= clipR || bottom <= top) {
            return;
        }
        int y0 = Math.max(clipT, (int) Math.floor(top));
        int y1 = Math.min(clipB - 1, (int) Math.ceil(bottom) - 1);
        for (int y = y0; y <= y1; y++) {
            double share = Math.min(bottom, y + 1D) - Math.max(top, y);
            if (share > 0D) {
                cover(x, y, (float) Math.min(1D, share) * strength);
            }
        }
    }

    float quantize(float c) {
        if (c <= 0F) {
            return 0F;
        }
        if (c >= 1F) {
            return 1F;
        }
        return Math.round(c * levels) / (float) levels;
    }

    int tint(int color, float c) {
        float q = quantize(c);
        if (q <= 0F) {
            return 0;
        }
        int a = Math.round((color >>> 24) * q);
        return a <= 0 ? 0 : (a << 24) | (color & 0xFFFFFF);
    }

    void set(int x, int y, int argb) {
        grid[y * w + x] = argb;
    }

    void stamp(int color) {
        int cells = w * h;
        for (int i = 0; i < cells; i++) {
            float c = cov[i];
            if (c <= 0F) {
                continue;
            }
            cov[i] = 0F;
            int src = tint(color, c);
            if (src == 0) {
                continue;
            }
            grid[i] = over(src, grid[i]);
        }
    }

    void shadowUnder(int shift, int color) {
        for (int y = h - 1; y >= shift; y--) {
            for (int x = w - 1; x >= shift; x--) {
                int a = grid[(y - shift) * w + x - shift] >>> 24;
                if (a == 0) {
                    continue;
                }
                int under = tint(color, a / 255F);
                if (under != 0) {
                    int i = y * w + x;
                    grid[i] = over(grid[i], under);
                }
            }
        }
    }

    private static int over(int src, int dst) {
        float sa = (src >>> 24) / 255F;
        float da = (dst >>> 24) / 255F;
        float oa = sa + da * (1F - sa);
        if (oa <= 0F) {
            return 0;
        }
        int out = 0;
        for (int sh = 0; sh < 24; sh += 8) {
            float ch = ((src >> sh) & 255) * sa + ((dst >> sh) & 255) * da * (1F - sa);
            out |= Math.min(255, Math.round(ch / oa)) << sh;
        }
        return (Math.round(oa * 255F) << 24) | out;
    }

    void paint(int color) {
        int cells = w * h;
        for (int i = 0; i < cells; i++) {
            float c = cov[i];
            grid[i] = c > 0F ? tint(color, c) : 0;
        }
        merge();
    }


    void merge() {
        int byRows = build(false);
        int[] swap = runs;
        runs = other;
        other = swap;
        int byCols = build(true);
        if (byCols < byRows) {
            swap = runs;
            runs = other;
            other = swap;
            runCount = byCols;
        } else {
            runCount = byRows;
        }
    }

    private int build(boolean byColumn) {
        int lines = byColumn ? w : h;
        int along = byColumn ? h : w;
        if (prevRow.length < along + 1) {
            prevRow = new int[along + 1];
            curRow = new int[along + 1];
        }
        int count = 0;
        int prevCount = 0;
        int[] prev = prevRow;
        int[] cur = curRow;
        int[] out = other;
        for (int line = 0; line < lines; line++) {
            int curCount = 0;
            int walk = 0;
            int i = 0;
            while (i < along) {
                int ink = byColumn ? grid[i * w + line] : grid[line * w + i];
                if (ink == 0) {
                    i++;
                    continue;
                }
                int from = i;
                do {
                    i++;
                } while (i < along && (byColumn ? grid[i * w + line] : grid[line * w + i]) == ink);
                while (walk < prevCount && out[prev[walk] * RUN] < from) {
                    walk++;
                }
                int same = -1;
                if (walk < prevCount) {
                    int at = prev[walk] * RUN;
                    if (out[at] == from && out[at + 2] == i && out[at + 4] == ink) {
                        same = prev[walk];
                    }
                }
                if (same >= 0) {
                    out[same * RUN + 3] = line + 1;
                    cur[curCount++] = same;
                } else {
                    if ((count + 1) * RUN > out.length) {
                        out = Arrays.copyOf(out, out.length * 2);
                    }
                    int at = count * RUN;
                    out[at] = from;
                    out[at + 1] = line;
                    out[at + 2] = i;
                    out[at + 3] = line + 1;
                    out[at + 4] = ink;
                    cur[curCount++] = count++;
                }
            }
            int[] swap = prev;
            prev = cur;
            cur = swap;
            prevCount = curCount;
        }
        prevRow = prev;
        curRow = cur;
        if (byColumn) {
            for (int k = 0, at = 0; k < count; k++, at += RUN) {
                int a0 = out[at];
                int a1 = out[at + 2];
                out[at] = out[at + 1];
                out[at + 2] = out[at + 3];
                out[at + 1] = a0;
                out[at + 3] = a1;
            }
        }
        other = out;
        return count;
    }

    int rects() {
        return runCount;
    }

    int[] copyRuns() {
        return Arrays.copyOf(runs, runCount * RUN);
    }

    void clear() {
        runCount = 0;
    }

    void emit(Draw d, int x, int y) {
        emit(d, x, y, 255);
    }

    void emit(Draw d, int x, int y, int alpha) {
        if (runCount == 0) {
            return;
        }
        boolean scaled = sub > 1;
        if (scaled) {
            d.push(x, y, 1F / sub);
        }
        int ox = scaled ? 0 : x;
        int oy = scaled ? 0 : y;
        int[] r = runs;
        if (out.length < runCount * RUN) {
            out = new int[r.length];
        }
        int[] o = out;
        for (int i = 0, at = 0; i < runCount; i++, at += RUN) {
            int c = r[at + 4];
            if (alpha < 255) {
                c = (((c >>> 24) * alpha / 255) << 24) | (c & 0xFFFFFF);
            }
            o[at] = ox + r[at];
            o[at + 1] = oy + r[at + 1];
            o[at + 2] = ox + r[at + 2];
            o[at + 3] = oy + r[at + 3];
            o[at + 4] = c;
        }
        d.fills(o, runCount);
        if (scaled) {
            d.pop();
        }
    }

    static void emitRuns(Draw d, int[] r, int count, int x, int y, int sub, int alpha) {
        boolean scaled = sub > 1;
        if (scaled) {
            d.push(x, y, 1F / sub);
        }
        int ox = scaled ? 0 : x;
        int oy = scaled ? 0 : y;
        for (int i = 0, at = 0; i < count; i++, at += RUN) {
            int c = r[at + 4];
            if (alpha < 255) {
                c = (((c >>> 24) * alpha / 255) << 24) | (c & 0xFFFFFF);
            }
            d.fill(ox + r[at], oy + r[at + 1], ox + r[at + 2], oy + r[at + 3], c);
        }
        if (scaled) {
            d.pop();
        }
    }

    static int lerp(int a, int b, float t) {
        if (t <= 0F) {
            return a;
        }
        if (t >= 1F) {
            return b;
        }
        int aa = a >>> 24;
        int ba = b >>> 24;
        int oa = Math.round(aa + (ba - aa) * t);
        int or = Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
        int og = Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
        int ob = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return oa << 24 | or << 16 | og << 8 | ob;
    }
}
