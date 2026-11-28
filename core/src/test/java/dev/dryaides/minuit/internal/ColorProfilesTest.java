package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The design's scenario (CHROMA-INSPECT-DESIGN.md, lot L1): a modpack sets every mod's primary red, the player sets
 * polymorph_plus's primary blue and its buttons' green. Text on each fill follows WCAG contrast against white with
 * the kit's 2.2:1 floor: white on pure red (4.0:1) and pure blue (8.6:1), near-black on pure green (1.4:1).
 */
class ColorProfilesTest {

    private static final int RED = 0xFFFF0000;
    private static final int BLUE = 0xFF0000FF;
    private static final int GREEN = 0xFF00FF00;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int INK = 0xFF09090B;

    private static final String PACK = """
            {"version": 1, "profiles": {"Pack": {"global": {"dark": {"primary": "#FF0000"}}}}}""";
    private static final String PLAYER = """
            {"version": 1, "active": "Mine", "profiles": {"Mine": {
              "mods": {"polymorph_plus": {"dark": {"primary": "#0000FF"}},
                       "gone_mod": {"dark": {"primary": "#123456"}}},
              "kinds": {"polymorph_plus/button": {"dark": {"primary": "#00FF00"}}}}}}""";

    private static Palette dark() {
        Palette p = Themes.SLATE.palette();
        assertTrue(Accent.dark(p), "Slate teal dark is a dark palette");
        return p;
    }

    @Test
    void layersResolveGlobalThenModThenKind() {
        ColorProfiles colors = ColorProfiles.of(PLAYER, PACK);
        Palette other = colors.over(dark(), "othermod", false);
        assertEquals(RED, other.primary());
        assertEquals(WHITE, other.primaryText());

        Palette slider = colors.over(dark(), "polymorph_plus", false);
        assertEquals(BLUE, slider.primary());
        assertEquals(WHITE, slider.primaryText());
        assertNull(colors.kind(slider, "polymorph_plus", "slider"));

        Palette button = colors.kind(slider, "polymorph_plus", "button");
        assertNotNull(button);
        assertEquals(GREEN, button.primary());
        assertEquals(INK, button.primaryText());
    }

    @Test
    void lightAndDarkStayApart() {
        ColorProfiles colors = ColorProfiles.of(PLAYER, PACK);
        Palette light = Themes.VANILLA.palette();
        assertTrue(!Accent.dark(light), "Vanilla light is a light palette");
        assertSame(light, colors.over(light, "polymorph_plus", false), "dark-only entries leave a light palette as is");

        colors.set(ColorProfiles.Scope.MOD, "polymorph_plus", false, "primary", 0xFFC03030);
        assertEquals(0xFFC03030, colors.over(light, "polymorph_plus", false).primary());
        assertEquals(BLUE, colors.over(dark(), "polymorph_plus", false).primary());
    }

    @Test
    void ownLookModSkipsTheGlobalLayerOnly() {
        ColorProfiles colors = ColorProfiles.of(PLAYER, PACK);
        Palette base = dark();
        assertSame(base, colors.over(base, "othermod", true));
        assertEquals(BLUE, colors.over(base, "polymorph_plus", true).primary());
    }

    @Test
    void playerFileOverThePack() {
        ColorProfiles colors = ColorProfiles.of(null, PACK);
        assertEquals(RED, colors.over(dark(), "x", false).primary());
        colors.set(ColorProfiles.Scope.GLOBAL, null, true, "primary", BLUE);
        assertEquals(ColorProfiles.FIRST, colors.active(), "the first edit creates the Custom profile");
        assertEquals(BLUE, colors.over(dark(), "x", false).primary());
        colors.set(ColorProfiles.Scope.GLOBAL, null, true, "primary", null);
        assertEquals(RED, colors.over(dark(), "x", false).primary(), "a player reset shows the pack's colour again");
    }

    @Test
    void profileRoundTripsThroughTheFileAndTheClipboard() {
        List<String> saved = new ArrayList<>();
        ColorProfiles colors = ColorProfiles.of(PLAYER, null, saved::add);
        colors.set(ColorProfiles.Scope.KIND, "polymorph_plus/slider", true, "role:track", 0xFF336699);
        colors.save();
        assertEquals(1, saved.size());

        ColorProfiles again = ColorProfiles.of(saved.get(0), null);
        Palette mod = again.over(dark(), "polymorph_plus", false);
        assertEquals(GREEN, again.kind(mod, "polymorph_plus", "button").primary());
        assertEquals(0xFF336699, again.kind(mod, "polymorph_plus", "slider").track());
        assertEquals(0xFF123456, again.over(dark(), "gone_mod", false).primary(), "an uninstalled mod's entry is kept");

        ColorProfiles friend = ColorProfiles.memory();
        String name = friend.importText(again.export("Mine"));
        assertEquals("Mine", name);
        assertEquals(name, friend.active());
        assertEquals(GREEN, friend.kind(friend.over(dark(), "polymorph_plus", false), "polymorph_plus", "button").primary());
    }

    @Test
    void onlySixOrEightHexDigitsAreAColour() {
        assertNull(ColorProfiles.parseHex("#00A0FF1"));
        assertNull(ColorProfiles.parseHex("#E04848F"));
        assertNull(ColorProfiles.parseHex("#-0A0FF"));
        assertEquals(0xFF00A0FF, ColorProfiles.parseHex("#00A0FF"));
    }
}
