package dev.dryaides.minuit.footprint;

import java.util.BitSet;

/**
 * What a drop at an anchor does. {@code other} is the anchor index (row * cols + col) of the one piece
 * involved in MERGE and SWAP, else -1. {@code badCells} is set only for BLOCKED: bit dy * w + dx for each
 * cell of the footprint (as placed) that is blocked, outside the grid, or covered by a piece.
 */
public record Outcome(Kind kind, int col, int row, int other, BitSet badCells) {
    public enum Kind { PLACE, MERGE, SWAP, BLOCKED }
}
