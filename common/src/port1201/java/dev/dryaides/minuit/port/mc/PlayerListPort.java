package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.widget.Span;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/** {@link GamePlayers}' version spots: the listed players, the list slot and the plain integer score. */
final class PlayerListPort {

    private PlayerListPort() {
    }

    static Collection<PlayerInfo> listed(ClientPacketListener connection) {
        return connection.getListedOnlinePlayers();
    }

    static Objective listObjective(Scoreboard board) {
        return board.getDisplayObjective(0);
    }

    static int value(Objective o, String name) {
        return o.getScoreboard().getOrCreatePlayerScore(name, o).getScore();
    }

    static List<Span> score(Objective o, String name, Supplier<List<Span>> plain) {
        return plain.get();
    }
}
