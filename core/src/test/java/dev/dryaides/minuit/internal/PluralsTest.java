package dev.dryaides.minuit.internal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Expected categories from the CLDR plural rules chart. */
class PluralsTest {

    @Test
    void portugalZeroIsOtherBrazilZeroIsOne() {
        assertEquals("other", Plurals.category("pt_pt", 0));
        assertEquals("one", Plurals.category("pt_pt", 1));
        assertEquals("one", Plurals.category("pt_br", 0));
    }

    @Test
    void romanianFewCoversHundredOneToNineteen() {
        assertEquals("one", Plurals.category("ro_ro", 1));
        assertEquals("few", Plurals.category("ro_ro", 0));
        assertEquals("few", Plurals.category("ro_ro", 101));
        assertEquals("few", Plurals.category("ro_ro", 119));
        assertEquals("other", Plurals.category("ro_ro", 20));
    }

    @Test
    void macedonianAndIcelandicOneEndsInOneButNotEleven() {
        for (String lang : new String[] {"mk_mk", "is_is"}) {
            assertEquals("one", Plurals.category(lang, 21));
            assertEquals("other", Plurals.category(lang, 11));
            assertEquals("other", Plurals.category(lang, 2));
        }
    }
}
