package dev.dryaides.minuit.internal.game;

import dev.dryaides.minuit.form.FormServer;
import dev.dryaides.minuit.hud.PlayerListServer;
import dev.dryaides.minuit.internal.Handshakes;
import dev.dryaides.minuit.port.mc.Dialogs;
import dev.dryaides.minuit.port.mc.TabLists;
import net.minecraft.entity.player.EntityPlayerMP;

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

    private static volatile BiConsumer<EntityPlayerMP, byte[]> sender = (player, bytes) -> {
    };
    private static final FormServer<EntityPlayerMP> FORMS = Dialogs.attach(
            new FormServer<EntityPlayerMP>((player, bytes) -> sender.accept(player, bytes))
                    .keyedBy(EntityPlayerMP::getUniqueID)
                    .shopFallback(player -> Handshakes.hasShop(player.getUniqueID())));
    private static volatile BiConsumer<EntityPlayerMP, byte[]> hudSender = (player, bytes) -> {
    };
    private static final PlayerListServer<EntityPlayerMP> LISTS = new PlayerListServer<EntityPlayerMP>(
            (player, bytes) -> hudSender.accept(player, bytes), new PlayerListServer.Vanilla<EntityPlayerMP>() {
                @Override
                public boolean hasPlayerList(EntityPlayerMP player) {
                    return Handshakes.hasPlayerList(player.getUniqueID());
                }

                @Override
                public void headerFooter(EntityPlayerMP player, String header, String footer) {
                    TabLists.headerFooter(player, header, footer);
                }

                @Override
                public void scores(EntityPlayerMP player, String title, Map<UUID, Integer> scores) {
                    TabLists.scores(player, title, scores);
                }
            }).keyedBy(EntityPlayerMP::getUniqueID);

    private ServerForms() {
    }

    public static FormServer<EntityPlayerMP> forms() {
        return FORMS;
    }

    /** How this loader sends a {@code minuit:screen} message to one player; set once at start. */
    public static void sender(BiConsumer<EntityPlayerMP, byte[]> send) {
        sender = send;
    }

    public static void input(EntityPlayerMP player, byte[] bytes) {
        FORMS.receive(player, bytes);
    }

    public static void left(EntityPlayerMP player) {
        FORMS.left(player);
        LISTS.left(player);
    }

    public static PlayerListServer<EntityPlayerMP> playerLists() {
        return LISTS;
    }

    /** How this loader sends a {@code minuit:hud} message to one player; set once at start. */
    public static void hudSender(BiConsumer<EntityPlayerMP, byte[]> send) {
        hudSender = send;
    }

    /** The player's hello arrived: a card already shown the vanilla way moves to minuit's. */
    public static void hello(EntityPlayerMP player) {
        LISTS.hello(player);
    }

    /** True when the player's client sent a hello with {@code form/1}. */
    public static boolean hasForms(EntityPlayerMP player) {
        return Handshakes.hasForms(player.getUniqueID());
    }
}
