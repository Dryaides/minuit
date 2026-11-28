package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.widget.Span;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeldCardLinesTest {

    private static List<Span> line(String text) {
        return List.of(Span.rgb(text, 0xAAAAAA));
    }

    /**
     * A renamed sword with four lines of lore, as 1.20.1 lists it with advanced tooltips on (F3+H): name,
     * enchantment, lore, blank, the main hand block, then durability and the id. Six lines fit: the name, the
     * block that says what the sword does, the first other line (the enchantment), and "..." for the lore and the rest.
     */
    @Test
    void longLoreIsCutBeforeTheAttributeBlock() {
        List<List<Span>> game = new ArrayList<>();
        for (String s : new String[]{"Dawnbreaker", "Sharpness V", "Forged in the first light.",
                "It never dulls.", "Its owner never sleeps.", "Nor does it.", "",
                "When in Main Hand:", " 11 Attack Damage", " 1.6 Attack Speed", "",
                "Durability: 1561 / 1561", "minecraft:diamond_sword"}) {
            game.add(line(s));
        }
        HeldCardLines.Picked p = HeldCardLines.pick(game, "minecraft:diamond_sword", 6);
        List<String> texts = new ArrayList<>();
        p.lines().forEach(l -> texts.add(HeldCardLines.plain(l)));
        assertTrue(p.cut());
        assertEquals(List.of("Dawnbreaker", "Sharpness V", "When in Main Hand:", " 11 Attack Damage",
                " 1.6 Attack Speed", "..."), texts);
    }
}
