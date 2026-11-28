package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.draw.Shapes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class FamilySeed {
    private static final int M = 6;
    private static final int MIDDLE = 16;
    private static final int BOX = 40;

    private FamilySeed() {
    }

    public interface Painter {
        void paint(FrameStyle s, Draw d, Palette p, int x, int y, int w, int h);
    }

    public record Part(String name, Painter painter, boolean fixed, int w, int h) {
    }

    public interface Canvas {
        int[] paint(int w, int h, Consumer<Draw> painter);
    }

    public static final Canvas RASTER = (w, h, painter) -> {
        RasterDraw d = new RasterDraw(w, h);
        painter.accept(d);
        return d.pixels();
    };

    public record Cut(ImageSource.Pixels sprite, Insets inset, Insets outset) {
    }

    public static List<Part> parts(Palette p) {
        List<Part> out = new ArrayList<>();
        out.add(new Part("panel", FrameStyle::panel, false, 0, 0));
        out.add(new Part("header", FrameStyle::header, false, 0, 0));
        out.add(new Part("section", FrameStyle::section, false, 0, 0));
        out.add(new Part("well", (s, d, pp, x, y, w, h) -> s.well(d, pp, x, y, w, h, false), false, 0, 0));
        out.add(new Part("well_focused", (s, d, pp, x, y, w, h) -> s.well(d, pp, x, y, w, h, true), false, 0, 0));
        out.add(new Part("field", (s, d, pp, x, y, w, h) -> s.field(d, pp, x, y, w, h, false), false, 0, 0));
        out.add(new Part("field_focused", (s, d, pp, x, y, w, h) -> s.field(d, pp, x, y, w, h, true), false, 0, 0));
        out.add(new Part("popup", FrameStyle::popup, false, 0, 0));
        Map<String, Integer> faces = new LinkedHashMap<>();
        faces.put("raised", p.raised());
        faces.put("raised_hover", p.raisedHover());
        faces.put("primary", p.primary());
        faces.put("primary_hover", p.primaryHover());
        faces.put("destructive", p.destructive());
        faces.put("destructive_hover", p.destructiveHover());
        faces.put("disabled", p.disabled());
        faces.forEach((role, c) -> out.add(new Part("button." + role,
                (s, d, pp, x, y, w, h) -> s.raised(d, pp, x, y, w, h, c, Shapes.Relief.RAISED), false, 0, 0)));
        for (String role : new String[]{"raised", "raised_hover", "primary", "primary_hover"}) {
            int c = faces.get(role);
            out.add(new Part("button_pressed." + role,
                    (s, d, pp, x, y, w, h) -> s.raised(d, pp, x, y, w, h, c, Shapes.Relief.PRESSED), false, 0, 0));
        }
        Map<String, Integer> tracks = new LinkedHashMap<>();
        tracks.put("track", p.track());
        tracks.put("accent", p.accent());
        tracks.put("disabled", p.disabled());
        tracks.forEach((role, c) -> out.add(new Part("track." + role,
                (s, d, pp, x, y, w, h) -> s.track(d, pp, x, y, w, h, c), false, 0, 0)));
        out.add(new Part("knob", (s, d, pp, x, y, w, h) -> s.knob(d, pp, x, y, false), true, 7, 8));
        out.add(new Part("knob_lit", (s, d, pp, x, y, w, h) -> s.knob(d, pp, x, y, true), true, 7, 8));
        out.add(new Part("slot", (s, d, pp, x, y, w, h) -> s.slot(d, pp, x, y, false, false), true, 18, 18));
        return out;
    }

    public static Map<String, Cut> seed(FrameStyle code, Palette p, Canvas canvas) {
        Map<String, Cut> out = new LinkedHashMap<>();
        for (Part part : parts(p)) {
            out.put(part.name(), cut(code, p, part, canvas));
        }
        return out;
    }

    public static Cut cut(FrameStyle code, Palette p, Part part, Canvas canvas) {
        int bw = part.fixed() ? part.w() : BOX;
        int bh = part.fixed() ? part.h() : BOX;
        return cut(part.name(), canvas, d -> part.painter().paint(code, d, p, M, M, bw, bh), bw, bh, part.fixed());
    }

    public static Cut cut(String name, Canvas canvas, Consumer<Draw> painter, int bw, int bh, boolean fixed) {
        int cw = bw + 2 * M;
        int ch = bh + 2 * M;
        int[] px = canvas.paint(cw, ch, painter);
        int x0 = M;
        int y0 = M;
        int x1 = M + bw;
        int y1 = M + bh;
        for (int y = 0; y < ch; y++) {
            for (int x = 0; x < cw; x++) {
                if (px[y * cw + x] >>> 24 != 0) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x + 1);
                    y1 = Math.max(y1, y + 1);
                }
            }
        }
        if (x0 == 0 || y0 == 0 || x1 == cw || y1 == ch) {
            throw new IllegalStateException(name + " draws past the export margin");
        }
        int rw = x1 - x0;
        int rh = y1 - y0;
        int[] region = new int[rw * rh];
        for (int y = 0; y < rh; y++) {
            System.arraycopy(px, (y0 + y) * cw + x0, region, y * rw, rw);
        }
        Insets outset = new Insets(M - y0, M - x0, x1 - (M + bw), y1 - (M + bh));
        if (fixed) {
            return new Cut(new ImageSource.Pixels(rw, rh, region), Insets.NONE, outset);
        }
        int midRow = outset.top() + bh / 2;
        int midCol = outset.left() + bw / 2;
        int t = midRow;
        while (t > 0 && sameRow(region, rw, t - 1, midRow)) {
            t--;
        }
        int b = midRow;
        while (b < rh - 1 && sameRow(region, rw, b + 1, midRow)) {
            b++;
        }
        int l = midCol;
        while (l > 0 && sameCol(region, rw, rh, l - 1, midCol)) {
            l--;
        }
        int r = midCol;
        while (r < rw - 1 && sameCol(region, rw, rh, r + 1, midCol)) {
            r++;
        }
        int top = t;
        int bottom = rh - 1 - b;
        int left = l;
        int right = rw - 1 - r;
        int[] xs = keep(rw, left, Math.min(MIDDLE, r - l + 1), right);
        int[] ys = keep(rh, top, Math.min(MIDDLE, b - t + 1), bottom);
        int[] sprite = new int[xs.length * ys.length];
        for (int y = 0; y < ys.length; y++) {
            for (int x = 0; x < xs.length; x++) {
                sprite[y * xs.length + x] = region[ys[y] * rw + xs[x]];
            }
        }
        return new Cut(new ImageSource.Pixels(xs.length, ys.length, sprite), new Insets(top, left, right, bottom), outset);
    }

    public static ImageSource.Pixels grey(ImageSource.Pixels image) {
        int[] out = new int[image.argb().length];
        for (int i = 0; i < out.length; i++) {
            int c = image.argb()[i];
            int g = Math.round(0.299F * (c >> 16 & 0xFF) + 0.587F * (c >> 8 & 0xFF) + 0.114F * (c & 0xFF));
            out[i] = (c & 0xFF000000) | g << 16 | g << 8 | g;
        }
        return new ImageSource.Pixels(image.w(), image.h(), out);
    }

    private static int[] keep(int n, int a, int mid, int b) {
        int[] out = new int[a + mid + b];
        for (int i = 0; i < a; i++) {
            out[i] = i;
        }
        for (int i = 0; i < mid; i++) {
            out[a + i] = a;
        }
        for (int i = 0; i < b; i++) {
            out[a + mid + i] = n - b + i;
        }
        return out;
    }

    private static boolean sameRow(int[] px, int w, int a, int b) {
        for (int x = 0; x < w; x++) {
            if (px[a * w + x] != px[b * w + x]) {
                return false;
            }
        }
        return true;
    }

    private static boolean sameCol(int[] px, int w, int h, int a, int b) {
        for (int y = 0; y < h; y++) {
            if (px[y * w + a] != px[y * w + b]) {
                return false;
            }
        }
        return true;
    }
}
