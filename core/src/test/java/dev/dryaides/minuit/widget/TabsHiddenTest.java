package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class TabsHiddenTest {

    /** Meccha's case: a Supporter tab that hides while shown; the strip moves to a neighbour and keeps its indexes. */
    @Test
    void hidingTheShownTabSelectsTheNearestShownOneAndKeepsIndexes() {
        List<Integer> picked = new ArrayList<>();
        TabsComponent tabs = new TabsComponent(new Box("t", 0, 0, 200, 18),
                List.of("Home", "Shop", "Supporter", "Help"), 2, picked::add);

        tabs.hidden(3, true).hidden(2, true);

        assertEquals(1, tabs.index());
        assertEquals(List.of(1), picked);
        assertEquals(4, tabs.count());
        assertEquals(2, tabs.stops().size());

        tabs.select(3);
        assertEquals(1, tabs.index());

        tabs.hidden(2, false).select(2);
        assertEquals(2, tabs.index());
        assertFalse(tabs.isHidden(2));
    }
}
