package dev.dryaides.minuit;

/**
 * Feature level of the kit, for a mod that depends on minuit optionally. Check the loader's mod list for
 * {@code minuit} first: naming this class without minuit installed fails.
 */
@Incubating
public final class Minuit {

    /** {@code "2.1"}: {@link Tip} and the tooltip API. */
    // Not a compile-time constant, so a mod built against one version reads the installed one.
    public static final String API = String.valueOf("2.1");

    private Minuit() {
    }
}
