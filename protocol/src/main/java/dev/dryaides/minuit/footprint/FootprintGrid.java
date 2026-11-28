package dev.dryaides.minuit.footprint;

import java.util.Arrays;
import java.util.BitSet;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/** Rectangular pieces on a grid of cells. Pure model: no Minecraft type, no drawing. */
public final class FootprintGrid<T> {
    public static final int FREE = -1;
    public static final int BLOCKED = -2;

    private final int cols;
    private final int rows;
    private final FootprintRules<T> rules;
    private final int[] owner;
    private final Piece<T>[] pieces;
    private boolean turning = true;

    @SuppressWarnings("unchecked")
    public FootprintGrid(int cols, int rows, FootprintRules<T> rules) {
        if (cols < 1 || rows < 1) throw new IllegalArgumentException("grid " + cols + "x" + rows);
        this.cols = cols;
        this.rows = rows;
        this.rules = rules;
        this.owner = new int[cols * rows];
        Arrays.fill(owner, FREE);
        this.pieces = (Piece<T>[]) new Piece[cols * rows];
    }

    public int cols() { return cols; }
    public int rows() { return rows; }

    /** Turning for the whole grid (on by default; an item still needs {@link FootprintRules#turns}). */
    public FootprintGrid<T> turning(boolean on) { turning = on; return this; }
    public boolean turning() { return turning; }

    /** Marks a cell locked or missing (L-shaped bags, padlocks). Only a free cell can be blocked. */
    public FootprintGrid<T> block(int col, int row, boolean blocked) {
        int i = idx(col, row);
        if (blocked) {
            if (owner[i] >= 0) throw new IllegalStateException("cell " + col + "," + row + " holds a piece");
            owner[i] = BLOCKED;
        } else if (owner[i] == BLOCKED) {
            owner[i] = FREE;
        }
        return this;
    }

    /** Anchor index (row * cols + col) of the piece covering the cell, {@link #FREE}, or {@link #BLOCKED}. */
    public int ownerAt(int col, int row) { return owner[idx(col, row)]; }

    public Piece<T> pieceAt(int col, int row) {
        int o = ownerAt(col, row);
        return o >= 0 ? pieces[o] : null;
    }

    public Piece<T> pieceAtAnchor(int anchor) { return pieces[anchor]; }

    /** Whether a footprint of this size (as placed) lies inside the grid on cells free or owned by ignoreAnchor. */
    public boolean fits(Size s, int col, int row, int ignoreAnchor) {
        if (col < 0 || row < 0 || col + s.w() > cols || row + s.h() > rows) return false;
        for (int y = row; y < row + s.h(); y++) {
            for (int x = col; x < col + s.w(); x++) {
                int o = owner[y * cols + x];
                if (o != FREE && o != ignoreAnchor) return false;
            }
        }
        return true;
    }

    /** What dropping {@code held} (turned or not) with its top-left at (col,row) does. */
    public Outcome evaluate(T held, boolean turned, int col, int row) {
        Size base = rules.size(held);
        Size s = turned ? base.turned() : base;
        BitSet bad = new BitSet();
        boolean refused = !rules.accepts(held) || (turned && !(turning && rules.turns(held)));
        int other = -1;
        boolean several = false;
        for (int dy = 0; dy < s.h(); dy++) {
            for (int dx = 0; dx < s.w(); dx++) {
                int x = col + dx, y = row + dy;
                int bit = dy * s.w() + dx;
                if (x < 0 || y < 0 || x >= cols || y >= rows) { bad.set(bit); refused = true; continue; }
                int o = owner[y * cols + x];
                if (o == BLOCKED) {
                    bad.set(bit);
                    refused = true;
                } else if (o >= 0) {
                    bad.set(bit);
                    if (other != -1 && o != other) several = true;
                    other = o;
                }
            }
        }
        if (refused || several) return new Outcome(Outcome.Kind.BLOCKED, col, row, -1, bad);
        if (other == -1) return new Outcome(Outcome.Kind.PLACE, col, row, -1, new BitSet());
        Outcome.Kind k = rules.stacks(held, pieces[other].item()) ? Outcome.Kind.MERGE : Outcome.Kind.SWAP;
        return new Outcome(k, col, row, other, new BitSet());
    }

    /** First free spot in reading order, unturned first, then turned when allowed; null when none. */
    public Piece<T> findSpot(T item, boolean allowTurn) {
        if (!rules.accepts(item)) return null;
        Size base = rules.size(item);
        Piece<T> p = scan(item, base, false);
        if (p == null && allowTurn && turning && rules.turns(item)) p = scan(item, base, true);
        return p;
    }

    /** Anchor index of {@link #findSpot}, -1 when none. */
    public int findFree(T item, boolean allowTurn) {
        Piece<T> p = findSpot(item, allowTurn);
        return p == null ? -1 : p.row() * cols + p.col();
    }

    private Piece<T> scan(T item, Size base, boolean turned) {
        Size s = turned ? base.turned() : base;
        for (int y = 0; y + s.h() <= rows; y++)
            for (int x = 0; x + s.w() <= cols; x++)
                if (fits(s, x, y, FREE)) return new Piece<>(item, x, y, base, turned);
        return null;
    }

    /** Places an item; throws when it is refused or does not fit. */
    public void place(T item, int col, int row, boolean turned) {
        Outcome o = evaluate(item, turned, col, row);
        if (o.kind() != Outcome.Kind.PLACE) throw new IllegalArgumentException("no room at " + col + "," + row + ": " + o.kind());
        Piece<T> p = new Piece<>(item, col, row, rules.size(item), turned);
        int a = row * cols + col;
        pieces[a] = p;
        for (int y = row; y < row + p.h(); y++)
            for (int x = col; x < col + p.w(); x++) owner[y * cols + x] = a;
    }

    /** Takes a piece off the grid by its anchor index; null when there is none. */
    public Piece<T> remove(int anchor) {
        Piece<T> p = pieces[anchor];
        if (p == null) return null;
        pieces[anchor] = null;
        for (int y = p.row(); y < p.row() + p.h(); y++)
            for (int x = p.col(); x < p.col() + p.w(); x++) owner[y * cols + x] = FREE;
        return p;
    }

    /** One bit per anchor cell (index row * cols + col), set when that piece is turned. */
    public long[] turnedBits() {
        BitSet b = new BitSet(owner.length);
        for (int i = 0; i < pieces.length; i++) if (pieces[i] != null && pieces[i].turned()) b.set(i);
        return b.toLongArray();
    }

    /**
     * Rebuilds a grid from stored items: {@code itemAtCell} gives the item at each cell index (null for none),
     * placed in reading order with its stored turn. A piece that no longer fits goes to the first free spot,
     * else to {@code overflow}. No cell ever belongs to two pieces.
     */
    public static <T> FootprintGrid<T> rebuild(int cols, int rows, FootprintRules<T> rules, IntFunction<T> itemAtCell,
                                               long[] turnedBits, Consumer<T> overflow) {
        return rebuild(new FootprintGrid<>(cols, rows, rules), itemAtCell, turnedBits, overflow);
    }

    /** As above onto a prepared grid (blocked cells set, turning chosen). */
    public static <T> FootprintGrid<T> rebuild(FootprintGrid<T> g, IntFunction<T> itemAtCell, long[] turnedBits,
                                               Consumer<T> overflow) {
        BitSet turned = BitSet.valueOf(turnedBits);
        for (int i = 0; i < g.cols * g.rows; i++) {
            T item = itemAtCell.apply(i);
            if (item == null) continue;
            int col = i % g.cols, row = i / g.cols;
            boolean t = turned.get(i);
            if (g.evaluate(item, t, col, row).kind() == Outcome.Kind.PLACE) {
                g.place(item, col, row, t);
                continue;
            }
            Piece<T> spot = g.findSpot(item, true);
            if (spot != null) g.place(item, spot.col(), spot.row(), spot.turned());
            else overflow.accept(item);
        }
        return g;
    }

    private int idx(int col, int row) {
        if (col < 0 || row < 0 || col >= cols || row >= rows) throw new IndexOutOfBoundsException(col + "," + row);
        return row * cols + col;
    }
}
