package dev.dryaides.minuit;

import dev.dryaides.minuit.widget.HeldItemCard;
import dev.dryaides.minuit.widget.PlayerListOverlay;

/**
 * A part of the game that minuit restyles only when something turns it on, off for everyone otherwise: the player's
 * file wins, then the modpack's {@code settings.json}, then a mod's ask ({@link Minuit.Features#turnOn}, or
 * {@code minuit_features} in the mod's metadata). Read with {@link Minuit#features()}. Everything else minuit draws
 * (HUD parts, bubbles, world tags, kit menus, server forms) shows only when a mod uses it.
 */
@Incubating
public enum Feature {
    /** The theme tab on the game's container screens, which opens the theme page. */
    THEME_TAB,
    /** The game's tooltips drawn in the theme. */
    GAME_TOOLTIPS,
    /** The game's advancement toasts drawn in the theme. */
    GAME_TOASTS,
    /** The game's own screens worn in the theme. */
    WHOLE_GAME,
    /**
     * The modpack's menu look: background, logo and pictures on the game's menus and container screens, and its
     * pointer. On when the modpack's settings name {@code menus}, {@code containers} or {@code cursor} while
     * {@link #WHOLE_GAME} is on; without them minuit's hooks on those screens return at once.
     */
    MENUS,
    /** minuit's card ({@link PlayerListOverlay}) drawn in place of the game's player list. */
    PLAYER_LIST,
    /** The held item's card ({@link HeldItemCard}) in place of the game's name line. */
    HELD_ITEM_CARD,
    /** A player's chat line shown as a speech bubble over that player. */
    CHAT_BUBBLES,
    /** The game's hotbar and the bars above it lifted to where Bedrock Edition draws them. */
    BEDROCK_HOTBAR
}
