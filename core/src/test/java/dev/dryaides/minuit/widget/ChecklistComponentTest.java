package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Objective counters, the current row and the keys, worked by hand. */
class ChecklistComponentTest {

    @Test
    void counterTicksTheRowWhenReachedAndNeverShowsMoreThanNeeded() {
        ChecklistComponent list = new ChecklistComponent(new Box("goals", 0, 0, 200, 0), List.of("Mine", "Gather", "Hunt"));
        list.progress(0, 5, 12);
        assertEquals("5/12", list.counter(0));
        assertEquals(ChecklistComponent.State.OPEN, list.state(0));
        // 15 of 12 picked up: the quest is done and the counter stops at the goal.
        list.progress(0, 15, 12);
        assertEquals("12/12", list.counter(0));
        assertEquals(ChecklistComponent.State.DONE, list.state(0));
        // 1,500 of 64,000 written short as a storage terminal does.
        list.progress(1, 1500, 64000);
        assertEquals("1.5k/64k", list.counter(1));
        // A failed objective stays failed when its count later reaches the goal.
        list.state(2, ChecklistComponent.State.FAILED).progress(2, 3, 3);
        assertEquals(ChecklistComponent.State.FAILED, list.state(2));
    }

    @Test
    void currentRowIsTheFirstOpenOneAndItsHintAddsALine() {
        ChecklistComponent list = new ChecklistComponent(new Box("goals", 0, 40, 200, 0),
                List.of("Talk to the smith", "Find the ore", "Mine iron ore", "Bring it back"));
        list.state(0, ChecklistComponent.State.DONE).state(1, ChecklistComponent.State.FAILED);
        list.hint(2, "Below y 60").hint(3, "Back to the forge");
        assertEquals(2, list.current());
        // Four rows of 12 with three 1 px gaps, plus the 9 px hint of the current row only.
        assertEquals(4 * 12 + 3 + 9, list.h);
        // Row 2 spans 40 + 26 to 40 + 26 + 21; row 3 starts after its 1 px gap.
        assertEquals(2, list.rowAt(40 + 26 + 20));
        assertEquals(3, list.rowAt(40 + 26 + 22));
    }

    @Test
    void keysSkipADisabledRowAndEnterReportsTheRow() {
        List<Integer> clicked = new ArrayList<>();
        ChecklistComponent list = new ChecklistComponent(new Box("goals", 0, 0, 200, 0), List.of("a", "b", "c"))
                .onClick(clicked::add);
        list.disabled(1, true, "Not yet");
        list.enter(true);
        assertEquals(0, list.cursor());
        assertTrue(list.keyPressed(InputKey.DOWN, false));
        assertEquals(2, list.cursor());
        assertTrue(list.keyPressed(InputKey.ENTER, false));
        assertEquals(List.of(2), clicked);
    }
}
