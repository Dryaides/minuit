package dev.dryaides.minuit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A shop button the player cannot afford, and a name field the server refused. */
class DisabledReasonTest {

    @Test
    void disabledButtonSaysWhyAndIgnoresClicks() {
        int[] bought = {0};
        ButtonComponent buy = new ButtonComponent(new Box("buy", 0, 0, 60, 20), "Buy", () -> bought[0]++)
                .tooltip("Buy one sword")
                .disabled(true, "Not enough gold");
        assertEquals(List.of("Not enough gold"), buy.tooltipAt(10, 10));
        assertEquals(List.of("Not enough gold"), Tips.lines(buy.tipAt(10, 10)));
        buy.mouseClicked(10, 10, 0);
        assertEquals(0, bought[0]);

        buy.disabled(false);
        buy.mouseClicked(10, 10, 0);
        assertEquals(1, bought[0]);
        assertEquals(List.of("Buy one sword"), buy.tooltipAt(10, 10));
    }

    @Test
    void invalidFieldReportsItsMessageUntilValid() {
        TextFieldComponent name = new TextFieldComponent(new Box("name", 0, 0, 100, 20), "Steve", t -> { });
        name.invalid("Name already taken");
        assertEquals(List.of("Name already taken"), Tips.lines(name.tipAt(10, 10)));
        name.invalid();
        assertNull(name.tipAt(10, 10));
    }

    /** The plain lines of a tip, the way a player reads them. */
    private static final class Tips {
        static List<String> lines(Tip tip) {
            return tip == null ? null : tip.parts().stream().map(p -> ((Tip.Text) p).text()).toList();
        }
    }
}
