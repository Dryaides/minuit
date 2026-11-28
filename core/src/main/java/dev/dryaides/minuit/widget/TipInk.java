package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;

/** The inks of the box a {@link TipPart} sits in. */
@Incubating
public interface TipInk {

    /** The theme's popup ink for {@code role}, or the game's colour for it in the game's own box; 0xAARRGGBB. */
    int get(Palette.Role role);

    /** False inside the game's own tooltip box. */
    boolean themed();

    /** The theme the box is drawn in; null inside the game's own box. */
    default Theme theme() {
        return null;
    }
}
