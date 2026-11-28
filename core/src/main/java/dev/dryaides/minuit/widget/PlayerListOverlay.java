package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Feature;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.internal.ItemTipLook;
import dev.dryaides.minuit.internal.TipLayout;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.client.ClientPlayers;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.internal.GameArea;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ServerPlayerList;
import dev.dryaides.minuit.internal.port.Platform;
import dev.dryaides.minuit.internal.port.PlayerBridge;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The card minuit draws in place of the game's player list, on the frames the game would draw its list (the list key
 * held), at the place it sits: top centre, the game's own top offset. It replaces the game's list only while the
 * {@link Feature#PLAYER_LIST} switch resolves on: the player's setting, else the modpack's {@code playerList} in
 * {@code minuit/modpack/settings.json}, else the request of the server the player joined, else off. A mod never
 * turns it on by itself; to show a card beside the game's list, on the mod's own key, it adds a {@link HudWidget}
 * of a {@link TipCardComponent} to {@link HudLayer#main()}.
 *
 * <pre>{@code
 * PlayerListPart players = new PlayerListPart(ClientPlayers::listed).ping();
 * PlayerListOverlay.content("mymod", () -> Tip.card().center()
 *         .line(Span.of("My Server").bold()).rule(Tip.RuleStyle.ORNAMENT).part(players).build());
 * }</pre>
 *
 * <p>The card a server sent on {@code minuit:hud} comes first, then a mod's content; with neither, the card holds
 * the game's own list in the theme: its header lines, the listed players with their ping, its footer lines. When
 * several mods register content, the last one wins and the log names the mod it replaced. The card wears the
 * registering mod's theme, the server's card and the game's data minuit's own.
 */
@Incubating
public final class PlayerListOverlay {

    static final int TOP = 10;

    private static volatile Card content;
    private static final PlayerListPart GAME_ROWS = new PlayerListPart(ClientPlayers::listed).ping();
    private static final PlayerListPart GAME_SCORES = new PlayerListPart(ClientPlayers::listed)
            .score(p -> Platform.players().listScore(p)).ping();
    private static final PlayerListPart GAME_HEARTS = new PlayerListPart(ClientPlayers::listed)
            .hearts(p -> Platform.players().listValue(p)).ping();

    private record Card(String modId, Supplier<Tip> tip) {
    }

    private PlayerListOverlay() {
    }

    /**
     * The card {@code modId} shows in place of the game's player list while the switch is on, built on each frame it
     * shows. A later call from another mod replaces it; a null {@code card} takes back {@code modId}'s own.
     */
    public static synchronized void content(String modId, Supplier<Tip> card) {
        Objects.requireNonNull(modId);
        Card now = content;
        if (card == null) {
            if (now != null && now.modId().equals(modId)) {
                content = null;
            }
            return;
        }
        if (now != null && !now.modId().equals(modId)) {
            Platform.note("[minuit] Player list card of " + modId + " replaces the one of " + now.modId());
        }
        content = new Card(modId, card);
    }

    private static String lastDrawn;

    /**
     * Called by the game's player list hook at its head: false while the switch is off, before anything else is
     * read, and the game draws its own list. Else draws the card at the list's place, {@code guiWidth} the
     * screen's width in GUI pixels, and returns true for the hook to skip the game's draw. {@code header} and
     * {@code footer} are the game's header and footer lines, each a list of styled runs, read only when no mod registered content.
     */
    @Internal
    public static boolean drawInPlace(Draw d, int guiWidth, Supplier<List<List<Span>>> header,
            Supplier<List<List<Span>>> footer) {
        if (!MinuitClient.on(Feature.PLAYER_LIST)) {
            noteDrawn("by the game");
            return false;
        }
        Tip server = ServerPlayerList.tip();
        Card card = server == null ? content : null;
        Tip tip = server != null ? server : card == null ? gameList(header.get(), footer.get()) : card.tip().get();
        Function<String, Theme> themes = HostState.hudThemes();
        Theme theme = themes == null ? null : card == null ? GameArea.PLAYER_LIST.look() : themes.apply(card.modId());
        if (tip == null || tip.isEmpty() || theme == null) {
            noteDrawn("by the game");
            return false;
        }
        noteDrawn(server != null || card != null ? "as card" : "as game list");
        TipLayout layout = TipLayout.of(d, tip, theme);
        int pad = TipCardComponent.PAD;
        layout.draw(d, (guiWidth - layout.w - 2 * pad) / 2, TOP - 1, pad - ItemTipLook.PAD);
        return true;
    }

    private static void noteDrawn(String how) {
        if (!how.equals(lastDrawn)) {
            lastDrawn = how;
            dev.dryaides.minuit.internal.GameLog.info("minuit: player list drawn " + how);
        }
    }

    private static Tip gameList(List<List<Span>> header, List<List<Span>> footer) {
        Tip.Builder card = Tip.card().center();
        for (List<Span> line : header) {
            card.line(line.toArray(new Span[0]));
        }
        int objective = Platform.players().listObjective();
        card.part(objective == PlayerBridge.LIST_HEARTS ? GAME_HEARTS
                : objective == PlayerBridge.LIST_INTEGER ? GAME_SCORES : GAME_ROWS);
        for (List<Span> line : footer) {
            card.line(line.toArray(new Span[0]));
        }
        return card.build();
    }
}
