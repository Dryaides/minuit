package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.HostState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pages, the letters coming in and picking an answer, as a player goes through a talk. The test font is 6 px a
 * letter ({@link TextMeasure#font}'s default).
 */
class DialogueComponentTest {

    private long now = 50_000L;

    @BeforeEach
    void clock() {
        HostState.clock(() -> this.now);
    }

    @AfterEach
    void realClock() {
        HostState.clock(System::currentTimeMillis);
    }

    @Test
    void wordsBreakIntoPagesOfWholeLines() {
        // 30 px holds five letters: "aa bb", "cc dd", "ee"; two lines a page.
        assertEquals(List.of(List.of("aa bb", "cc dd"), List.of("ee")), DialogueComponent.paginate("aa bb cc dd ee", 30, 2));
        assertEquals(List.of(List.of("one", "two")), DialogueComponent.paginate("one\ntwo", 30, 2));
    }

    @Test
    void enterShowsThePageThenTurnsItThenPicksAnAnswer() {
        List<String> picked = new ArrayList<>();
        // 100 px wide: 88 px of words, 14 letters a line. 50 px tall with two answers: 11 px of words, one line a page.
        DialogueComponent talk = new DialogueComponent(new Box("talk", 0, 0, 100, 50))
                .text("aaaa bbbb cccc dddd").reveal(10);
        talk.choice("Yes", () -> picked.add("yes"));
        talk.choice("No", () -> picked.add("no"));
        talk.disabled(0, true, "Not now");
        assertEquals(1, talk.linesPerPage());
        assertEquals(2, talk.pageCount());

        // 14 letters at 10 a second: still coming in after 1 s.
        this.now += 1000;
        assertTrue(talk.revealing());
        assertTrue(talk.keyPressed(InputKey.ENTER, false));
        assertFalse(talk.revealing());
        assertEquals(0, talk.page());
        assertFalse(talk.choosing());

        assertTrue(talk.keyPressed(InputKey.ENTER, false));
        assertEquals(1, talk.page());
        // "dddd" comes in again from its first letter, so no answer yet.
        assertFalse(talk.charTyped('2'));
        this.now += 400;
        assertTrue(talk.choosing());

        // The first answer is out: the digit does nothing, the arrow lands on the second, which Enter picks.
        assertFalse(talk.charTyped('1'));
        assertTrue(talk.keyPressed(InputKey.DOWN, false));
        assertEquals(1, talk.cursor());
        assertTrue(talk.keyPressed(InputKey.DOWN, false));
        assertEquals(1, talk.cursor());
        assertTrue(talk.keyPressed(InputKey.ENTER, false));
        assertEquals(List.of("no"), picked);
    }
}
