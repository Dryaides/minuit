package dev.dryaides.minuit.port.mc;

import com.mojang.authlib.GameProfile;
import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.PlayerEntry;
import dev.dryaides.minuit.Span;
import dev.dryaides.minuit.client.PlayerSkins;
import dev.dryaides.minuit.internal.port.PlayerBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.DisplaySlot;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** The client's player list for {@link dev.dryaides.minuit.client.ClientPlayers}, read from the game on each call. Client only. */
public final class GamePlayers implements PlayerBridge {

    @Override
    public List<PlayerEntry> listed() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return Collections.emptyList();
        }
        Collection<PlayerInfo> infos = connection.getListedOnlinePlayers();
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

    /**
     * Whether the game draws its player list on this frame, as Hud.extractTabList decides it: the list key held, and either a
     * remote server, more than one listed player, or a list objective.
     */
    public static boolean listShown(Minecraft client) {
        if (!client.options.keyPlayerList.isDown() || client.player == null || client.level == null) {
            return false;
        }
        return !client.isLocalServer() || client.player.connection.getListedOnlinePlayers().size() > 1
                || client.level.getScoreboard().getDisplayObjective(DisplaySlot.LIST) != null;
    }

    private static PlayerEntry entry(PlayerInfo info) {
        GameProfile profile = info.getProfile();
        UUID id = profile.id();
        String name = profile.name();
        Component shown = info.getTabListDisplayName();
        return new PlayerEntry(id, name, shown == null ? teamName(info.getTeam(), name) : span(shown), PlayerSkins.of(id, name),
                info.getLatency(), info.getGameMode() == GameType.SPECTATOR,
                info.getTeam() == null ? "" : info.getTeam().getName(), info.getTabListOrder());
    }

    /** 26.1 and 26.2 type the team colour differently; the game's own formatting puts it on the root style in both. */
    private static Span teamName(PlayerTeam team, String name) {
        return team == null ? null : span(PlayerTeam.formatNameForTeam(team, Component.literal(name)));
    }

    private static Span span(Component text) {
        TextColor color = text.getStyle().getColor();
        return color == null ? Span.of(text.getString(), Palette.Role.TEXT) : Span.rgb(text.getString(), color.getValue());
    }
}
