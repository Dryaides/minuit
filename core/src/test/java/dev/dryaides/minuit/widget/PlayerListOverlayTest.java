package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.internal.ClientConfigFile;
import dev.dryaides.minuit.internal.port.GamePlatform;
import dev.dryaides.minuit.internal.port.Platform;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Rule for the player list: minuit's card replaces the game's list only when the switch
 * {@code playerList} resolves on, player before modpack before the server's request, else off; the player's "vanilla"
 * wins over everything, and a mod's registered card alone never hides the game's list.
 */
class PlayerListOverlayTest {

    private static final String PLAYER_UNSET = "{\"version\": 3}";
    private static final String PLAYER_VANILLA = "{\"version\": 3, \"playerList\": false}";
    private static final String PACK_ON = "{\"playerList\": true}";
    private static final String PACK_OFF = "{\"playerList\": false}";
    private static final String PACK_UNSET = "{}";

    private static boolean on(String player, String pack, boolean serverAsks) {
        ClientConfigFile.Settings packFile = ClientConfigFile.parsePack(pack);
        ClientConfigFile.Settings resolved = ClientConfigFile.resolve(ClientConfigFile.parse(player), packFile);
        return ClientConfigFile.playerList(resolved, packFile, serverAsks);
    }

    @Test
    void playerVanillaBeatsThePackAndTheServer() {
        assertFalse(on(PLAYER_VANILLA, PACK_ON, false));
        assertFalse(on(PLAYER_VANILLA, PACK_ON, true));
    }

    @Test
    void packOnWithNoPlayerChoiceGivesTheCard() {
        assertTrue(on(PLAYER_UNSET, PACK_ON, false));
    }

    @Test
    void nothingSetKeepsTheGameList() {
        assertFalse(on(PLAYER_UNSET, PACK_UNSET, false));
    }

    /** The server's request counts only where neither the player nor the pack decided. */
    @Test
    void serverRequestComesAfterThePack() {
        assertTrue(on(PLAYER_UNSET, PACK_UNSET, true));
        assertFalse(on(PLAYER_UNSET, PACK_OFF, true));
    }

    /** The player's flip on the theme page is saved as the player's and outlives a pack that turns the card on. */
    @Test
    void playerFlipIsSavedOverThePack() {
        ClientConfigFile.Settings pack = ClientConfigFile.parsePack(PACK_ON);
        ClientConfigFile.Settings resolved = ClientConfigFile.resolve(ClientConfigFile.parse(PLAYER_UNSET), pack);
        ClientConfigFile.Settings saved = ClientConfigFile.parse(ClientConfigFile.write(resolved.with(dev.dryaides.minuit.internal.ServerPlayerList.KEY, false)));
        assertFalse(ClientConfigFile.playerList(ClientConfigFile.resolve(saved, pack), pack, true));
    }

    /**
     * minuit with a mod that registered its card, no pack file and no player choice: the hook leaves the game's list
     * to the game and never builds the mod's card.
     */
    @Test
    void registeredContentWithTheSwitchOffDrawsNothing(@TempDir Path game) {
        Platform.install(new GamePlatform() {
            @Override
            public Path gameDir() {
                return game;
            }
        });
        AtomicInteger built = new AtomicInteger();
        PlayerListOverlay.content("testmod", () -> {
            built.incrementAndGet();
            return Tip.card().line("Myth SMP").build();
        });
        try {
            assertFalse(PlayerListOverlay.drawInPlace(null, 427, List::of, List::of));
            assertEquals(0, built.get());
        } finally {
            PlayerListOverlay.content("testmod", null);
        }
    }
}
