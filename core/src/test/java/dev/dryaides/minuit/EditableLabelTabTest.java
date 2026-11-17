package dev.dryaides.minuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EditableLabelTabTest {

    private static EditableLabelComponent typed(String word, java.util.function.Function<String, String> onCommit) {
        EditableLabelComponent label = new EditableLabelComponent(new Box("n", 0, 0, 120, 16), "Base", onCommit);
        label.keyPressed(InputKey.ENTER, false);
        word.codePoints().forEach(label::charTyped);
        return label;
    }

    /** A player who types a name and tabs on keeps the name, as a form field would. */
    @Test
    void tabKeepsAnAcceptedName() {
        EditableLabelComponent label = typed("Farm", name -> null);
        assertFalse(label.keyPressed(InputKey.TAB, false), "Tab goes on to the next widget");
        assertEquals("Farm", label.value());
        assertFalse(label.editing());
    }

    /** A rejected name holds the keyboard on the field with its message, so the player sees why. */
    @Test
    void tabStaysOnARejectedName() {
        EditableLabelComponent label = typed("Farm", name -> "taken");
        assertTrue(label.keyPressed(InputKey.TAB, false));
        assertTrue(label.editing());
        assertEquals("Base", label.value());
    }

    /** No check given: every name is accepted, and Enter does not throw. */
    @Test
    void nullOnCommitAcceptsAll() {
        EditableLabelComponent label = typed("Farm", null);
        label.keyPressed(InputKey.ENTER, false);
        assertEquals("Farm", label.value());
    }
}
