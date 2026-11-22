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
    void keepLinesSplitsAParagraphThreeAndTwoNotFourAndOne() {
        // 30 px holds one five-letter word: five lines, four a page.
        String five = "aaaaa bbbbb ccccc ddddd eeeee";
        assertEquals(List.of(List.of("aaaaa", "bbbbb", "ccccc"), List.of("ddddd", "eeeee")),
                DialogueComponent.paginate(TextMeasure.draw(), five, 30, 4, 2));
        assertEquals(List.of(List.of("aaaaa", "bbbbb", "ccccc", "ddddd"), List.of("eeeee")),
                DialogueComponent.paginate(TextMeasure.draw(), five, 30, 4, 1));
    }

    @Test
    void byDefaultAPageBreakLeavesNoLineOfAParagraphAlone() {
        // Five lines, four a page: a plain cut leaves "eeeee" alone on page 2; two lines on each side of the break.
        assertEquals(List.of(List.of("aaaaa", "bbbbb", "ccccc"), List.of("ddddd", "eeeee")),
                DialogueComponent.paginate(TextMeasure.draw(), "aaaaa bbbbb ccccc ddddd eeeee", 30, 4));
    }

    @Test
    void manualBreaksGiveExactlyTheAuthorsPages() {
        // Two pages written, with markers at both ends and two in a row. Page 1 has room for four lines, so a plain
        // cut would pull "ccccc" and "ddddd" up; no text crosses a marker and no marker makes an empty page.
        String text = "\faaaaa\nbbbbb\f\f\nccccc ddddd eeeee\n\f";
        assertEquals(List.of(List.of("aaaaa", "bbbbb"), List.of("ccccc", "ddddd", "eeeee")),
                DialogueComponent.paginate(TextMeasure.draw(), text, 30, 4));
    }

    @Test
    void aFixedPageTallerThanTheBoxScrollsAndClicksReadItBeforeTurning() {
        // The author wrote two pages; the second, nine words of four letters, takes about five lines in a box of two
        // or three: it stays one page and scrolls. A click scrolls it to the end before any next page or onContinue.
        List<String> went = new ArrayList<>();
        DialogueComponent talk = new DialogueComponent(new Box("talk", 0, 0, 100, 50)).fixedPages(true)
                .text("aaaa\fbbbb cccc dddd eeee ffff gggg hhhh iiii jjjj").onContinue(() -> went.add("on"));
        assertEquals(2, talk.pageCount());
        assertEquals(0, talk.scrollRange());
        assertTrue(talk.advance());
        assertEquals(1, talk.page());
        assertTrue(talk.scrollRange() > 0);
        assertTrue(talk.advance());
        assertTrue(went.isEmpty());
        for (int i = 0; i < 10 && went.isEmpty(); i++) {
            talk.advance();
        }
        assertEquals(List.of("on"), went);
        assertEquals(2, talk.pageCount());
    }

    @Test
    void keepLinesMovesAThreeLineParagraphWholeToTheNextPage() {
        // Page of three lines holds "one" and then two of the three lines of the second paragraph: 2 + 1, so it moves.
        assertEquals(List.of(List.of("one"), List.of("aaaaa", "bbbbb", "ccccc")),
                DialogueComponent.paginate(TextMeasure.draw(), "one\naaaaa bbbbb ccccc", 30, 3, 2));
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
        // The second page holds two words: a lone last word would take "cccc" down with it.
        DialogueComponent talk = new DialogueComponent(new Box("talk", 0, 0, 100, 50))
                .text("aaaa bbbb cccc dd d").reveal(10);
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
        // "dd d" comes in again from its first letter, so no answer yet.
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
