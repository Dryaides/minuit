package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.SettingRowComponent;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.ToggleComponent;

/**
 * Bench-only comparison: the same content three times (current TEXT_SOFT, candidate A at 4.5:1,
 * candidate B at 5.5:1 on the surface). Candidates keep hue and saturation and move HSL lightness only.
 */
public final class ContrastCompareDemo implements Demo {
    private static final int COL = 210;
    private static final int GAP = 8;
    private static final int H = 262;

    static double lum(int c) {
        double[] v = new double[3];
        for (int i = 0; i < 3; i++) {
            double x = ((c >> (16 - 8 * i)) & 255) / 255.0;
            v[i] = x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    static double ratio(int a, int b) {
        double x = lum(a), y = lum(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    static int withL(int c, double l) {
        float[] hsl = hsl(c);
        return hslToRgb(hsl[0], hsl[1], (float) l);
    }

    static float[] hsl(int c) {
        float r = ((c >> 16) & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = (c & 255) / 255f;
        float mx = Math.max(r, Math.max(g, b)), mn = Math.min(r, Math.min(g, b));
        float l = (mx + mn) / 2, h = 0, s = 0;
        if (mx != mn) {
            float d = mx - mn;
            s = l > 0.5f ? d / (2 - mx - mn) : d / (mx + mn);
            if (mx == r) h = (g - b) / d + (g < b ? 6 : 0);
            else if (mx == g) h = (b - r) / d + 2;
            else h = (r - g) / d + 4;
            h /= 6;
        }
        return new float[] {h, s, l};
    }

    static float hue(float p, float q, float t) {
        if (t < 0) t += 1;
        if (t > 1) t -= 1;
        if (t < 1f / 6) return p + (q - p) * 6 * t;
        if (t < 0.5f) return q;
        if (t < 2f / 3) return p + (q - p) * (2f / 3 - t) * 6;
        return p;
    }

    static int hslToRgb(float h, float s, float l) {
        float r, g, b;
        if (s == 0) {
            r = g = b = l;
        } else {
            float q = l < 0.5f ? l * (1 + s) : l + s - l * s, p = 2 * l - q;
            r = hue(p, q, h + 1f / 3);
            g = hue(p, q, h);
            b = hue(p, q, h - 1f / 3);
        }
        return 0xFF000000 | Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
    }

    /** Smallest lightness move from the current value that reaches the target ratio on the face. */
    static int reach(int soft, int face, double target) {
        float l0 = hsl(soft)[2];
        boolean lighter = lum(face) < 0.18; // dark face: go lighter
        int best = soft;
        for (int i = 0; i <= 1000; i++) {
            double l = lighter ? l0 + i / 1000.0 * (1 - l0) : l0 - i / 1000.0 * l0;
            int c = withL(soft, l);
            best = c;
            if (ratio(c, face) >= target) {
                return c;
            }
        }
        return best;
    }

    private static String hex(int c) {
        return String.format("#%06X", c & 0xFFFFFF);
    }

    @Override
    public void states(Stage stage) {
        int w = 3 * COL + 4 * GAP;
        stage.state("soft text current vs A (4.5) vs B (5.5)", w, H, s -> {
            Palette p = s.palette();
            int face = p.surface();
            int[] soft = {p.textSoft(), reach(p.textSoft(), face, 4.5), reach(p.textSoft(), face, 5.5)};
            String[] name = {"current", "A", "B"};
            s.paint((d, t) -> {
                for (int i = 0; i < 3; i++) {
                    Theme tc = new Theme(t.id(), p.with(Palette.Role.TEXT_SOFT, soft[i]), t.frame(), t.icons());
                    column(d, tc, GAP + i * (COL + GAP), 8);
                    String label = name[i] + " " + hex(soft[i]) + "  " + String.format("%.2f", ratio(soft[i], face))
                            + ":1";
                    d.text(label, GAP + i * (COL + GAP), H - 22, p.text());
                }
            });
        });
    }

    private static void column(Draw d, Theme t, int x, int y) {
        Palette p = t.palette();
        d.text("Sound settings", x, y, p.text());
        d.fill(x, y + 11, x + COL, y + 12, p.surfaceEdge());
        y += 16;
        for (String[] r : new String[][] {{"Interface sounds", "Plays a click on every button"},
                {"Volume", "Applies to every sound"}}) {
            SettingRowComponent row = new SettingRowComponent(new Box("r", x, y, COL, 30), r[0], r[1],
                    new ToggleComponent(new Box("t", 0, 0, ToggleComponent.SWITCH, 12), "", true, v -> { }));
            row.draw(d, t, -1000, -1000, 0);
            y += 32;
        }
        y += 4;
        d.fill(x, y, x + COL, y + 62, p.well());
        for (String[] r : new String[][] {{"Steve", "Online, 12 min"}, {"Alex", "Last seen 3 days ago"}}) {
            d.text(r[0], x + 5, y + 5, p.text());
            d.text(r[1], x + 5, y + 16, p.textSoft());
            y += 29;
        }
        y += 6;
        d.fill(x, y, x + COL, y + 44, p.section());
        d.text("Diamond pickaxe", x + 5, y + 5, p.text());
        d.text("Efficiency V, Unbreaking III", x + 5, y + 16, p.textSoft());
        d.text("Mending", x + 5, y + 27, p.textSoft());
        y += 48;
        d.text("Faint reference: unavailable", x, y, p.textFaint());
    }
}
