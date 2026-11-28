package dev.dryaides.minuit.client;

import dev.dryaides.minuit.theme.BubbleStyle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldBubblesTest {

    @AfterEach
    void quiet() {
        WorldBubbles.clearAll();
    }

    private static List<String> texts(int entity) {
        return WorldBubbles.stackOf(entity).stream().map(WorldBubbles.Said::text).toList();
    }

    /** Steve writes four lines with the default of three: the first goes, the newest sits by his head. */
    @Test
    void newLineGoesUnderAndTheOldestLeavesPastTheMax() {
        for (String line : List.of("hi", "anyone here?", "found diamonds", "come see")) {
            WorldBubbles.stack(7, line, 100, BubbleStyle.CLASSIC, 3);
        }
        assertEquals(List.of("anyone here?", "found diamonds", "come see"), texts(7));
    }

    /** The short first line runs out while the long second one still shows: only the first leaves. */
    @Test
    void eachBubbleLeavesOnItsOwn() {
        WorldBubbles.stack(7, "hi", 60, BubbleStyle.CLASSIC, 3);
        WorldBubbles.stack(7, "the quick brown fox jumps over the lazy dog", 200, BubbleStyle.CLASSIC, 3);
        WorldBubbles.drop(WorldBubbles.stackOf(7).get(0));
        assertEquals(List.of("the quick brown fox jumps over the lazy dog"), texts(7));
    }
}
