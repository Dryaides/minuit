package dev.dryaides.minuit.port.mc;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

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

    public static void headerFooter(ServerPlayer player, String header, String footer) {
        player.connection.send(new ClientboundTabListPacket(Component.literal(header), Component.literal(footer)));
    }

    /** {@code title} null takes the objective away. */
    public static void scores(ServerPlayer player, String title, Map<UUID, Integer> scores) {
        ServerLevel level = (ServerLevel) player.level();
        Scoreboard board = level.getScoreboard();
        Objective objective = board.getObjective(OBJECTIVE);
        if (title == null) {
            if (objective != null) {
                board.removeObjective(objective);
            }
            return;
        }
        if (objective == null) {
            objective = board.addObjective(OBJECTIVE, ObjectiveCriteria.DUMMY, Component.literal(title),
                    ObjectiveCriteria.RenderType.INTEGER, true, null);
        }
        board.setDisplayObjective(DisplaySlot.LIST, objective);
        PlayerList players = level.getServer().getPlayerList();
        for (Map.Entry<UUID, Integer> score : scores.entrySet()) {
            ServerPlayer listed = players.getPlayer(score.getKey());
            if (listed != null) {
                board.getOrCreatePlayerScore(listed, objective).set(score.getValue());
            }
        }
    }
}
