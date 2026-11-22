package dev.dryaides.minuit.internal.port;

import dev.dryaides.minuit.PlayerEntry;

import java.util.List;

/** The client's player list, for {@code client.ClientPlayers}; read only when a caller asks. Not API. */
public interface PlayerBridge {

    /** No game: nobody is listed and there is no local player. */
    PlayerBridge NONE = new PlayerBridge() {
        @Override
        public List<PlayerEntry> listed() {
            return List.of();
        }

        @Override
        public PlayerEntry self() {
            return null;
        }
    };

    /** The players the game would show in its list, in any order. */
    List<PlayerEntry> listed();

    /** The local player's entry, or null outside a world. */
    PlayerEntry self();
}
