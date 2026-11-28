package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.footprint.Size;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Oracle: the Savaru reference picture, 8 columns by 9 rows, axe 1x2 at (0,0), pickaxe 1x2 at (1,0), sword 2x3 at
 * (2,0) (columns 2-3, rows 0-2). Stacks follow vanilla counts: tools 1, arrows 64.
 */
class FootprintMenuLogicTest {

    record Stack(String id, int count) {
    }

    static final Stack EMPTY = new Stack("air", 0);
    static final Map<String, Size> SIZES = Map.of("axe", new Size(1, 2), "pickaxe", new Size(1, 2),
            "sword", new Size(2, 3), "shield", new Size(2, 2), "arrow", Size.ONE);

    final Stack[] slots = new Stack[8 * 9];
    final boolean[] turned = new boolean[8 * 9];
    Stack carried = EMPTY;
    boolean carriedTurned;
    FootprintMenuLogic<Stack> logic;

    @BeforeEach
    void savaru() {
        java.util.Arrays.fill(this.slots, EMPTY);
        this.slots[0] = new Stack("axe", 1);
        this.slots[1] = new Stack("pickaxe", 1);
        this.slots[2] = new Stack("sword", 1);
        this.logic = new FootprintMenuLogic<>(8, 9, new FootprintRules<Stack>() {
            @Override
            public Size size(Stack item) {
                return SIZES.get(item.id());
            }
        }, new FootprintMenuLogic.Stacks<Stack>() {
            public Stack get(int cell) { return slots[cell]; }
            public void set(int cell, Stack s) { slots[cell] = s; }
            public Stack carried() { return carried; }
            public void carried(Stack s) { carried = s; }
            public boolean empty(Stack s) { return s.count() <= 0; }
            public int count(Stack s) { return s.count(); }
            public int max(Stack s) { return s.id().equals("arrow") ? 64 : 1; }
            public Stack withCount(Stack s, int n) { return n <= 0 ? EMPTY : new Stack(s.id(), n); }
            public boolean same(Stack a, Stack b) { return a.id().equals(b.id()); }
            public boolean turned(int cell) { return turned[cell]; }
            public void turned(int cell, boolean on) { turned[cell] = on; }
            public boolean carriedTurned() { return carriedTurned; }
            public void carriedTurned(boolean on) { carriedTurned = on; }
        });
    }

    static int cell(int col, int row) {
        return row * 8 + col;
    }

    @Test
    void pickFromCoveredCellTakesTheAnchor() {
        assertTrue(this.logic.click(cell(3, 2), false));
        assertEquals("sword", this.carried.id());
        assertEquals(0, this.slots[cell(2, 0)].count());
        assertEquals(-1, this.logic.anchorOf(cell(3, 2)));
    }

    @Test
    void mergeLeavesRemainderOnCursor() {
        this.slots[cell(5, 0)] = new Stack("arrow", 60);
        this.carried = new Stack("arrow", 10);
        assertTrue(this.logic.click(cell(5, 0), false));
        assertEquals(64, this.slots[cell(5, 0)].count());
        assertEquals(6, this.carried.count());
    }

    @Test
    void shieldOverSwordAloneSwaps() {
        this.carried = new Stack("shield", 1);
        assertTrue(this.logic.click(cell(2, 1), false));
        assertEquals("shield", this.slots[cell(2, 1)].id());
        assertEquals(0, this.slots[cell(2, 0)].count());
        assertEquals("sword", this.carried.id());
        // Over pickaxe and sword at once: blocked, nothing moves.
        this.slots[cell(2, 1)] = EMPTY;
        this.slots[cell(2, 0)] = new Stack("sword", 1);
        this.carried = new Stack("shield", 1);
        assertFalse(this.logic.click(cell(1, 1), false));
        assertEquals("shield", this.carried.id());
    }

    @Test
    void numberKeySwapRefusedWhenItDoesNotFit() {
        Stack sword = new Stack("sword", 1);
        assertSame(sword, this.logic.hotbarSwap(cell(0, 1), sword));
        assertEquals("axe", this.slots[0].id());
        // An arrow fits where the axe was: they trade places.
        assertEquals("axe", this.logic.hotbarSwap(cell(0, 1), new Stack("arrow", 3)).id());
        assertEquals("arrow", this.slots[0].id());
    }

    @Test
    void shiftClickFillsStacksThenTheGap() {
        this.slots[cell(7, 8)] = new Stack("arrow", 60);
        Stack left = this.logic.quickMoveInto(new Stack("arrow", 10));
        assertEquals(0, left.count());
        assertEquals(64, this.slots[cell(7, 8)].count());
        assertEquals(6, this.slots[cell(4, 0)].count());
        // The next 2x3 goes to the first gap two wide, right of the arrows' cell.
        assertEquals(0, this.logic.quickMoveInto(new Stack("sword", 1)).count());
        assertEquals("sword", this.slots[cell(5, 0)].id());
    }

    @Test
    void turnFlipsOnlyAPieceThatTurns() {
        assertFalse(this.logic.clickButton(FootprintMenuLogic.TURN));
        this.carried = new Stack("sword", 1);
        assertTrue(this.logic.clickButton(FootprintMenuLogic.TURN));
        // Turned, the sword is 3 wide by 2: at (4,7) it fits the bottom rows.
        assertTrue(this.logic.click(cell(4, 7), false));
        assertTrue(this.turned[cell(4, 7)]);
        this.carried = new Stack("shield", 1);
        assertFalse(this.logic.clickButton(FootprintMenuLogic.TURN));
    }
}
