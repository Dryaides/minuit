package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.widget.PlayerEntry;
import dev.dryaides.minuit.internal.port.Platform;

import java.util.List;

/**
 * The players of the server the client is on, as the game's own list has them. Each call reads the game, so a
 * caller that does not draw a player list costs nothing. Empty with no game (a bench, the site). Client only.
 */
@Incubating
public final class ClientPlayers {

    private ClientPlayers() {
    }

    /** The players the game would show in its list, in no set order; {@code PlayerListPart} sorts them. */
    public static List<PlayerEntry> listed() {
        return Platform.players().listed();
    }

    /** The local player, or null outside a world. */
    public static PlayerEntry self() {
        return Platform.players().self();
    }
}
