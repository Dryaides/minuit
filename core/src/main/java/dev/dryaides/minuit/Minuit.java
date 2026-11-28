package dev.dryaides.minuit;

import dev.dryaides.minuit.widget.Tip;

/**
 * Feature level of the kit, for a mod that depends on minuit optionally. Check the loader's mod list for
 * {@code minuit} first: naming this class without minuit installed fails.
 */
public final class Minuit {

    /** {@code "2.1"}: {@link Tip} and the tooltip API. */
    // Not a compile-time constant, so a mod built against one version reads the installed one.
    public static final String API = String.valueOf("2.1");

    private Minuit() {
    }

    private static final Features FEATURES = new Features();

    /** What minuit restyles in the game now, as the player, the modpack and the mods' asks set it. */
    public static Features features() {
        return FEATURES;
    }

    /**
     * The game-wide {@link Feature}s, all off unless something turns them on: the player's file wins, then the
     * modpack's, then a mod's ask. A mod asks with {@link #turnOn} or, before any of its code runs, with
     * {@code minuit_features} in its metadata (API.md, "What lights by use").
     */
    @Incubating
    public static final class Features {
        private Features() {
        }

        /** True while {@code feature} is on; it changes when the player flips it on the theme page. */
        @Incubating
        public boolean on(Feature feature) {
            return dev.dryaides.minuit.client.MinuitClient.on(feature);
        }

        /**
         * Asks for {@code feature} on behalf of {@code modId}: on for every player whose file and modpack leave it
         * unset, from the next frame ({@link Feature#WHOLE_GAME} from the next resource reload, so ask at client
         * start). Throws for {@link Feature#MENUS}, which is the modpack's art.
         */
        @Incubating
        public void turnOn(String modId, Feature feature) {
            dev.dryaides.minuit.internal.FeatureAsks.ask(modId, feature);
        }
    }
}
