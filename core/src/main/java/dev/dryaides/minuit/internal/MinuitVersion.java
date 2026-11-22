package dev.dryaides.minuit.internal;

/** minuit's own version, shown in the theme picker; MinuitVersionTest holds it to gradle.properties. */
public final class MinuitVersion {
    public static final String VERSION = "2.3.0";

    /** Read by whoever opens this jar's classes; the full note is FAIR_USE.md at the jar's root. */
    public static final String FAIR_USE = "minuit is under the PolyForm Shield License 1.0.0 and made to be integrated in mods. Its author asks"
            + " that it is not copied, decompiled or reimplemented to compete with it or to drop its attribution:"
            + " see FAIR_USE.md in this jar.";

    private MinuitVersion() {
    }
}
