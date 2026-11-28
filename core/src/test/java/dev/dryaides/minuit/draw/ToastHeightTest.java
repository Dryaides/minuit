package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.widget.ToastSpec;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Card heights worked by hand with a 6 px per character font: 3 px padding above and below, 9 px rows (the last
 * one 8 px), 3 px gap, a 13 px key cap row, 32 px at least. Text room is the width less 5 and the text's left
 * (10, 30 with an icon): 145 px, 24 characters, on a 160 px card.
 */
class ToastHeightTest {

    private ToIntFunction<String> saved;

    @BeforeEach
    void sixPixelFont() {
        this.saved = TextMeasure.font();
        TextMeasure.font(text -> 6 * text.length());
    }

    @AfterEach
    void restore() {
        TextMeasure.font(this.saved);
    }

    @Test
    void toastsWithoutAHintKeepTheClassicCard() {
        assertEquals(32, ToastSpec.of("Saved", "").cardHeight());
        assertEquals(32, ToastSpec.of("Invitation", "Steve invites you").cardHeight());
    }

    @Test
    void aShortToastWithAHintStaysInOneSlot() {
        // 3 + 8 + 3 + 13 + 3 = 30, raised to 32.
        assertEquals(32, ToastSpec.of("Round starting", "").keyHint("{R} Ready").cardHeight());
    }

    @Test
    void theCardGrowsByTheRowsItShows() {
        // "Steve invites you to Alpha" is 156 px: two body lines; 3 + 3 * 9 - 1 + 3 + 13 + 3.
        assertEquals(48, ToastSpec.of("Invitation", "Steve invites you to Alpha")
                .keyHint("{J} Accept  {K} Decline").cardHeight());
        // Four lines at 24 characters, three shown: 3 + 4 * 9 - 1 + 3 + 13 + 3.
        assertEquals(57, ToastSpec.of("Trade offer",
                "Alex offers twelve emeralds and a saddle for your enchanted diamond pickaxe")
                .keyHint("{Y} Open").cardHeight());
        // Title and number rows next to the icon: 3 + 2 * 9 - 1 + 3 + 13 + 3.
        assertEquals(39, ToastSpec.reward("Quest done", IconArt.item("minecraft:emerald"), 1250, "E")
                .keyHint("{G} Claim").cardHeight());
        // 105 px of room holds "Alex joined" (66 px) on one line.
        assertEquals(39, ToastSpec.of("Party", "Alex joined").width(120).keyHint("{P} Party").cardHeight());
    }
}
