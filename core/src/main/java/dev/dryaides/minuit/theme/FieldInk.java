package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.internal.OfficialPalettes;

public final class FieldInk {

    static final double DARK_FACE = 0.06;

    private FieldInk() {
    }

    static Palette palette(Palette p) {
        int well = face(p);
        if (well == p.well()) {
            return p;
        }
        return OfficialPalettes.derive(p, new Palette(p.frame(), p.frameDark(), p.frameLight(), p.trim(), p.surface(), p.surfaceEdge(),
                p.section(), well, p.wellEdge(), p.text(), p.textSoft(), p.textFaint(), p.raised(),
                p.raisedHover(), p.raisedText(), p.primary(), p.primaryHover(), p.primaryText(), p.accent(),
                p.accentDeep(), p.good(), p.warn(), p.bad(), p.destructive(), p.destructiveHover(),
                p.destructiveText(), p.track(), p.disabled(), p.disabledText(), p.shadow(), p.link(), p.backdrop(), p.line(), p.mark(), p.slot()));
    }

    public static int face(Palette p) {
        int well = p.well();
        if ((well >>> 24) == 0xFF && Shapes.luminance(well) <= DARK_FACE) {
            return well;
        }
        int ink = Shapes.luminance(p.text()) < Shapes.luminance(p.surface()) ? p.text() : p.surface();
        int face = ink | 0xFF000000;
        while (Shapes.luminance(face) > DARK_FACE) {
            face = Shapes.mix(face, 0xFF000000, 0.25F);
        }
        return face;
    }

    static int text(Palette p) {
        int light = Shapes.luminance(p.text()) > Shapes.luminance(p.surface()) ? p.text() : p.surface();
        light |= 0xFF000000;
        return Shapes.contrast(light, face(p)) >= 7 ? light : Shapes.NEAR_WHITE;
    }

    static int hint(Palette p) {
        return Shapes.mix(text(p), face(p), 0.45F);
    }
}
