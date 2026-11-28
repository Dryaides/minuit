package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.widget.Span;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/** {@link GamePlayers}' version spots: the listed players, the list slot, and the score info with its number format. */
final class PlayerListPort {

    private PlayerListPort() {
    }

    static Collection<PlayerInfo> listed(ClientPacketListener connection) {
        return connection.getListedOnlinePlayers();
    }

    static Objective listObjective(Scoreboard board) {
        return board.getDisplayObjective(DisplaySlot.LIST);
    }

    static int value(Objective o, String name) {
        ReadOnlyScoreInfo info = o.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly(name), o);
        return info == null ? 0 : info.value();
    }

    /** The score in its own or the objective's number format; a player without a score shows 0, as in the game. */
    static List<Span> score(Objective o, String name, Supplier<List<Span>> plain) {
        if (o == null) {
            return null;
        }
        ReadOnlyScoreInfo info = o.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly(name), o);
        NumberFormat format = o.numberFormatOrDefault(StyledFormat.PLAYER_LIST_DEFAULT);
        List<List<Span>> runs = GamePlayers.lines(info == null ? format.format(0) : info.formatValue(format));
        List<Span> first = runs.isEmpty() ? List.of() : runs.get(0);
        if (first.isEmpty() || first.get(0).text().isEmpty()) {
            return null;
        }
        return first;
    }
}
