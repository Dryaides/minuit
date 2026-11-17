package dev.dryaides.minuit.internal;

/**
 * The counter behind {@code Themes.generation()}, apart from Themes so a tooltip or HUD cache can read it
 * without loading the theme files (the site's TeaVM build has no Gson).
 */
public final class ThemeGeneration {
    private static volatile int value;

    private ThemeGeneration() {
    }

    public static int get() {
        return value;
    }

    public static void bump() {
        value++;
    }
}
