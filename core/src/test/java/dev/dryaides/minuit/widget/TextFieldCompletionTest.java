package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The phone's entity field: "pi" offers "Piglin" in grey, Tab takes it; a caret moved back offers nothing. */
class TextFieldCompletionTest {

    @Test
    void tabTakesTheFirstMatchingEntityAndLeftThenRightOnlyMoves() {
        List<String> entities = List.of("Pig", "Piglin", "Pillager", "Zombie");
        TextFieldComponent f = new TextFieldComponent(new Box("entity", 0, 0, 120, 16), "", t -> { })
                .completions(() -> entities);
        f.charTyped('p');
        f.charTyped('i');
        assertEquals("g", f.completionRest());
        f.charTyped('g');
        f.charTyped('l');
        assertEquals("in", f.completionRest());
        assertEquals(true, f.keyPressed(InputKey.TAB, false));
        assertEquals("Piglin", f.text());
        assertEquals("", f.completionRest());

        f.setText("Zo");
        f.keyPressed(InputKey.LEFT, false);
        assertEquals("", f.completionRest());
        f.keyPressed(InputKey.RIGHT, false);
        assertEquals("Zo", f.text());
        f.keyPressed(InputKey.RIGHT, false);
        assertEquals("Zombie", f.text());
    }
}
