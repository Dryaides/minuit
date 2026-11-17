package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.GlassPalette;
import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.Shapes;
import dev.dryaides.minuit.Theme;

import java.util.function.Function;

/**
 * The palette a tooltip draws on, reached without loading Themes: Themes installs its full lookup (the
 * player's family, its dark half) when it loads, and the site, which never loads it, keeps the fallback.
 */
public final class TipPalettes {
    private static volatile Function<Theme, Palette> lookup = TipPalettes::fallback;

    private TipPalettes() {
    }

    public static Palette of(Theme theme) {
        return lookup.apply(theme);
    }

    public static void install(Function<Theme, Palette> full) {
        lookup = full;
    }

    private static volatile java.util.function.Supplier<Palette> gameKeysBase;

    /** The dark palette the key caps on the game's own tooltip box start from; null until Themes has loaded. */
    public static Palette gameKeysBase() {
        java.util.function.Supplier<Palette> base = gameKeysBase;
        return base == null ? null : base.get();
    }

    public static void installGameKeysBase(java.util.function.Supplier<Palette> base) {
        gameKeysBase = base;
    }

    public static Palette fallback(Theme theme) {
        Palette p = theme.palette();
        return Shapes.luminance(p.surface()) < 0.18 ? p : GlassPalette.of(p);
    }
}
