package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;

/** A mod's own picture inside a {@link Tip}, drawn through {@link Draw}. Implementations should define equals. */
@Incubating
public interface TipPart {

    int width(Draw d);

    int height(Draw d);

    /** Draws at ({@code x}, {@code y}) in a column {@code w} wide, in the inks of the box. */
    void draw(Draw d, int x, int y, int w, TipInk ink);
}
