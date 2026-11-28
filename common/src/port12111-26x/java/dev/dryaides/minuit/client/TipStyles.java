package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.theme.Theme;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Tells the tooltip background hook which theme a minuit tip wears: the tip goes to the game with the style
 * {@code minuit:tip/<n>}, and the hook reads the theme back from it.
 */
@Internal
public final class TipStyles {

    private static final String PREFIX = "tip/";
    private static final int MAX = 64;
    private static final List<Theme> THEMES = new ArrayList<>();
    private static final List<Identifier> IDS = new ArrayList<>();

    private TipStyles() {
    }

    static Identifier id(Theme theme) {
        int i = indexOf(theme);
        if (i < 0) {
            if (THEMES.size() >= MAX) {
                THEMES.clear();
                IDS.clear();
            }
            i = THEMES.size();
            THEMES.add(theme);
            IDS.add(Identifier.fromNamespaceAndPath("minuit", PREFIX + i));
        }
        return IDS.get(i);
    }

    /** The theme of a minuit tip's style, or null for any other style. */
    public static Theme theme(Identifier style) {
        if (style == null || !"minuit".equals(style.getNamespace()) || !style.getPath().startsWith(PREFIX)) {
            return null;
        }
        try {
            int i = Integer.parseInt(style.getPath().substring(PREFIX.length()));
            return i < THEMES.size() ? THEMES.get(i) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int indexOf(Theme theme) {
        for (int i = 0; i < THEMES.size(); i++) {
            if (THEMES.get(i) == theme) {
                return i;
            }
        }
        return THEMES.indexOf(theme);
    }
}
