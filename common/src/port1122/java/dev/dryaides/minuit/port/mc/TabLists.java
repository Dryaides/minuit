package dev.dryaides.minuit.port.mc;

import io.netty.buffer.Unpooled;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SPacketPlayerListHeaderFooter;
import net.minecraft.scoreboard.IScoreCriteria;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.management.PlayerList;
import net.minecraft.util.text.TextComponentString;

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

    /** The 1.12.2 packet takes its texts only from a buffer. */
    public static void headerFooter(EntityPlayerMP player, String header, String footer) {
        PacketBuffer buf = new PacketBuffer(Unpooled.buffer());
        buf.writeTextComponent(new TextComponentString(header));
        buf.writeTextComponent(new TextComponentString(footer));
        SPacketPlayerListHeaderFooter packet = new SPacketPlayerListHeaderFooter();
        try {
            packet.readPacketData(buf);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            buf.release();
        }
        player.connection.sendPacket(packet);
    }

    /** {@code title} null takes the objective away. */
    public static void scores(EntityPlayerMP player, String title, Map<UUID, Integer> scores) {
        Scoreboard board = player.getServerWorld().getScoreboard();
        ScoreObjective objective = board.getObjective(OBJECTIVE);
        if (title == null) {
            if (objective != null) {
                board.removeObjective(objective);
            }
            return;
        }
        if (objective == null) {
            objective = board.addScoreObjective(OBJECTIVE, IScoreCriteria.DUMMY);
            objective.setDisplayName(title);
        }
        board.setObjectiveInDisplaySlot(0, objective);
        PlayerList players = player.getServerWorld().getMinecraftServer().getPlayerList();
        for (Map.Entry<UUID, Integer> score : scores.entrySet()) {
            EntityPlayerMP listed = players.getPlayerByUUID(score.getKey());
            if (listed != null) {
                board.getOrCreateScore(listed.getName(), objective).setScorePoints(score.getValue());
            }
        }
    }
}
