package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.internal.GlassPalette;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.internal.OfficialPalettes;

public final class Ink {
    public static final double TEXT = 4.5D;
    static final double MARK = 3D;
    /**
     * What a colour chosen outside minuit (a server's chat colour, an item line) must reach on a tooltip face before
     * it is lifted: the WCAG floor for large text, since a name or a line in the game's font is short and heavy; at
     * 4.5:1 the game's red had to turn pink on a mid-dark face.
     */
    public static final double CHAT = 3D;
    public static final double CHAT_FLOOR = 2.2D;
    /**
     * What a deep chat colour (dark red, dark blue) is lifted to: 2:1, still above the game's own box, where dark blue
     * reads about 1.5:1, and they are drawn darker than at 3:1.
     */
    public static final double CHAT_DEEP = 2D;

    private Ink() {
    }

    static int seen(Palette p, int face) {
        int alpha = face >>> 24;
        if (alpha == 0xFF) {
            return face;
        }
        int under = GlassPalette.over(p.surface(), GlassPalette.WORST);
        return Shapes.mix(under, face | 0xFF000000, alpha / 255F);
    }

    public static int on(Palette p, int face) {
        return Shapes.textOn(p, seen(p, face));
    }

    public static int soft(Palette p, int face) {
        return Shapes.contrast(p.textSoft(), seen(p, face)) >= TEXT ? p.textSoft() : on(p, face);
    }

    static int disabled(Palette p, int face) {
        return readable(p, p.disabledText(), seen(p, face), MARK);
    }

    static int bare(Draw d, Palette p, boolean on) {
        if (!on) {
            return p.disabledText();
        }
        return d.onFace() ? p.text() : 0xFFFFFFFF;
    }

    static int bareShadow(Draw d, Palette p) {
        return d.onFace() ? 0 : 0xCC000000;
    }

    static boolean official(Palette p) {
        return OfficialPalettes.is(p);
    }

    public static int readable(Palette p, int color, int under, double least) {
        return official(p) ? color : readable(color, under, least);
    }

    public static int readable(int color, int under, double least) {
        int solid = color | 0xFF000000;
        int back = under | 0xFF000000;
        int far = Shapes.contrast(0xFF000000, back) > Shapes.contrast(0xFFFFFFFF, back) ? 0xFF000000 : 0xFFFFFFFF;
        for (float toward = 0F; toward < 1F; toward += 0.1F) {
            int mixed = Shapes.mix(solid, far, toward);
            if (Shapes.contrast(mixed, back) >= least) {
                return mixed;
            }
        }
        return far;
    }
}
