package dev.dryaides.minuit.footprint;

/** An item placed on the grid: anchor cell (top-left as placed), unturned size, and whether it is turned. */
public record Piece<T>(T item, int col, int row, Size size, boolean turned) {
    /** Width as placed. */
    public int w() { return turned ? size.h() : size.w(); }

    /** Height as placed. */
    public int h() { return turned ? size.w() : size.h(); }
}
