package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.internal.ThemeChoices;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The per-mod switch of "Other mods": a mod kept out of minuit's theme wears its own look
 * whatever the player picked, globally or for that mod; the other mods keep the player's pick, and switching the mod
 * back on brings its saved pick back.
 */
class OwnScreensTest {

    private static final ThemeChoice SLATE_TEAL = new ThemeChoice("slate", "teal", ThemeChoice.Variant.DARK);
    private static final ThemeChoice BUBBLY_CREAM = new ThemeChoice("bubbly", "cream", ThemeChoice.Variant.LIGHT);

    @Test
    void modKeptOutWearsItsOwnLookOthersKeepThePick() {
        ClientConfigFile.Settings s = ClientConfigFile.parse("""
                {"global": {"family": "slate", "chroma": "teal", "variant": "dark"},
                 "mods": {"goodboy": {"family": "bubbly", "chroma": "cream", "variant": "light"}},
                 "ownScreenMods": ["goodboy", "Bargain"]}""");
        ThemeChoices seen = s.choices().keepingOwn(s.get(OwnScreens.KEY));
        assertNull(seen.forMod("goodboy"));
        assertNull(seen.forMod("bargain"));
        assertEquals(SLATE_TEAL, seen.forMod("vertige"));
        assertEquals(BUBBLY_CREAM, s.choices().forMod("goodboy"));
    }
}
