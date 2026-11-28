package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.internal.ThemeChoices;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientConfigFileTest {

    private static final ThemeChoice TEAL_SLATE = new ThemeChoice("slate", "teal", ThemeChoice.Variant.DARK);

    /** The file before per-mod choices held one choice for every screen: it becomes the global preference. */
    @Test
    void oldSingleChoiceReadsAsGlobal() {
        ThemeChoices read = ClientConfigFile.parse(
                "{\"theme\": {\"family\": \"slate\", \"chroma\": \"teal\", \"variant\": \"dark\"}}").choices();
        assertEquals(new ThemeChoices(TEAL_SLATE, Map.of()), read);
    }

    /** The old "Per mod" card ({@code own}) meant no choice: every mod keeps its own default theme. */
    @Test
    void oldOwnReadsAsNoChoice() {
        assertEquals(ThemeChoices.NONE, ClientConfigFile.parse(
                "{\"theme\": {\"family\": \"own\", \"chroma\": \"default\", \"variant\": \"auto\"}}").choices());
        assertEquals(ThemeChoices.NONE, ClientConfigFile.parse("{\"theme\": 3").choices());
    }

    @Test
    void newShapeKeepsGlobalAndEachMod() {
        ThemeChoices read = ClientConfigFile.parse("""
                {"global": {"family": "slate", "chroma": "teal", "variant": "dark"},
                 "mods": {"goodboy": {"family": "bubbly", "chroma": "cream", "variant": "light"}, "broken": 4}}""").choices();
        assertEquals(TEAL_SLATE, read.global());
        assertEquals(Map.of("goodboy", new ThemeChoice("bubbly", "cream", ThemeChoice.Variant.LIGHT)), read.mods());
    }

    /** Leather and Paper are gone, a saved leather choice reads as Bubbly in Cream. */
    @Test
    void savedLeatherAndPaperReadAsBubblyCream() {
        ThemeChoices read = ClientConfigFile.parse("""
                {"mods": {"goodboy": {"family": "leather", "chroma": "paper", "variant": "light"}}}""").choices();
        assertEquals(new ThemeChoice("bubbly", "cream", ThemeChoice.Variant.LIGHT), read.forMod("goodboy"));
    }

    /**
     * A player who wrote {@code "reducedMotion": true} by hand keeps it after the theme page saves a
     * pick; a file without the key, or with a non-boolean, means full motion.
     */
    @Test
    void reducedMotionFlagReadAndKeptOnSave() {
        ClientConfigFile.Settings read = ClientConfigFile.parse("""
                {"global": {"family": "slate", "chroma": "teal", "variant": "dark"}, "reducedMotion": true}""");
        assertTrue(read.get(HostState.REDUCED_MOTION));
        ClientConfigFile.Settings saved = ClientConfigFile.parse(ClientConfigFile.write(
                read.withChoices(read.choices().with("goodboy", TEAL_SLATE))));
        assertTrue(saved.get(HostState.REDUCED_MOTION));
        assertFalse(ClientConfigFile.parse("{\"global\": null}").get(HostState.REDUCED_MOTION));
        assertFalse(ClientConfigFile.parse("{\"mods\": {}, \"reducedMotion\": \"yes\"}").get(HostState.REDUCED_MOTION));
    }

    /** A 2.0 file has neither key: the face reads 80 % and the full-screen blur stays on, the dim reads 75 %, other values untouched. */
    @Test
    void file2_0ReadsDefaultFaceOpacityAndBlur() {
        ClientConfigFile.Settings read = ClientConfigFile.parse("""
                {"global": {"family": "slate", "chroma": "teal", "variant": "dark"}, "mods": {},
                 "reducedMotion": true, "motion": "subtle", "containerTab": {"shown": false, "offsetX": 4, "offsetY": -2},
                 "itemTips": "themed", "wholeGame": true, "uiScale": 2, "hudMode": "immersive", "background": "dim"}""");
        assertEquals(80, read.get(HostState.FACE_OPACITY));
        assertTrue(read.get(HostState.FULL_SCREEN_BLUR));
        assertEquals(75, read.get(HostState.FULL_SCREEN_DIM));
        assertEquals(TEAL_SLATE, read.choices().global());
        assertTrue(read.get(HostState.REDUCED_MOTION));
        assertTrue(read.get(WholeGame.KEY));
        assertEquals(2, read.get(UiScale.KEY));
        assertEquals(4, read.get(ContainerTab.KEY).offsetX());
        assertEquals("dim", read.get(HostState.BACKGROUND));
        assertEquals(dev.dryaides.minuit.widget.HudMode.IMMERSIVE, read.get(HostState.HUD_MODE));
    }

    /**
     * The file 2.2.0's {@code write} left for a player who picked Slate Teal and touched nothing else: it wrote every
     * switch, the tab's {@code "shown": true} included.
     */
    private static final String FILE_2X_UNTOUCHED = """
            {
              "global": {
                "family": "slate",
                "chroma": "teal",
                "variant": "dark"
              },
              "mods": {},
              "reducedMotion": false,
              "containerTab": {
                "shown": true,
                "offsetX": 0,
                "offsetY": 0
              },
              "itemTips": "game",
              "wholeGame": false
            }
            """;

    /** A 2.x player who left the tab alone has no tab in 3.0. */
    @Test
    void file2xWithTheTabLeftAloneHidesIt() {
        ClientConfigFile.Settings read = ClientConfigFile.parse(FILE_2X_UNTOUCHED);
        assertFalse(read.get(ContainerTab.KEY).shown());
        assertEquals(TEAL_SLATE, read.choices().global());
    }

    /** A 2.x player who hid the tab and moved it keeps both, over a modpack that shows it. */
    @Test
    void file2xHiddenAndMovedTabStaysThePlayers() {
        ClientConfigFile.Settings player = ClientConfigFile.parse("""
                {
                  "mods": {},
                  "reducedMotion": false,
                  "containerTab": {
                    "shown": false,
                    "offsetX": 6,
                    "offsetY": 0
                  },
                  "itemTips": "game",
                  "wholeGame": false
                }
                """);
        ClientConfigFile.Settings pack = ClientConfigFile.parsePack("{\"containerTab\": {\"shown\": true}}");
        ClientConfigFile.TabPlace tab = ClientConfigFile.resolve(player, pack).get(ContainerTab.KEY);
        assertFalse(tab.shown());
        assertEquals(6, tab.offsetX());
    }

    /** The player's switch wins over the modpack's, the modpack's over the default. */
    @Test
    void packWholeGameAppliesUntilThePlayerSetsIt() {
        ClientConfigFile.Settings pack = ClientConfigFile.parsePack("{\"wholeGame\": true}");
        ClientConfigFile.Settings resolved = ClientConfigFile.resolve(ClientConfigFile.parse(FILE_2X_UNTOUCHED), pack);
        assertTrue(resolved.get(WholeGame.KEY));
        ClientConfigFile.Settings turnedOff = ClientConfigFile.parse(ClientConfigFile.write(resolved.with(WholeGame.KEY, false)));
        assertFalse(ClientConfigFile.resolve(turnedOff, pack).get(WholeGame.KEY));
    }

    /** After one change on the theme page, the file holds that switch and the player's look, not the modpack's values. */
    @Test
    void savedFileHoldsOnlyTheSwitchesThePlayerSet() {
        ClientConfigFile.Settings resolved = ClientConfigFile.resolve(ClientConfigFile.parse(FILE_2X_UNTOUCHED),
                ClientConfigFile.parsePack("{\"wholeGame\": true, \"containerTab\": {\"shown\": true}}"));
        com.google.gson.JsonObject saved = com.google.gson.JsonParser.parseString(
                ClientConfigFile.write(resolved.with(ItemTips.KEY, ItemTips.THEMED))).getAsJsonObject();
        assertEquals("themed", saved.get("itemTips").getAsString());
        assertTrue(saved.has("global"));
        assertFalse(saved.has("wholeGame"));
        assertFalse(saved.has("containerTab"));
        assertFalse(saved.has("gameToasts"));
        assertFalse(saved.has("hudMode"));
    }

    /** Each mod keeps its own accent through a save; an accent no preset has reads as none. */
    @Test
    void accentIsKeptPerModAndUnknownReadsAsNone() {
        ThemeChoices picked = new ThemeChoices(TEAL_SLATE.withAccent("violet"),
                Map.of("goodboy", new ThemeChoice("bubbly", "cream", ThemeChoice.Variant.LIGHT, "rose")));
        ThemeChoices back = ClientConfigFile.parse(ClientConfigFile.write(
                ClientConfigFile.Settings.NONE.withChoices(picked))).choices();
        assertEquals("violet", back.global().accent());
        assertEquals("rose", back.mods().get("goodboy").accent());
        assertEquals("", ClientConfigFile.parse(
                "{\"global\": {\"family\": \"slate\", \"accent\": \"pink\"}}").choices().global().accent());
    }

    /** The "dryaides" preset is gone, a config that saved it gets midnight. */
    @Test
    void aSavedDryaidesAccentReadsAsMidnight() {
        assertEquals("midnight", ClientConfigFile.parse(
                "{\"global\": {\"family\": \"soft\", \"accent\": \"dryaides\"}}").choices().global().accent());
    }

    /**
     * Glass is a mode, no longer a family, and its chromas clear and green are gone.
     * A saved glass choice reads as Vanilla in the glass mode, in the family's first chroma (blank).
     */
    @Test
    void aSavedGlassFamilyReadsAsVanillaInGlass() {
        assertEquals(new ThemeChoice("vanilla", "", ThemeChoice.Variant.GLASS), ClientConfigFile.parse(
                "{\"global\": {\"family\": \"glass\", \"chroma\": \"green\", \"variant\": \"light\"}}")
                .choices().global());
    }

    /** A file the record-based reader wrote before the keys moved beside their features loads to the same values. */
    @Test
    void fileWrittenBeforeTheKeysMovedLoadsTheSameValues() {
        ClientConfigFile.Settings read = ClientConfigFile.parse("""
                {"version": 3, "global": {"family": "bedrock", "chroma": "bedrock", "variant": "light"}, "mods": {},
                 "reducedMotion": true, "motion": "bouncy", "containerTab": {"shown": true, "offsetX": 4, "offsetY": -2},
                 "itemTips": "themed", "wholeGame": true, "hudMode": "minimal", "gameToasts": "vanilla",
                 "playerList": false, "toastLeave": "slide", "heldItemCard": true, "chatBubbles": true,
                 "peekOnDrag": false, "uiScale": -1, "faceOpacity": 40, "fullScreenBlur": false, "fullScreenDim": 60,
                 "background": "panorama"}""");
        assertEquals(new ThemeChoice("bedrock", "bedrock", ThemeChoice.Variant.LIGHT), read.choices().global());
        assertTrue(read.get(HostState.REDUCED_MOTION));
        assertEquals(dev.dryaides.minuit.MotionStyle.BOUNCY, read.get(HostState.MOTION));
        assertEquals(new ClientConfigFile.TabPlace(true, 4, -2), read.get(ContainerTab.KEY));
        assertEquals(ItemTips.THEMED, read.get(ItemTips.KEY));
        assertTrue(read.get(WholeGame.KEY));
        assertEquals(dev.dryaides.minuit.widget.HudMode.MINIMAL, read.get(HostState.HUD_MODE));
        assertEquals(GameToasts.VANILLA, read.get(GameToasts.KEY));
        assertTrue(read.isSet(ServerPlayerList.KEY));
        assertFalse(read.get(ServerPlayerList.KEY));
        assertEquals(ToastLeave.SLIDE, read.get(ToastLeave.KEY));
        assertTrue(read.get(HeldCardLines.KEY));
        assertTrue(read.get(ChatBubbles.KEY));
        assertFalse(read.get(HostState.PEEK_ON_DRAG));
        assertEquals(-1, read.get(UiScale.KEY));
        assertEquals(40, read.get(HostState.FACE_OPACITY));
        assertFalse(read.get(HostState.FULL_SCREEN_BLUR));
        assertEquals(60, read.get(HostState.FULL_SCREEN_DIM));
        assertEquals("panorama", read.get(HostState.BACKGROUND));
    }

    /** A key no code reads, written by a newer minuit or by hand, is still in the file after a save. */
    @Test
    void unknownKeySurvivesASave() {
        ClientConfigFile.Settings read = ClientConfigFile.parse("""
                {"version": 3, "mods": {}, "futureSetting": {"level": 2, "tags": ["a", "b"]}}""");
        String saved = ClientConfigFile.write(read.with(ChatBubbles.KEY, true));
        com.google.gson.JsonObject root = com.google.gson.JsonParser.parseString(saved).getAsJsonObject();
        assertEquals(com.google.gson.JsonParser.parseString("{\"level\": 2, \"tags\": [\"a\", \"b\"]}"),
                root.get("futureSetting"));
        assertTrue(ClientConfigFile.parse(saved).get(ChatBubbles.KEY));
    }

    @Test
    void areaPicksLayerPlayerOverModpackAndResetReturnsToThePack() {
        ClientConfigFile.Settings pack = ClientConfigFile.parsePack(
                "{\"wholeGame\": true, \"areaChat\": {\"family\": \"leather\"}, \"areaPlayerList\": \"off\"}");
        ClientConfigFile.Settings player = ClientConfigFile.resolve(ClientConfigFile.parse("{\"version\": 3}"), pack);
        // leather merged into Bubbly's cream chroma
        assertEquals("bubbly", player.get(GameArea.CHAT.key).choice().family());
        assertEquals("cream", player.get(GameArea.CHAT.key).choice().chroma());
        assertEquals(GameArea.Pick.OFF, player.get(GameArea.PLAYER_LIST.key));
        assertEquals(GameArea.Pick.MAIN, player.get(GameArea.MENUS.key));
        ClientConfigFile.Settings picked = ClientConfigFile.parse(ClientConfigFile.write(
                player.with(GameArea.CHAT.key, GameArea.Pick.MAIN)));
        assertEquals(GameArea.Pick.MAIN, ClientConfigFile.resolve(picked, pack).get(GameArea.CHAT.key));
        ClientConfigFile.Settings reset = ClientConfigFile.resolve(picked, pack).with(GameArea.CHAT.key, null);
        assertEquals("bubbly", reset.get(GameArea.CHAT.key).choice().family());
        assertFalse(reset.isSet(GameArea.CHAT.key));
    }
}
