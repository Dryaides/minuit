package dev.dryaides.minuit.internal;

/**
 * minuit's own section in the game's key binds screen. 26.x builds the key from the id
 * ({@code key.category.<namespace>.<path>}); older versions take {@link #LANG_KEY} as the category string,
 * so one lang entry names it everywhere.
 */
public final class KeyCategory {

    public static final String NAMESPACE = "minuit";
    public static final String PATH = "minuit";
    public static final String LANG_KEY = "key.category." + NAMESPACE + "." + PATH;

    private KeyCategory() {
    }
}
