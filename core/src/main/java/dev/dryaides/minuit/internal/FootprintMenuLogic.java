package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.footprint.FootprintGrid;
import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.footprint.Outcome;
import dev.dryaides.minuit.footprint.Piece;
import dev.dryaides.minuit.footprint.Size;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class FootprintMenuLogic<S> {

    public static final int TURN = 0x7f00;

    public interface Stacks<S> {
        S get(int cell);

        void set(int cell, S stack);

        S carried();

        void carried(S stack);

        boolean empty(S stack);

        int count(S stack);

        int max(S stack);

        S withCount(S stack, int count);

        boolean same(S a, S b);

        boolean turned(int cell);

        void turned(int cell, boolean on);

        boolean carriedTurned();

        void carriedTurned(boolean on);
    }

    private final int cols;
    private final int rows;
    private final FootprintRules<S> rules;
    private final Stacks<S> stacks;
    private final boolean[] blocked;
    private boolean turning = true;

    public FootprintMenuLogic(int cols, int rows, FootprintRules<S> rules, Stacks<S> stacks) {
        this.cols = cols;
        this.rows = rows;
        this.stacks = stacks;
        this.blocked = new boolean[cols * rows];
        FootprintMenuLogic<S> self = this;
        this.rules = new FootprintRules<S>() {
            @Override
            public Size size(S item) {
                return rules.size(item);
            }

            @Override
            public boolean accepts(S item) {
                return rules.accepts(item);
            }

            @Override
            public boolean turns(S item) {
                return rules.turns(item);
            }

            @Override
            public boolean stacks(S held, S placed) {
                return self.stacks.same(held, placed) && self.stacks.count(placed) < self.stacks.max(placed);
            }
        };
    }

    public int cells() {
        return this.cols * this.rows;
    }

    public FootprintMenuLogic<S> turning(boolean on) {
        this.turning = on;
        return this;
    }

    public FootprintMenuLogic<S> block(int col, int row, boolean on) {
        this.blocked[row * this.cols + col] = on;
        return this;
    }

    public FootprintGrid<S> grid() {
        return FootprintGrid.rebuild(fresh(), cell -> {
            S s = this.stacks.get(cell);
            return this.stacks.empty(s) ? null : s;
        }, turnedBits(), item -> { });
    }

    public void settle(S emptyStack, Consumer<S> overflow) {
        List<S> out = new ArrayList<>();
        List<S> old = new ArrayList<>();
        for (int i = 0; i < cells(); i++) {
            old.add(this.stacks.get(i));
        }
        FootprintGrid<S> g = FootprintGrid.rebuild(fresh(), cell -> this.stacks.empty(old.get(cell)) ? null : old.get(cell),
                turnedBits(), out::add);
        for (int i = 0; i < cells(); i++) {
            Piece<S> p = g.pieceAtAnchor(i);
            S want = p == null ? emptyStack : p.item();
            if (old.get(i) != want) {
                this.stacks.set(i, want);
            }
            this.stacks.turned(i, p != null && p.turned());
        }
        out.forEach(overflow);
    }

    public int anchorOf(int cell) {
        int o = grid().ownerAt(cell % this.cols, cell / this.cols);
        return Math.max(o, -1);
    }

    public boolean click(int cell, boolean right) {
        FootprintGrid<S> g = grid();
        S carried = this.stacks.carried();
        int col = cell % this.cols;
        int row = cell / this.cols;
        if (this.stacks.empty(carried)) {
            int a = g.ownerAt(col, row);
            if (a < 0) {
                return false;
            }
            Piece<S> p = g.pieceAtAnchor(a);
            int count = this.stacks.count(p.item());
            int take = right ? (count + 1) / 2 : count;
            this.stacks.carried(this.stacks.withCount(p.item(), take));
            this.stacks.carriedTurned(p.turned());
            if (take == count) {
                this.stacks.set(a, this.stacks.withCount(p.item(), 0));
                this.stacks.turned(a, false);
            } else {
                this.stacks.set(a, this.stacks.withCount(p.item(), count - take));
            }
            return true;
        }
        boolean turned = this.stacks.carriedTurned();
        Outcome o = g.evaluate(carried, turned, col, row);
        int held = this.stacks.count(carried);
        int give = right ? 1 : held;
        switch (o.kind()) {
            case PLACE:
                this.stacks.set(cell, this.stacks.withCount(carried, give));
                this.stacks.turned(cell, turned);
                carry(carried, held - give, turned);
                return true;
            case MERGE: {
                S target = g.pieceAtAnchor(o.other()).item();
                int have = this.stacks.count(target);
                int add = Math.min(give, this.stacks.max(target) - have);
                this.stacks.set(o.other(), this.stacks.withCount(target, have + add));
                carry(carried, held - add, turned);
                return true;
            }
            case SWAP: {
                Piece<S> other = g.pieceAtAnchor(o.other());
                this.stacks.set(o.other(), this.stacks.withCount(other.item(), 0));
                this.stacks.turned(o.other(), false);
                this.stacks.set(cell, carried);
                this.stacks.turned(cell, turned);
                this.stacks.carried(other.item());
                this.stacks.carriedTurned(other.turned());
                return true;
            }
            default:
                return false;
        }
    }

    private void carry(S stack, int left, boolean turned) {
        this.stacks.carried(this.stacks.withCount(stack, Math.max(left, 0)));
        this.stacks.carriedTurned(left > 0 && turned);
    }

    public S hotbarSwap(int cell, S hotbar) {
        FootprintGrid<S> g = grid();
        int a = g.ownerAt(cell % this.cols, cell / this.cols);
        if (a == FootprintGrid.BLOCKED) {
            return hotbar;
        }
        Piece<S> p = a >= 0 ? g.remove(a) : null;
        boolean none = this.stacks.empty(hotbar);
        if (p == null && none) {
            return hotbar;
        }
        int at = p == null ? cell : a;
        boolean turned = false;
        if (!none) {
            turned = p != null && p.turned() && this.turning && this.rules.turns(hotbar);
            if (g.evaluate(hotbar, turned, at % this.cols, at / this.cols).kind() != Outcome.Kind.PLACE) {
                return hotbar;
            }
        }
        this.stacks.set(at, none ? this.stacks.withCount(p.item(), 0) : hotbar);
        this.stacks.turned(at, turned);
        return p == null ? this.stacks.withCount(hotbar, 0) : p.item();
    }

    public S quickMoveInto(S stack) {
        FootprintGrid<S> g = grid();
        int left = this.stacks.count(stack);
        for (int i = 0; i < cells() && left > 0; i++) {
            Piece<S> p = g.pieceAtAnchor(i);
            if (p != null && this.rules.stacks(stack, p.item())) {
                int have = this.stacks.count(p.item());
                int add = Math.min(left, this.stacks.max(p.item()) - have);
                this.stacks.set(i, this.stacks.withCount(p.item(), have + add));
                left -= add;
            }
        }
        if (left > 0) {
            Piece<S> spot = g.findSpot(stack, true);
            if (spot != null) {
                int put = Math.min(left, this.stacks.max(stack));
                int at = spot.row() * this.cols + spot.col();
                this.stacks.set(at, this.stacks.withCount(stack, put));
                this.stacks.turned(at, spot.turned());
                left -= put;
            }
        }
        return this.stacks.withCount(stack, left);
    }

    public boolean clickButton(int id) {
        if (id != TURN) {
            return false;
        }
        S carried = this.stacks.carried();
        if (this.stacks.empty(carried) || !this.turning || !this.rules.turns(carried)) {
            return false;
        }
        this.stacks.carriedTurned(!this.stacks.carriedTurned());
        return true;
    }

    private FootprintGrid<S> fresh() {
        FootprintGrid<S> g = new FootprintGrid<>(this.cols, this.rows, this.rules).turning(this.turning);
        for (int i = 0; i < this.blocked.length; i++) {
            if (this.blocked[i]) {
                g.block(i % this.cols, i / this.cols, true);
            }
        }
        return g;
    }

    private long[] turnedBits() {
        java.util.BitSet b = new java.util.BitSet(cells());
        for (int i = 0; i < cells(); i++) {
            if (this.stacks.turned(i)) {
                b.set(i);
            }
        }
        return b.toLongArray();
    }
}
