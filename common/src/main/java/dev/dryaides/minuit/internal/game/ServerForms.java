package dev.dryaides.minuit.internal.game;

import dev.dryaides.minuit.form.FormServer;
import dev.dryaides.minuit.hud.PlayerListServer;
import dev.dryaides.minuit.internal.Handshakes;
import dev.dryaides.minuit.port.mc.Dialogs;
import dev.dryaides.minuit.port.mc.TabLists;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * The server end of the forms: one {@link FormServer} over {@code minuit:screen}, with what this
 * game version offers players whose client does not draw forms ({@link Dialogs#attach}); and of the
 * player list card: one {@link PlayerListServer} over {@code minuit:hud}, with the game's own header,
 * footer and list objective ({@link TabLists}) for the others. The loader entry points hand it the
 * senders, every {@code minuit:input} message, every hello and every leave, all on the server
 * thread.
 */
public final class ServerForms {

    private static volatile BiConsumer<ServerPlayer, byte[]> sender = (player, bytes) -> {
    };
    private static final FormServer<ServerPlayer> FORMS = Dialogs.attach(
            new FormServer<ServerPlayer>((player, bytes) -> sender.accept(player, bytes))
                    .keyedBy(ServerPlayer::getUUID)
                    .shopFallback(player -> Handshakes.hasShop(player.getUUID())));
    private static volatile BiConsumer<ServerPlayer, byte[]> hudSender = (player, bytes) -> {
    };
    private static final PlayerListServer<ServerPlayer> LISTS = new PlayerListServer<ServerPlayer>(
            (player, bytes) -> hudSender.accept(player, bytes), new PlayerListServer.Vanilla<ServerPlayer>() {
                @Override
                public boolean hasPlayerList(ServerPlayer player) {
                    return Handshakes.hasPlayerList(player.getUUID());
                }

                @Override
                public void headerFooter(ServerPlayer player, String header, String footer) {
                    TabLists.headerFooter(player, header, footer);
                }

                @Override
                public void scores(ServerPlayer player, String title, Map<UUID, Integer> scores) {
                    TabLists.scores(player, title, scores);
                }
            }).keyedBy(ServerPlayer::getUUID);

    private ServerForms() {
    }

    public static FormServer<ServerPlayer> forms() {
        return FORMS;
    }

    /** How this loader sends a {@code minuit:screen} message to one player; set once at start. */
    public static void sender(BiConsumer<ServerPlayer, byte[]> send) {
        sender = send;
    }

    public static void input(ServerPlayer player, byte[] bytes) {
        FORMS.receive(player, bytes);
    }

    public static void left(ServerPlayer player) {
        FORMS.left(player);
        LISTS.left(player);
    }

    public static PlayerListServer<ServerPlayer> playerLists() {
        return LISTS;
    }

    /** How this loader sends a {@code minuit:hud} message to one player; set once at start. */
    public static void hudSender(BiConsumer<ServerPlayer, byte[]> send) {
        hudSender = send;
    }

    /** The player's hello arrived: a card already shown the vanilla way moves to minuit's. */
    public static void hello(ServerPlayer player) {
        LISTS.hello(player);
    }

    /** True when the player's client sent a hello with {@code form/1}. */
    public static boolean hasForms(ServerPlayer player) {
        return Handshakes.hasForms(player.getUUID());
    }
}
