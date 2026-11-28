package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.internal.GlassFrame;
import dev.dryaides.minuit.internal.ThemeChoices;
import dev.dryaides.minuit.internal.ClientConfigFile;
import dev.dryaides.minuit.internal.ThemeFiles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The resolution order: the mod's choice, else the global one, else the mod's own theme. */
class ThemesTest {

    private static final ThemeChoice GLASS = new ThemeChoice("bedrock", "bedrock", ThemeChoice.Variant.GLASS);
    private static final ThemeChoice SOFT = new ThemeChoice("soft", "sand", ThemeChoice.Variant.DARK);
    private static final ThemeChoice NOTEBOOK = new ThemeChoice("notebook", "cream", ThemeChoice.Variant.LIGHT);

    @BeforeEach
    void load() throws Exception {
        List<ThemeFiles.Entry> entries = new ArrayList<>(ThemeFiles.fromDirectory(
                Path.of("src/main/resources/assets/minuit/minuit"), "minuit"));
        entries.add(new ThemeFiles.Entry("goodboy:minuit/themes/notebook/family.json", "goodboy",
                "themes/notebook/family.json", "{\"style\": \"bubbly\", \"private\": true, \"chromas\": [\"cream\"]}"));
        Themes.load(ThemeFiles.assemble(entries, s -> { }));
        Themes.register(Themes.SLATE.as("sesame"));
        Themes.register(Themes.SLATE.as("goodboy"));
    }

    @AfterEach
    void reset() {
        Themes.choose(ThemeChoices.NONE);
        Themes.preview(null);
    }

    /** The creator's preview: the family being made dresses every mod across a resource reload, on no theme page. */
    @Test
    void aPreviewedFamilyIsWornThroughAReloadButNeverListed() throws Exception {
        ThemeFamily soft = Themes.family("minuit", "soft");
        Themes.preview(new ThemeFamily("made", null, FrameStyles.BUBBLY, soft.recommended(), soft.others()));
        Themes.choose(ThemeChoices.NONE.everyMod(new ThemeChoice("made", "sand", ThemeChoice.Variant.DARK)));
        load();
        assertSame(FrameStyles.BUBBLY, Themes.byId("sesame").frame());
        assertEquals(soft.chroma("sand").dark(), Themes.byId("sesame").palette());
        assertTrue(Themes.families("sesame").stream().noneMatch(f -> f.id().equals("made")));
        Themes.preview(null);
        assertEquals(Themes.SLATE.palette(), Themes.byId("sesame").palette());
    }

    @Test
    void anUnregisteredIdWearsTheDefaultLookUnderItsOwnId() {
        assertEquals("newmod", Themes.byId("newmod").id());
        assertEquals("othermod", Themes.byId("othermod").id());
        assertEquals(Themes.defaultTheme().palette(), Themes.byId("newmod").palette());
        assertEquals(ThemeFiles.builtIn("bedrock", ThemeChoice.Variant.LIGHT), Themes.defaultTheme().palette());
    }

    @Test
    void anEmptyOrMissingConfigWearsTheKitDefaultBedrockLight() {
        // Nothing chosen wears Bedrock, its light half
        int surface = ThemeFiles.builtIn("bedrock", ThemeChoice.Variant.LIGHT).surface();
        for (String text : new String[] {"", "{}"}) {
            Themes.choose(ClientConfigFile.parse(text).choices());
            assertEquals(surface, Themes.byId("newmod").palette().surface(), text);
            assertSame(FrameStyles.BEDROCK, Themes.byId("newmod").frame(), text);
        }
        Themes.choose(ClientConfigFile.Settings.NONE.choices());
        assertEquals(surface, Themes.byId("newmod").palette().surface());
    }

    @Test
    void noChoiceKeepsTheModsOwnTheme() {
        Themes.choose(ThemeChoices.NONE);
        assertEquals(Themes.SLATE.palette(), Themes.byId("sesame").palette());
        assertSame(FrameStyles.SLATE, Themes.byId("sesame").frame());
    }

    @Test
    void modChoiceBeatsGlobalWhichBeatsOwn() {
        Themes.choose(new ThemeChoices(GLASS, Map.of()).with("goodboy", SOFT));
        assertSame(FrameStyles.BEDROCK, FrameStyles.untitled(((GlassFrame) Themes.byId("sesame").frame()).base()));
        assertEquals(0x990B0D10, Themes.byId("sesame").palette().surface(), "the glass smoke, #0B0D10 at 0.6");
        assertSame(FrameStyles.SOFT, Themes.byId("goodboy").frame());
        assertEquals("goodboy", Themes.byId("goodboy").id());
    }

    @Test
    void everyModReplacesEachModsChoice() {
        ThemeChoices choices = ThemeChoices.NONE.with("goodboy", SOFT).with("sesame", SOFT).everyMod(GLASS);
        assertEquals(GLASS, choices.forMod("goodboy"));
        assertEquals(GLASS, choices.forMod("a mod installed later"));
    }

    /** A notebook family is Good Boy's private family: offered on its page only, and worn by its screens only. */
    @Test
    void privateFamilyStaysWithItsMod() {
        assertEquals("goodboy", Themes.family("goodboy", "notebook").owner());
        assertNull(Themes.family("sesame", "notebook"));
        assertEquals(List.of(), Themes.families("sesame").stream().filter(f -> f.id().equals("notebook")).toList());
        Themes.choose(ThemeChoices.NONE.everyMod(NOTEBOOK));
        assertSame(FrameStyles.BUBBLY, Themes.byId("goodboy").frame());
        assertSame(FrameStyles.SLATE, Themes.byId("sesame").frame());
    }

    /** An accent replaces the accent roles only, on any chroma. */
    @Test
    void anAccentRecoloursOnlyTheAccentRoles() {
        ThemeChoice plain = new ThemeChoice("soft", "minimalist", ThemeChoice.Variant.LIGHT);
        Themes.choose(new ThemeChoices(null, Map.of("goodboy", plain.withAccent("blue"))));
        Palette blue = Themes.byId("goodboy").palette();
        Themes.choose(new ThemeChoices(null, Map.of("goodboy", plain)));
        Palette bw = Themes.byId("goodboy").palette();

        assertEquals(0xFF18181B, bw.primary());
        assertEquals(0xFF2563EB, blue.primary());
        assertEquals(0xFF2563EB, blue.accent());
        // shadcn blue-600 carries white text (5.17:1)
        assertEquals(0xFFFFFFFF, blue.primaryText());
        assertEquals(bw.surface(), blue.surface());
        assertEquals(bw.text(), blue.text());
        assertEquals(bw.raised(), blue.raised());
        assertEquals(bw.track(), blue.track());
    }

    /** A player asked for "#3366CC" as the button colour; a malformed code means no accent. */
    @Test
    void aHexAccentSurvivesTheConfigAndRecoloursThePrimary() {
        String saved = "{\"global\": {\"family\": \"soft\", \"chroma\": \"minimalist\", \"variant\": \"light\", \"accent\": \"#3366CC\"}, \"mods\": {}}";
        ThemeChoices read = ClientConfigFile.parse(saved).choices();
        assertEquals("#3366cc", read.global().accent());
        Themes.choose(new ThemeChoices(null, Map.of("goodboy", read.global())));
        assertEquals(0xFF3366CC, Themes.byId("goodboy").palette().primary());
        assertEquals("", new ThemeChoice("soft", "minimalist", ThemeChoice.Variant.LIGHT, "#33").accent());
        assertEquals("", new ThemeChoice("soft", "minimalist", ThemeChoice.Variant.LIGHT, "#GG66CC").accent());
    }

    /**
     * Wiki joins Bedrock. A config saved while Wiki was a family draws Bedrock's
     * shapes in the wiki colours (#F6F9FA page grey in chromas/wiki.json), and one that named no chroma keeps them.
     */
    @Test
    void aSavedWikiFamilyWearsBedrockInTheWikiChroma() {
        for (String text : new String[] {
                "{\"global\": {\"family\": \"wiki\", \"chroma\": \"wiki\", \"variant\": \"light\"}, \"mods\": {}}",
                "{\"global\": {\"family\": \"wiki\", \"variant\": \"light\"}, \"mods\": {}}"}) {
            ThemeChoices read = ClientConfigFile.parse(text).choices();
            Themes.choose(read);
            assertSame(FrameStyles.BEDROCK, FrameStyles.untitled(Themes.byId("sesame").frame()), text);
            assertEquals(0xFFF6F9FA, Themes.byId("sesame").palette().surface(), text);
            assertTrue(ClientConfigFile.write(ClientConfigFile.Settings.NONE.withChoices(read))
                    .contains("\"family\": \"bedrock\""), text);
        }
    }

    @Test
    void aPrivateFamilyCountsAsPickedOnlyForTheModThatOffersIt() {
        Themes.choose(ThemeChoices.NONE.everyMod(NOTEBOOK));
        assertEquals(NOTEBOOK, Themes.picked("goodboy").orElseThrow());
        assertTrue(Themes.picked("sesame").isEmpty());
        Themes.choose(new ThemeChoices(GLASS, Map.of()));
        assertEquals(GLASS, Themes.picked("sesame").orElseThrow());
    }

    @Test
    void aKindLayerReachesAModDrawingOutsideAComponent() {
        dev.dryaides.minuit.internal.ColorProfiles before = dev.dryaides.minuit.internal.HostState.colors();
        dev.dryaides.minuit.internal.ColorProfiles colors = dev.dryaides.minuit.internal.ColorProfiles.memory();
        dev.dryaides.minuit.internal.HostState.colors(colors);
        try {
            colors.set(dev.dryaides.minuit.internal.ColorProfiles.Scope.GLOBAL, null, true, "primary", 0xFF2050C0);
            colors.set(dev.dryaides.minuit.internal.ColorProfiles.Scope.KIND, "goodboy/button", true, "primary", 0xFF30A040);
            assertEquals(0xFF30A040, Themes.byId("goodboy", "button").palette().primary());
            assertEquals(0xFF2050C0, Themes.byId("goodboy", "slider").palette().primary());
            assertEquals(0xFF2050C0, Themes.byId("sesame", "button").palette().primary());
            assertSame(Themes.byId("goodboy", "button"), Themes.byId("goodboy", "button"));
            colors.set(dev.dryaides.minuit.internal.ColorProfiles.Scope.KIND, "goodboy/button", true, "primary", 0xFFA03030);
            assertEquals(0xFFA03030, Themes.byId("goodboy", "button").palette().primary());
        } finally {
            dev.dryaides.minuit.internal.HostState.colors(before);
        }
    }
}
