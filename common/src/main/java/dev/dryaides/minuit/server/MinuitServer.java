package dev.dryaides.minuit.server;

import dev.dryaides.minuit.form.ClientInfo;
import dev.dryaides.minuit.form.FormServer;
import dev.dryaides.minuit.internal.Handshakes;
import dev.dryaides.minuit.internal.game.ServerForms;
import dev.dryaides.minuit.hud.PlayerListServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/** The server half of the kit: which players run minuit, from the hello their client sent, the forms and the player list card. */
public final class MinuitServer {

    private MinuitServer() {
    }

    /** The player's hello, kept until they leave; empty when their client has no minuit. */
    public static Optional<ClientInfo> client(ServerPlayer player) {
        return Handshakes.client(player.getUUID());
    }

    /**
     * The server's forms: {@code open} shows one on a player's screen, drawn by minuit when their
     * client has it, else as a vanilla dialog. Call it on the server thread.
     */
    public static FormServer<ServerPlayer> forms() {
        return ServerForms.forms();
    }

    /**
     * Each player's list card: {@code show} sends it to a client with minuit, which draws it in place of the game's
     * list when the card asks and the player lets it; a client without minuit gets the game's header and footer with
     * the lines' words and the first column's ints as the list objective. Call it on the server thread.
     */
    public static PlayerListServer<ServerPlayer> playerLists() {
        return ServerForms.playerLists();
    }
}
