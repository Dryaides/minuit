package dev.dryaides.minuit;

/**
 * How much of minuit's HUD shows. The player picks FULL, MINIMAL or IMMERSIVE ({@code MinuitClient.hudMode}); the
 * game's F1 gives HIDDEN. {@link HudLayer#mode()} is the one drawn now. A part says where it stays with
 * {@link HudPart#showIn}; FULL alone by default.
 */
@Incubating
public enum HudMode {
    /** Every visible part, as designed. */
    FULL,
    /** Less on screen: only the parts kept here, each in its compact form ({@link HudPart#compact()}). */
    MINIMAL,
    /** Only when needed: a part kept here shows after a {@link HudPart#wake()}, holds a moment, then slides away. */
    IMMERSIVE,
    /** The game's HUD hidden (F1): nothing drawn. */
    HIDDEN
}
