package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.ItemView;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeldCardDurabilityTest {

    /** The game's lines for an iron pickaxe without advanced tooltips: no durability among them. */
    private static List<List<Span>> pickaxe() {
        List<List<Span>> game = new ArrayList<>();
        game.add(List.of(Span.rgb("Iron Pickaxe", 0xFFFFFF)));
        game.add(List.of(Span.rgb("", 0xAAAAAA)));
        game.add(List.of(Span.rgb("When in Main Hand:", 0xAAAAAA)));
        game.add(List.of(Span.rgb(" 4 Attack Damage", 0x00AA00)));
        game.add(List.of(Span.rgb(" 1.2 Attack Speed", 0x00AA00)));
        return game;
    }

    private static boolean reads(Tip tip, String text) {
        for (Tip.Part part : tip.parts()) {
            if (part instanceof Tip.Line l) {
                StringBuilder b = new StringBuilder();
                l.spans().forEach(s -> b.append(s.text() == null ? "" : s.text()));
                if (b.toString().contains(text)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** An iron pickaxe (250 uses) with 200 damage has 50 left: the card says 50 / 250; off, it says nothing. */
    @Test
    void wornPickaxeGetsItsDurabilityUnlessTheAuthorTurnsItOff() {
        ItemView item = ItemView.of("minecraft:iron_pickaxe");
        ItemLookup.Wear wear = new ItemLookup.Wear(200, 250);
        assertTrue(reads(HeldItemCard.card(null, pickaxe(), item, wear, List.of()), "50 / 250"));
        HeldItemCard.showDurability(false);
        try {
            assertFalse(reads(HeldItemCard.card(null, pickaxe(), item, wear, List.of()), "50 / 250"));
        } finally {
            HeldItemCard.showDurability(true);
        }
    }
}
