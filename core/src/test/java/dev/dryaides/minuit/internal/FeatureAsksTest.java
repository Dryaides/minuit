package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Feature;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.internal.port.GamePlatform;
import dev.dryaides.minuit.internal.port.Platform;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Minimal mode: a pack that installs minuit only for a mod that needs it sees no
 * change; a mod that asks for a feature turns it on; the player's file, then the modpack's, decide over any mod.
 */
class FeatureAsksTest {

    private static ClientConfigFile.Settings asSeen(String playerFile, String packFile) {
        ClientConfigFile.Settings pack = packFile == null ? null : ClientConfigFile.parsePack(packFile);
        return ClientConfigFile.resolve(ClientConfigFile.parse(playerFile), pack).withAsks(FeatureAsks.all());
    }

    @AfterEach
    void forget() {
        FeatureAsks.clear();
    }

    /** No mod asks: a fresh install with no file shows no tab, game tooltips and toasts, no whole-game theme, no HUD change. */
    @Test
    void quietInstallTurnsNothingOn() {
        ClientConfigFile.Settings s = asSeen("{}", null);
        assertFalse(s.get(ContainerTab.KEY).shown());
        assertFalse(s.get(WholeGame.KEY));
        assertEquals(ItemTips.GAME, s.get(ItemTips.KEY));
        assertEquals(GameToasts.GAME, s.get(GameToasts.KEY));
        assertFalse(ClientConfigFile.playerList(s, null, false));
        assertEquals(null, s.get(HeldCardLines.KEY));
        assertFalse(s.get(ChatBubbles.KEY));
        assertFalse(s.get(BedrockHotbar.KEY));
    }

    /** One mod lists two features in its metadata: those two turn on, the rest stay off. */
    @Test
    void oneModAskingTurnsOnWhatItNames() {
        FeatureAsks.fromMetadata("mymod", "theme_tab, WHOLE_GAME");
        ClientConfigFile.Settings s = asSeen("{}", null);
        assertTrue(s.get(ContainerTab.KEY).shown());
        assertTrue(s.get(WholeGame.KEY));
        assertEquals(ItemTips.GAME, s.get(ItemTips.KEY));
        assertFalse(s.get(ChatBubbles.KEY));
    }

    /** The player's false and the modpack's false both beat a mod's ask; saving after an ask writes no asked key. */
    @Test
    void playerThenPackWinOverAMod() {
        FeatureAsks.fromMetadata("mymod", List.of("whole_game", "game_tooltips", "chat_bubbles"));
        ClientConfigFile.Settings s = asSeen("{\"version\": 3, \"wholeGame\": false}", "{\"itemTips\": \"vanilla\"}");
        assertFalse(s.get(WholeGame.KEY));
        assertEquals(ItemTips.VANILLA, s.get(ItemTips.KEY));
        assertTrue(s.get(ChatBubbles.KEY));
        com.google.gson.JsonObject saved = com.google.gson.JsonParser.parseString(
                ClientConfigFile.write(s.with(HostState.REDUCED_MOTION, true))).getAsJsonObject();
        assertFalse(saved.has("chatBubbles"));
        assertFalse(saved.has("itemTips"));
    }

    /** A feature stays on while one asker remains; a name this minuit does not know, or MENUS, asks for nothing. */
    @Test
    void asksCountPerModAndUnknownNamesAreSkipped() {
        FeatureAsks.fromMetadata("a", "player_list");
        FeatureAsks.fromMetadata("b", new Object[] {"player_list", "menus", "glow_frames"});
        FeatureAsks.drop("a", Feature.PLAYER_LIST);
        assertEquals(Set.of(Feature.PLAYER_LIST), FeatureAsks.now());
        assertTrue(ClientConfigFile.playerList(asSeen("{}", null), null, false));
        FeatureAsks.drop("b", Feature.PLAYER_LIST);
        assertFalse(ClientConfigFile.playerList(asSeen("{}", null), null, false));
    }

    /** A mod asked for chat bubbles, the player turned them off, then reset: the player's key is gone and the ask shows again. */
    @Test
    void resetBringsBackWhatAModAsked() {
        FeatureAsks.fromMetadata("mymod", "chat_bubbles");
        ClientConfigFile.Settings off = asSeen("{\"version\": 3, \"chatBubbles\": false}", null);
        assertFalse(off.get(ChatBubbles.KEY));
        ClientConfigFile.Settings reset = off.with(ChatBubbles.KEY, null);
        assertFalse(reset.isSet(ChatBubbles.KEY));
        assertTrue(reset.get(ChatBubbles.KEY));
    }

    /**
     * The player withholds a mod on the "Other mods" page: the bubbles only that mod asked for go off, the theme
     * tab another mod also asks for stays on, and the withheld list is the player's to save.
     */
    @Test
    void withholdingAModDropsOnlyWhatItAloneAsked() {
        FeatureAsks.fromMetadata("bubbly", "chat_bubbles, theme_tab");
        FeatureAsks.fromMetadata("other", "theme_tab");
        ClientConfigFile.Settings withheld = asSeen("{}", null).with(FeatureAsks.WITHHELD, Set.of("bubbly"));
        assertFalse(withheld.get(ChatBubbles.KEY));
        assertTrue(withheld.get(ContainerTab.KEY).shown());
        ClientConfigFile.Settings reread = asSeen(ClientConfigFile.write(withheld), null);
        assertEquals(Set.of("bubbly"), reread.withheld());
        assertFalse(reread.get(ChatBubbles.KEY));
    }

    /**
     * A mod asked for the Bedrock hotbar; the player flipped the row off then on, then withheld that mod on "Mods using
     * minuit": API.md says off withholds the mod's asks, so the hotbar goes back to the game's place.
     */
    @Test
    void flippingBackThenWithholdingTheAskerTurnsTheLookOff(@TempDir Path game) {
        Platform.install(new GamePlatform() {
            @Override
            public Path gameDir() {
                return game;
            }
        });
        FeatureAsks.fromMetadata("hotbarmod", "bedrock_hotbar");
        assertTrue(MinuitClient.bedrockHotbar());
        MinuitClient.bedrockHotbar(false);
        MinuitClient.bedrockHotbar(true);
        MinuitClient.grantMod("hotbarmod", false);
        assertFalse(MinuitClient.bedrockHotbar());
        MinuitClient.grantMod("hotbarmod", true);
    }
}
