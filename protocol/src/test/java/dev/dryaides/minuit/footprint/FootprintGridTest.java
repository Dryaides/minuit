package dev.dryaides.minuit.footprint;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Oracle: the Savaru reference picture, an 8 column by 9 row grid with an axe 1x2 at (0,0), a pickaxe 1x2 at (1,0)
 * and a sword 2x3 at (2,0), so the sword covers columns 2-3 and rows 0-2. Expected cells are read off that picture.
 */
class FootprintGridTest {

    private final Map<String, Size> sizes = new HashMap<>(Map.of(
            "axe", new Size(1, 2), "pickaxe", new Size(1, 2), "sword", new Size(2, 3),
            "bow", new Size(3, 2), "shield", new Size(2, 2), "pole", new Size(1, 3), "gem", Size.ONE));

    private final FootprintRules<String> rules = new FootprintRules<>() {
        @Override public Size size(String item) { return sizes.get(item); }
    };

    private FootprintGrid<String> savaru() {
        FootprintGrid<String> g = new FootprintGrid<>(8, 9, rules);
        g.place("axe", 0, 0, false);
        g.place("pickaxe", 1, 0, false);
        g.place("sword", 2, 0, false);
        return g;
    }

    private static <T> void assertEachCellOwnedOnce(FootprintGrid<T> g) {
        int owned = 0, area = 0;
        for (int i = 0; i < g.cols() * g.rows(); i++) {
            Piece<T> p = g.pieceAtAnchor(i);
            if (p != null) area += p.w() * p.h();
        }
        for (int y = 0; y < g.rows(); y++) {
            for (int x = 0; x < g.cols(); x++) {
                int o = g.ownerAt(x, y);
                if (o < 0) continue;
                owned++;
                Piece<T> p = g.pieceAtAnchor(o);
                assertTrue(x >= p.col() && x < p.col() + p.w() && y >= p.row() && y < p.row() + p.h(),
                        "cell " + x + "," + y + " owned by a piece that does not cover it");
            }
        }
        assertEquals(area, owned, "every piece cell is owned by exactly that piece");
    }

    @Test
    void bowOnFreeCellsPlaces() {
        Outcome o = savaru().evaluate("bow", false, 5, 2);
        assertEquals(Outcome.Kind.PLACE, o.kind());
    }

    @Test
    void shieldOverPickaxeAndSwordIsBlockedWithTheOverlapsBad() {
        // Footprint cols 1-2, rows 1-2: (1,1) pickaxe, (2,1) sword, (1,2) free, (2,2) sword.
        // Bits are dy * 2 + dx: (0,0)=0, (1,0)=1, (0,1)=2 stays good, (1,1)=3.
        Outcome o = savaru().evaluate("shield", false, 1, 1);
        assertEquals(Outcome.Kind.BLOCKED, o.kind());
        BitSet expected = new BitSet();
        expected.set(0);
        expected.set(1);
        expected.set(3);
        assertEquals(expected, o.badCells());
    }

    @Test
    void shieldOverTheSwordAloneSwapsIt() {
        // Footprint cols 3-4, rows 2-3: only (3,2) is the sword's last row.
        Outcome o = savaru().evaluate("shield", false, 3, 2);
        assertEquals(Outcome.Kind.SWAP, o.kind());
        assertEquals(2, o.other(), "the sword's anchor index is row 0 * 8 + col 2");
    }

    @Test
    void findFreeTakesTheTwoWideGap() {
        // 6 columns, poles 1x3 in columns 1, 4 and 5: column 0 is one wide, columns 2-3 are the two-wide gap.
        FootprintGrid<String> g = new FootprintGrid<>(6, 3, rules);
        g.place("pole", 1, 0, false);
        g.place("pole", 4, 0, false);
        g.place("pole", 5, 0, false);
        assertEquals(2, g.findFree("sword", false));
    }

    @Test
    void rebuildAfterTheSwordGrowsMovesTheClashingPieceAndNeverDoubleOwns() {
        long[] bits = savaru().turnedBits();
        Map<Integer, String> saved = new HashMap<>();
        saved.put(0, "axe");
        saved.put(1, "pickaxe");
        saved.put(2, "sword");
        saved.put(3 * 8 + 2, "gem"); // sits right under the old sword, in the cell the 2x4 sword now covers
        sizes.put("sword", new Size(2, 4));
        List<String> lost = new ArrayList<>();
        FootprintGrid<String> g = FootprintGrid.rebuild(8, 9, rules, saved::get, bits, lost::add);

        assertEquals(new Size(2, 4), g.pieceAt(2, 0).size());
        assertEquals(2, g.ownerAt(2, 3), "the sword now owns the cell the gem was saved on");
        Piece<String> gem = null;
        for (int i = 0; i < 72; i++) if (g.pieceAtAnchor(i) != null && g.pieceAtAnchor(i).item().equals("gem")) gem = g.pieceAtAnchor(i);
        assertTrue(gem != null && !(gem.col() == 2 && gem.row() == 3), "the gem was moved to a free cell");
        assertTrue(lost.isEmpty());
        assertEachCellOwnedOnce(g);
    }

    @Test
    void rebuildOverflowsWhatCannotFit() {
        FootprintGrid<String> g = new FootprintGrid<>(2, 2, rules);
        Map<Integer, String> saved = Map.of(0, "shield", 3, "gem");
        List<String> lost = new ArrayList<>();
        FootprintGrid.rebuild(g, saved::get, new long[0], lost::add);
        assertEquals(List.of("gem"), lost);
        assertEachCellOwnedOnce(g);
    }

    @Test
    void fourQuarterTurnsBringTheGrabCellBack() {
        Size s = new Size(2, 3);
        for (int gy = 0; gy < s.h(); gy++) {
            for (int gx = 0; gx < s.w(); gx++) {
                int[] g = {gx, gy};
                Size cur = s;
                for (int k = 0; k < 4; k++) {
                    g = cur.turnGrab(g[0], g[1]);
                    cur = cur.turned();
                    assertTrue(g[0] >= 0 && g[0] < cur.w() && g[1] >= 0 && g[1] < cur.h(), "grab stays inside the piece");
                }
                assertArrayEquals(new int[] {gx, gy}, g);
            }
        }
    }
}
