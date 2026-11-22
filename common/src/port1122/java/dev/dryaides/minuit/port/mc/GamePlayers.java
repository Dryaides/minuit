package dev.dryaides.minuit.port.mc;

import com.mojang.authlib.GameProfile;
import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.PlayerEntry;
import dev.dryaides.minuit.Span;
import dev.dryaides.minuit.client.PlayerSkins;
import dev.dryaides.minuit.internal.port.PlayerBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.GameType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** The client's player list for {@link dev.dryaides.minuit.client.ClientPlayers}, read from the game on each call. Client only. */
public final class GamePlayers implements PlayerBridge {

    @Override
    public List<PlayerEntry> listed() {
        NetHandlerPlayClient connection = Minecraft.getMinecraft().getConnection();
        if (connection == null) {
            return Collections.emptyList();
        }
        Collection<NetworkPlayerInfo> infos = connection.getPlayerInfoMap();
        List<PlayerEntry> out = new ArrayList<>(infos.size());
        for (NetworkPlayerInfo info : infos) {
            out.add(entry(info));
        }
        return out;
    }

    @Override
    public PlayerEntry self() {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null) {
            return null;
        }
        NetworkPlayerInfo info = player.connection.getPlayerInfo(player.getUniqueID());
        if (info != null) {
            return entry(info);
        }
        String name = player.getName();
        return PlayerEntry.of(player.getUniqueID(), name, PlayerSkins.of(player.getUniqueID(), name));
    }

    /**
     * Whether the game draws its player list on this frame, as GuiIngameForge.renderPlayerList decides it: the list
     * key held, and either a remote server, more than one player, or a list objective. Mirrors 26.x; not read from the
     * 1.12.2 jar.
     */
    public static boolean listShown(Minecraft client) {
        if (!client.gameSettings.keyBindPlayerList.isKeyDown() || client.player == null || client.world == null) {
            return false;
        }
        return !client.isIntegratedServerRunning() || client.player.connection.getPlayerInfoMap().size() > 1
                || client.world.getScoreboard().getObjectiveInDisplaySlot(0) != null;
    }

    private static PlayerEntry entry(NetworkPlayerInfo info) {
        GameProfile profile = info.getGameProfile();
        UUID id = profile.getId();
        String name = profile.getName();
        ITextComponent shown = info.getDisplayName();
        return new PlayerEntry(id, name, shown == null ? teamName(info.getPlayerTeam(), name) : span(shown), PlayerSkins.of(id, name),
                info.getResponseTime(), info.getGameType() == GameType.SPECTATOR,
                info.getPlayerTeam() == null ? "" : info.getPlayerTeam().getName(), 0);
    }

    /**
     * ScorePlayerTeam.formatPlayerName's text as one Span: section codes stripped, the first colour code in it (a 1.12
     * server puts the team colour in the prefix), else the team's colour.
     */
    private static Span teamName(ScorePlayerTeam team, String name) {
        if (team == null) {
            return null;
        }
        String formatted = ScorePlayerTeam.formatPlayerName(team, name);
        TextFormatting color = team.getColor();
        for (int i = formatted.indexOf('\u00a7'); i >= 0 && i + 1 < formatted.length(); i = formatted.indexOf('\u00a7', i + 1)) {
            TextFormatting code = byCode(formatted.charAt(i + 1));
            if (code != null && code.isColor()) {
                color = code;
                break;
            }
        }
        return colored(TextFormatting.getTextWithoutFormattingCodes(formatted), color);
    }

    private static TextFormatting byCode(char code) {
        char lower = Character.toLowerCase(code);
        for (TextFormatting value : TextFormatting.values()) {
            if (value.toString().charAt(1) == lower) {
                return value;
            }
        }
        return null;
    }

    private static Span span(ITextComponent text) {
        return colored(TextFormatting.getTextWithoutFormattingCodes(text.getUnformattedText()), text.getStyle().getColor());
    }

    /** 1.12.2 names a colour, not an rgb: this is FontRenderer's table for the 16 named colours. */
    private static Span colored(String plain, TextFormatting color) {
        if (color == null || !color.isColor()) {
            return Span.of(plain, Palette.Role.TEXT);
        }
        int i = color.getColorIndex();
        int bright = (i >> 3 & 1) * 85;
        int r = (i >> 2 & 1) * 170 + bright;
        int g = (i >> 1 & 1) * 170 + bright;
        int b = (i & 1) * 170 + bright;
        if (i == 6) {
            r += 85;
        }
        return Span.rgb(plain, r << 16 | g << 8 | b);
    }
}
