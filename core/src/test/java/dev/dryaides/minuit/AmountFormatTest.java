package dev.dryaides.minuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AmountFormatTest {

    @Test
    void shortensTheWaysIdleGamesWriteThem() {
        assertEquals("999", AmountFormat.compact(999));
        assertEquals("25K", AmountFormat.compact(25_000));
        assertEquals("5B", AmountFormat.compact(5_000_000_000L));
        assertEquals("1.2M", AmountFormat.compact(1_250_000));
        assertEquals("1.25M", AmountFormat.compact(1_250_000, 2));
        assertEquals("-3K", AmountFormat.compact(-3_000));
    }

    @Test
    void cutsInsteadOfRoundingUpToTheNextUnit() {
        assertEquals("999.9K", AmountFormat.compact(999_999));
    }

    @Test
    void longMaxStaysInTheLargestUnit() {
        assertEquals("9.2Qi", AmountFormat.compact(Long.MAX_VALUE));
    }
}
