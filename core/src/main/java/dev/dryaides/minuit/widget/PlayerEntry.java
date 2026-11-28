package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.theme.Palette;
import java.util.UUID;

/**
 * One player of the client's list, for {@link PlayerListPart}: a profile name, the name shown (a team colour, a
 * nickname), the skin, the latency the server reports, whether the player spectates, the team and the list order.
 *
 * @param latency milliseconds; negative while the server has not measured it
 * @param team the team's name, empty for a player in no team
 * @param listOrder the server's list order, higher first; 0 on versions without one
 */
@Incubating
public record PlayerEntry(UUID id, String name, Span displayName, AsyncImage skin, int latency, boolean spectator,
        String team, int listOrder) {

    public PlayerEntry {
        if (id == null || name == null) {
            throw new IllegalArgumentException("id and name");
        }
        if (displayName == null) {
            displayName = Span.of(name, Palette.Role.TEXT);
        }
        if (team == null) {
            team = "";
        }
    }

    /** A player shown under the profile name, with no measured latency yet. */
    public static PlayerEntry of(UUID id, String name, AsyncImage skin) {
        return new PlayerEntry(id, name, null, skin, -1, false, "", 0);
    }
}
