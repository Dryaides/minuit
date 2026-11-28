package dev.dryaides.minuit.port.mc;

import com.mojang.authlib.GameProfile;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.PlayerEntry;
import dev.dryaides.minuit.draw.RichText;
import dev.dryaides.minuit.widget.Span;
import dev.dryaides.minuit.client.PlayerSkins;
import dev.dryaides.minuit.internal.port.PlayerBridge;
import dev.dryaides.minuit.internal.port.StyledLines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The client's player list for {@link dev.dryaides.minuit.client.ClientPlayers}, read from the game on each call. */
public final class GamePlayers implements PlayerBridge {

    @Override
    public List<PlayerEntry> listed() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return Collections.emptyList();
        }
        Collection<PlayerInfo> infos = PlayerListPort.listed(connection);
        List<PlayerEntry> out = new ArrayList<>(infos.size());
        for (PlayerInfo info : infos) {
            out.add(entry(info));
        }
        return out;
    }

    @Override
    public PlayerEntry self() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return null;
        }
        PlayerInfo info = player.connection.getPlayerInfo(player.getUUID());
        if (info != null) {
            return entry(info);
        }
        String name = player.getScoreboardName();
        return PlayerEntry.of(player.getUUID(), name, PlayerSkins.of(player.getUUID(), name));
    }

    @Override
    public int listObjective() {
        Objective o = listObjectiveOf(Minecraft.getInstance());
        if (o == null) {
            return LIST_NONE;
        }
        return o.getRenderType() == ObjectiveCriteria.RenderType.HEARTS ? LIST_HEARTS : LIST_INTEGER;
    }

    /** The profile name holds the score, as the game's list reads it. */
    @Override
    public int listValue(PlayerEntry p) {
        Objective o = listObjectiveOf(Minecraft.getInstance());
        return o == null ? 0 : PlayerListPort.value(o, p.name());
    }

    @Override
    public List<Span> listScore(PlayerEntry p) {
        return PlayerListPort.score(listObjectiveOf(Minecraft.getInstance()), p.name(), () -> PlayerBridge.super.listScore(p));
    }

    private static Objective listObjectiveOf(Minecraft client) {
        return client.level == null ? null : PlayerListPort.listObjective(client.level.getScoreboard());
    }

    /**
     * Whether the game draws its player list on this frame, as the game's Gui render decides it: the list key held, and either a
     * remote server, more than one listed player, or a list objective. Mirrors 26.x; not read from the jars.
     */
    public static boolean listShown(Minecraft client) {
        if (!client.options.keyPlayerList.isDown() || client.player == null || client.level == null) {
            return false;
        }
        return !client.isLocalServer() || PlayerListPort.listed(client.player.connection).size() > 1
                || PlayerListPort.listObjective(client.level.getScoreboard()) != null;
    }

    private static PlayerEntry entry(PlayerInfo info) {
        GameProfile profile = info.getProfile();
        UUID id = profile.getId();
        String name = profile.getName();
        Component shown = info.getTabListDisplayName();
        return new PlayerEntry(id, name, shown == null ? teamName(info.getTeam(), name) : span(shown), PlayerSkins.of(id, name),
                info.getLatency(), info.getGameMode() == GameType.SPECTATOR,
                info.getTeam() == null ? "" : info.getTeam().getName(), 0);
    }

    /** PlayerTeam.formatNameForTeam's result as one Span: prefix, name and suffix in the team's colour. */
    private static Span teamName(PlayerTeam team, String name) {
        if (team == null) {
            return null;
        }
        String text = team.getPlayerPrefix().getString() + name + team.getPlayerSuffix().getString();
        Integer rgb = team.getColor().getColor();
        return rgb == null ? Span.of(text, Palette.Role.TEXT) : Span.rgb(text, rgb);
    }

    /** The game's player list header or footer as its lines, each run in its own colour and style; none for null. */
    public static List<List<Span>> lines(Component text) {
        if (text == null) {
            return Collections.emptyList();
        }
        StyledLines out = new StyledLines();
        text.visit((style, run) -> {
            TextColor color = style.getColor();
            out.add(run, color == null ? -1 : color.getValue(), style(style));
            return Optional.empty();
        }, Style.EMPTY);
        return out.lines();
    }

    private static int style(Style s) {
        return (s.isBold() ? RichText.BOLD : 0) | (s.isItalic() ? RichText.ITALIC : 0)
                | (s.isUnderlined() ? RichText.UNDERLINE : 0) | (s.isStrikethrough() ? RichText.STRIKE : 0)
                | (s.isObfuscated() ? RichText.OBFUSCATED : 0);
    }

    private static Span span(Component text) {
        TextColor color = text.getStyle().getColor();
        return color == null ? Span.of(text.getString(), Palette.Role.TEXT) : Span.rgb(text.getString(), color.getValue());
    }
}
