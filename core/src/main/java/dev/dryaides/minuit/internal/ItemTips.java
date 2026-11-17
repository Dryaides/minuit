package dev.dryaides.minuit.internal;

/**
 * Who draws tooltips, the player's choice for the whole game. {@link #GAME}: minuit leaves the game's tooltips to
 * the game, and draws its own tips in their panel's theme. {@link #VANILLA}: every tip minuit draws, rich cards
 * included, sits in the game's own box and colours whatever the theme. {@link #THEMED}: the game's tooltips and
 * minuit's tips wear the theme.
 */
public enum ItemTips {
    GAME,
    VANILLA,
    THEMED;

    /** The mode saved as {@code name}, case aside; null for an unknown name. */
    public static ItemTips parse(String name) {
        if (name != null) {
            for (ItemTips m : values()) {
                if (m.name().equalsIgnoreCase(name)) {
                    return m;
                }
            }
        }
        return null;
    }
}
