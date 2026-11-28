package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.draw.Draw;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The keyboard cursor on a stop that does not take the keyboard, and the boxes of rows inside a scroll box, as a
 * player meets them: keys typed on the stop, clicks on what shows, nothing pressed out of sight.
 */
class PanelCursorTest {

    private static PanelComponent panel(BaseComponent... parts) {
        // not named widgets: inside the panel's body that name is the panel's own (empty) list
        return new PanelComponent(null, null, 0, 0) {
            {
                for (BaseComponent widget : parts) {
                    add(widget);
                }
            }

            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 100;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
    }

    @Test
    void aDigitTypedOnADialogueTheKeyboardIsOnPicksThatAnswer() {
        List<String> picked = new ArrayList<>();
        DialogueComponent talk = new DialogueComponent(new Box("talk", 0, 0, 200, 60)).text("Well?");
        talk.choice("Yes", () -> picked.add("yes"));
        talk.choice("No", () -> picked.add("no"));
        PanelComponent panel = panel(talk);
        assertTrue(panel.keyPressed(InputKey.TAB, false));
        assertEquals(talk, panel.cursor());
        // the dialogue does not take the keyboard, yet the digit of the second answer reaches it
        assertTrue(panel.charTyped('2'));
        assertEquals(List.of("no"), picked);
    }

    @Test
    void aRowScrolledIntoViewTakesTheClickWhereItShows() {
        int[] runs = {0};
        ScrollComponent scroll = new ScrollComponent(new Box("scroll", 0, 0, 200, 50));
        LabeledButtonRowComponent row = scroll.add(new LabeledButtonRowComponent(new Box("row", 0, 100, 150, 0), ""));
        row.add("Go", () -> runs[0]++);
        PanelComponent panel = panel(scroll);
        // content 120 px in a 50 px box: 60 down puts the row's top at 100 - 60 = 40, never drawn since
        scroll.setScroll(60);
        assertEquals(40, row.y);
        assertTrue(panel.mouseClicked(75, 45, 0));
        assertEquals(1, runs[0]);
        assertEquals(40, row.buttons().get(0).y);
    }

    @Test
    void enterOnAButtonScrolledOutOfViewBringsItBackBeforePressing() {
        int[] runs = {0};
        ScrollComponent scroll = new ScrollComponent(new Box("scroll", 0, 0, 200, 50));
        ButtonComponent top = scroll.add(new ButtonComponent(new Box("top", 0, 10, 100, 20), "Kick", () -> runs[0]++));
        scroll.add(new ButtonComponent(new Box("low", 0, 100, 100, 20), "Low", () -> { }));
        PanelComponent panel = panel(scroll);
        panel.mouseClicked(50, 20, 0);
        assertEquals(1, runs[0]);
        assertEquals(top, panel.cursor());
        // the wheel takes it out of the box: 10 - 70 = -60 to -40, above the box's top at 0
        scroll.setScroll(70);
        assertTrue(top.y + top.h <= 0);
        assertTrue(panel.keyPressed(InputKey.ENTER, false));
        assertEquals(1, runs[0]);
        assertTrue(top.y >= 0 && top.y + top.h <= 50);
        assertTrue(panel.keyPressed(InputKey.ENTER, false));
        assertEquals(2, runs[0]);
    }

    @Test
    void aDisabledRowNeitherClicksNorHidesItsReason() {
        int[] runs = {0};
        LabeledButtonRowComponent row = new LabeledButtonRowComponent(new Box("row", 0, 0, 150, 0), "");
        row.add("Go", () -> runs[0]++);
        row.disabled(true, "Needs a party");
        assertFalse(row.mouseClicked(75, 10, 0));
        assertEquals(0, runs[0]);
        assertEquals(List.of("Needs a party"), row.tooltipAt(75, 10));
    }
}
