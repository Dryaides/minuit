package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.ItemView;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Two crates opened together read as one list. */
class RewardRevealTest {

    @Test
    void mergeSumsTheSameMoneyLineAndAppendsTheRest() {
        IconArt coin = ItemView.of("minecraft:gold_nugget");
        RewardReveal first = RewardReveal.of("Gold crate").container(ItemView.of("minecraft:chest"))
                .amount(coin, "Coins", 100, "$")
                .line(ItemView.of("minecraft:diamond", 3), "3 Diamonds");
        RewardReveal second = RewardReveal.of("Iron crate")
                .amount(coin, "Coins", 250, "$")
                .amount(coin, "Coins", 5, "tokens")
                .line(ItemView.of("minecraft:emerald"), "Emerald");
        RewardReveal both = first.merge(second);

        assertEquals("Gold crate", both.title());
        assertEquals(4, both.lines().size());
        assertEquals(350L, both.lines().get(0).count().to());
        assertEquals("3 Diamonds", both.lines().get(1).label());
        // Same label, other unit: a line of its own.
        assertEquals("tokens", both.lines().get(2).count().unit());
        assertEquals("Emerald", both.lines().get(3).label());
        assertNull(both.lines().get(3).count());
    }
}
