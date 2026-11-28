package dev.dryaides.minuit.wire;

/** The channel ids of minuit, {@code minuit:<path>}, registered as optional by every build. */
public final class Channels {

    public static final String NAMESPACE = "minuit";

    /** Both directions: the handshake. */
    public static final String HELLO = "hello";
    /** Server to client: open, patch, close. */
    public static final String SCREEN = "screen";
    /** Client to server: change, press, closed. */
    public static final String INPUT = "input";
    /** Server to client, from 3.0: the player list card, to clients announcing {@link Caps#PLAYERLIST_1}. */
    public static final String HUD = "hud";

    private Channels() {
    }
}
