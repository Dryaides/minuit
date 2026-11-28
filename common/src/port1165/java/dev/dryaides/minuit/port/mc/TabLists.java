package dev.dryaides.minuit.port.mc;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.UUID;

/**
 * The game's own player list for a client without minuit: the header and footer, and the list objective
 * {@value #OBJECTIVE} on the server's scoreboard, shared by every player on it. Scores go to online players only.
 * Server thread.
 */
public final class TabLists {

    static final String OBJECTIVE = "minuit_list";

    private TabLists() {
    }

    /** The 1.16.5 packet takes its texts only from a buffer. */
    public static void headerFooter(ServerPlayer player, String header, String footer) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeComponent(new TextComponent(header));
        buf.writeComponent(new TextComponent(footer));
        ClientboundTabListPacket packet = new ClientboundTabListPacket();
        try {
            packet.read(buf);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            buf.release();
        }
        player.connection.send(packet);
    }

    /** {@code title} null takes the objective away. */
    public static void scores(ServerPlayer player, String title, Map<UUID, Integer> scores) {
        ServerLevel level = player.getLevel();
        Scoreboard board = level.getScoreboard();
        Objective objective = board.getObjective(OBJECTIVE);
        if (title == null) {
            if (objective != null) {
                board.removeObjective(objective);
            }
            return;
        }
        if (objective == null) {
            objective = board.addObjective(OBJECTIVE, ObjectiveCriteria.DUMMY, new TextComponent(title),
                    ObjectiveCriteria.RenderType.INTEGER);
        }
        board.setDisplayObjective(0, objective);
        PlayerList players = level.getServer().getPlayerList();
        for (Map.Entry<UUID, Integer> score : scores.entrySet()) {
            ServerPlayer listed = players.getPlayer(score.getKey());
            if (listed != null) {
                board.getOrCreatePlayerScore(listed.getScoreboardName(), objective).setScore(score.getValue());
            }
        }
    }
}
