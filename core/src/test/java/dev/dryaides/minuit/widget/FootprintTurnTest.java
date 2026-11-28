package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.footprint.Outcome;
import dev.dryaides.minuit.footprint.Size;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The second in-game run (G5): a 1x2 axe held by its top cell on column 0, turned, must still lie on the grid. */
class FootprintTurnTest {

    @Test
    void turnAtTheLeftEdgeKeepsThePieceInsideUnderThePointer() {
        FootprintGridComponent g = new FootprintGridComponent(new Box("g", 0, 0, 8 * 18, 9 * 18), 8, 9)
                .rules(new FootprintRules<ItemView>() {
                    @Override
                    public Size size(ItemView item) {
                        return new Size(1, 2);
                    }
                })
                .turning(true);
        g.place(ItemView.of("axe"), 0, 6, false);
        assertTrue(g.pick(0, 6));
        assertTrue(g.turnCarried());

        Outcome o = g.preview(0, 6);
        assertEquals(Outcome.Kind.PLACE, o.kind());
        assertEquals(0, o.col());
        assertEquals(6, o.row());
    }
}
