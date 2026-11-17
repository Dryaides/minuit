package dev.dryaides.minuit;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Plural forms from the CLDR tables: English one/other, French 0 and 1 as one, Polish one/few/many. */
class WordsCountTest {

    private static Words lang(String code, Map<String, String> entries) {
        return (key, args) -> {
            if (key.equals("language.code")) {
                return code;
            }
            String text = entries.get(key);
            return text == null ? key : String.format(text, args);
        };
    }

    @Test
    void english() {
        Words en = lang("en_us", Map.of("rooms.one", "%s room", "rooms.other", "%s rooms", "rooms.none", "No rooms"));
        assertEquals("No rooms", en.count("rooms", 0));
        assertEquals("1 room", en.count("rooms", 1));
        assertEquals("2 rooms", en.count("rooms", 2));
    }

    @Test
    void frenchZeroIsSingular() {
        Words fr = lang("fr_fr", Map.of("rooms.one", "%s salle", "rooms.other", "%s salles"));
        assertEquals("0 salle", fr.count("rooms", 0));
        assertEquals("1 salle", fr.count("rooms", 1));
        assertEquals("2 salles", fr.count("rooms", 2));
    }

    @Test
    void polishHasThreeForms() {
        Words pl = lang("pl_pl", Map.of("rooms.one", "%s pokój", "rooms.few", "%s pokoje", "rooms.many", "%s pokoi"));
        assertEquals("0 pokoi", pl.count("rooms", 0));
        assertEquals("1 pokój", pl.count("rooms", 1));
        assertEquals("2 pokoje", pl.count("rooms", 2));
        assertEquals("5 pokoi", pl.count("rooms", 5));
        assertEquals("12 pokoi", pl.count("rooms", 12));
        assertEquals("22 pokoje", pl.count("rooms", 22));
    }

    @Test
    void missingLanguageEntryReadsAsEnglish() {
        Words bare = (key, args) -> key.equals("rooms.one") ? "one room" : key.equals("rooms.other") ? "many rooms" : key;
        assertEquals("one room", bare.count("rooms", 1));
        assertEquals("many rooms", bare.count("rooms", 2));
    }
}
