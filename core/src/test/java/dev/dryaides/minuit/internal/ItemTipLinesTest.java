package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.draw.RichText;
import dev.dryaides.minuit.widget.Span;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemTipLinesTest {

    /**
     * An enchanted sword with lore as the game lists it: the name in aqua (enchanted rarity, 0x55FFFF), the
     * enchantment in grey (0xAAAAAA), the lore in dark purple italic (0xAA00AA).
     */
    private static final List<List<Span>> SWORD = List.of(
            List.of(new Span("Diamond Sword", null, 0x55FFFF, 0, null, null)),
            List.of(new Span("Sharpness V", null, 0xAAAAAA, 0, null, null)),
            List.of(new Span("Forged in lava", null, 0xAA00AA, RichText.ITALIC, null, null)));

    @Test
    void styledRunsOfTheModernGameBecomeOneSpanEach() {
        ItemTipLines out = new ItemTipLines();
        out.line();
        out.run("Diamond Sword", 0x55FFFF, false, false, false, false, false);
        out.line();
        out.run("Sharpness V", 0xAAAAAA, false, false, false, false, false);
        out.line();
        out.run("Forged in lava", 0xAA00AA, false, true, false, false, false);
        assertEquals(SWORD, out.lines());
    }

    @Test
    void sectionCodedLinesOfTheOldGameBecomeTheSameSpans() {
        assertEquals(SWORD, ItemTipLines.coded(List.of("§bDiamond Sword", "§7Sharpness V",
                "§5§oForged in lava")));
    }
}
