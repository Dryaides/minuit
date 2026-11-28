package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;

public final class FormLook {
    static final int FONT_H = RowLook.FONT_H;
    static final double READABLE = 4.5D;
    private static final int DISABLED_HINT_ALPHA = 0xB0;
    private static final int DARK_FIELD = 0xFF16161C;
    private static final int LIGHT_FIELD = 0xFFF2F2F2;

    private FormLook() {
    }

    public static int solid(int color) {
        return color | 0xFF000000;
    }

    public static int surface(Palette p) {
        return solid(p.surface());
    }

    static int readable(int wanted, int fallback, int under) {
        int from = solid(wanted);
        int to = solid(fallback);
        for (float toward = 0F; toward < 0.8F; toward += 0.15F) {
            int color = Shapes.mix(from, to, toward);
            if (Shapes.contrast(color, under) >= READABLE) {
                return color;
            }
        }
        return to;
    }

    public static int edge(Palette p) {
        int surface = surface(p);
        return Shapes.contrast(solid(p.wellEdge()), surface) >= 2D ? p.wellEdge() : Shapes.mix(solid(p.text()), surface, 0.5F);
    }

    public static int hoverEdge(Palette p) {
        int text = solid(p.text());
        return Shapes.contrast(text, solid(edge(p))) < 1.5D ? 0xFFFFFFFF : text;
    }

    public static int disabledFace(Palette p) {
        return Shapes.mix(surface(p), solid(p.disabledText()), 0.3F);
    }

    static void invalidRing(Draw d, Theme t, int x, int y, int w, int h) {
        t.frame().ringAround(d, t.palette(), x, y, w, h, 1, alertEdge(t.palette()));
    }

    static int alertEdge(Palette p) {
        int bad = solid(p.bad());
        return Shapes.contrast(bad, surface(p)) >= 1.5D ? bad : alert(p);
    }

    static int quietFace(Palette p) {
        int surface = surface(p);
        int raised = solid(p.raised());
        return Shapes.contrast(raised, surface) >= 1.25D ? raised : Shapes.mix(surface, solid(p.text()), 0.18F);
    }

    static int alert(Palette p) {
        return readable(p.bad(), p.text(), surface(p));
    }

    static int soft(Palette p) {
        return Ink.soft(p, surface(p));
    }

    public static final int RADIO_ART = 9;
    public static final String[] RADIO_RING = {
            "..#####..",
            ".#.....#.",
            "#.......#",
            "#.......#",
            "#.......#",
            "#.......#",
            "#.......#",
            ".#.....#.",
            "..#####.."};
    public static final String[] RADIO_INSIDE = {
            ".........",
            "..#####..",
            ".#######.",
            ".#######.",
            ".#######.",
            ".#######.",
            ".#######.",
            "..#####..",
            "........."};
    public static final String[] RADIO_DOT = {
            ".###.",
            "#####",
            "#####",
            "#####",
            ".###."};
    private static final int CHECK_ART = 7;
    private static final String[] CHECK = {
            "......#",
            ".....##",
            "#...##.",
            "##.##..",
            ".###...",
            "..#....",
            "......."};

    public static void tick(Draw d, int left, int top, int side, int ink) {
        int cell = Math.max(1, (side - 2) / CHECK_ART);
        int inset = (side - CHECK_ART * cell) / 2;
        pixels(d, CHECK, left + inset, top + inset + (cell + 1) / 2, cell, ink);
    }

    public static void dash(Draw d, int left, int top, int side, int ink) {
        int thick = Math.max(1, side / 5);
        if ((side - thick) % 2 != 0) {
            thick++;
        }
        int margin = Math.max(2, side / 4);
        int from = top + (side - thick) / 2;
        d.fill(left + margin, from, left + side - margin, from + thick, ink);
    }

    static int fieldBack(Palette p, FrameStyle frame) {
        return Shapes.luminance(solid(frame.fieldText(p))) > 0.3D ? DARK_FIELD : LIGHT_FIELD;
    }

    static int fieldDisabled(Palette p, FrameStyle frame) {
        int text = frame.fieldText(p);
        int hint = frame.fieldHint(p);
        return Shapes.contrast(p.disabledText(), text) >= Shapes.contrast(hint, text) ? p.disabledText() : Shapes.alpha(hint, DISABLED_HINT_ALPHA);
    }

    public static void pixels(Draw d, String[] art, int left, int top, int color) {
        pixels(d, art, left, top, 1, color);
    }

    public static void pixels(Draw d, String[] art, int left, int top, int size, int color) {
        for (int row = 0; row < art.length; row++) {
            String line = art[row];
            int from = -1;
            for (int col = 0; col <= line.length(); col++) {
                boolean on = col < line.length() && line.charAt(col) == '#';
                if (on && from < 0) {
                    from = col;
                } else if (!on && from >= 0) {
                    d.fill(left + from * size, top + row * size, left + col * size, top + (row + 1) * size, color);
                    from = -1;
                }
            }
        }
    }

    static boolean caretShown(long since) {
        if (BaseComponent.reducedMotion()) {
            return true;
        }
        long age = BaseComponent.clock().getAsLong() - since;
        return age < 0 || age % (2 * TextFieldComponent.BLINK_MS) < TextFieldComponent.BLINK_MS;
    }
}
