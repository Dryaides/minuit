package dev.dryaides.minuit;

/** The inks of the box a {@link TipPart} sits in. */
@Incubating
public interface TipInk {

    /** The theme's popup ink for {@code role}, or the game's colour for it in the game's own box; 0xAARRGGBB. */
    int get(Palette.Role role);

    /** False inside the game's own tooltip box. */
    boolean themed();
}
