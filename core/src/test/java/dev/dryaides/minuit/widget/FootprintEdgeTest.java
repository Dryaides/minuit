package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.footprint.Outcome;
import dev.dryaides.minuit.footprint.Size;
import org.junit.jupiter.api.Test;

import java.util.BitSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The in-game run: a 2x3 sword carried by its top-left cell onto (7,7) of an 8x9 grid hangs past the right edge. */
class FootprintEdgeTest {

    @Test
    void footprintCrossingTheEdgeIsBlockedAtThePointer() {
        FootprintGridComponent g = new FootprintGridComponent(new Box("g", 0, 0, 8 * 18, 9 * 18), 8, 9)
                .rules(new FootprintRules<ItemView>() {
                    @Override
                    public Size size(ItemView item) {
                        return new Size(2, 3);
                    }
                });
        g.place(ItemView.of("sword"), 0, 0, false);
        assertTrue(g.pick(0, 0));

        Outcome o = g.preview(7, 7);
        assertEquals(Outcome.Kind.BLOCKED, o.kind());
        assertEquals(7, o.col());
        assertEquals(7, o.row());
        // Footprint cells dy * 2 + dx: column 8 (dx 1) and row 9 (dy 2) lie outside.
        BitSet outside = new BitSet();
        outside.set(1);
        outside.set(3);
        outside.set(4);
        outside.set(5);
        assertEquals(outside, o.badCells());
        assertFalse(g.drop(7, 7));
        assertTrue(g.carrying());
    }
}
