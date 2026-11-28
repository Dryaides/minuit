package dev.dryaides.minuit.form;

import dev.dryaides.minuit.footprint.FootprintGrid;
import dev.dryaides.minuit.footprint.Outcome;
import dev.dryaides.minuit.footprint.Piece;
import dev.dryaides.minuit.wire.FootprintWire;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The server's check of {@code footprints} moves (FORMS_WIRE.md): one {@link FootprintGrid} of piece ids per grid
 * node, every move checked with the grid rules before it is applied. A drop on one other piece is an exchange,
 * done only when that piece fits where the moved one came from; anything else leaves the grids as they were.
 * Quick moves and throws are the plugin's: {@link #apply} answers {@link Result#PASS} for them.
 *
 * <p>As a {@link FormHandler} it answers each move on a registered grid with the pieces of the grids it touched,
 * moved or as they were; the patch carries the ack, so a refused move snaps back on the client. Quick moves,
 * throws and every other input go to {@code rest}.
 */
public final class Footprints implements FormHandler {

    public enum Result { DONE, BLOCKED, NO_ROOM_TO_EXCHANGE, NO_PIECE, NO_GRID, PASS }

    private final Map<String, FootprintGrid<String>> grids = new HashMap<>();
    private final Function<String, FootprintWire.Piece> display;
    private final FormHandler rest;

    /** Only {@link #apply}: no display, nothing sent. */
    public Footprints() {
        this(null, null);
    }

    /**
     * @param display a piece id's look (image, count, rarity, colour, name, lore); its place and size are the grid's
     * @param rest    gets every input this handler does not answer
     */
    public Footprints(Function<String, FootprintWire.Piece> display, FormHandler rest) {
        this.display = display;
        this.rest = rest == null ? new FormHandler() { } : rest;
    }

    /** Registers the grid behind a node; its rules give each piece id's size. */
    public Footprints grid(String nodeId, FootprintGrid<String> grid) {
        this.grids.put(nodeId, grid);
        return this;
    }

    public FootprintGrid<String> grid(String nodeId) {
        return this.grids.get(nodeId);
    }

    /** Checks and applies a move the client sent on grid node {@code fromGrid}. */
    public Result apply(String fromGrid, FootprintWire.Move move) {
        FootprintGrid<String> source = this.grids.get(fromGrid);
        FootprintGrid<String> target = move.targetGrid().isEmpty() ? source : this.grids.get(move.targetGrid());
        if (source == null || target == null) {
            return Result.NO_GRID;
        }
        int anchor = anchorOf(source, move.pieceId());
        if (anchor < 0) {
            return Result.NO_PIECE;
        }
        if (move.mode() != FootprintWire.Mode.MOVE) {
            return Result.PASS;
        }
        Piece<String> moved = source.remove(anchor);
        Outcome o = target.evaluate(moved.item(), move.turned(), move.col(), move.row());
        if (o.kind() == Outcome.Kind.PLACE) {
            target.place(moved.item(), move.col(), move.row(), move.turned());
            return Result.DONE;
        }
        if (o.kind() != Outcome.Kind.SWAP) {
            source.place(moved.item(), moved.col(), moved.row(), moved.turned());
            return Result.BLOCKED;
        }
        Piece<String> other = target.remove(o.other());
        target.place(moved.item(), move.col(), move.row(), move.turned());
        if (source.evaluate(other.item(), other.turned(), moved.col(), moved.row()).kind() == Outcome.Kind.PLACE) {
            source.place(other.item(), moved.col(), moved.row(), other.turned());
            return Result.DONE;
        }
        target.remove(move.row() * target.cols() + move.col());
        target.place(other.item(), other.col(), other.row(), other.turned());
        source.place(moved.item(), moved.col(), moved.row(), moved.turned());
        return Result.NO_ROOM_TO_EXCHANGE;
    }

    @Override
    public void moved(FormSession session, String id, FootprintWire.Move move) {
        if (this.display == null || !this.grids.containsKey(id) || apply(id, move) == Result.PASS) {
            this.rest.moved(session, id, move);
            return;
        }
        session.pieces(id, pieces(id));
        if (this.grids.containsKey(move.targetGrid()) && !move.targetGrid().equals(id)) {
            session.pieces(move.targetGrid(), pieces(move.targetGrid()));
        }
    }

    /** A grid's pieces as the wire sends them, in anchor order. */
    public List<FootprintWire.Piece> pieces(String nodeId) {
        FootprintGrid<String> grid = this.grids.get(nodeId);
        List<FootprintWire.Piece> out = new ArrayList<>();
        for (int i = 0; i < grid.cols() * grid.rows(); i++) {
            Piece<String> p = grid.pieceAtAnchor(i);
            if (p != null) {
                FootprintWire.Piece look = this.display.apply(p.item());
                out.add(new FootprintWire.Piece(p.item(), p.col(), p.row(), p.w(), p.h(), p.turned(), look.image(),
                        look.count(), look.rarity(), look.argb(), look.name(), look.lore()));
            }
        }
        return out;
    }

    @Override
    public void changed(FormSession session, String id, Value value) {
        this.rest.changed(session, id, value);
    }

    @Override
    public void pressed(FormSession session, String id) {
        this.rest.pressed(session, id);
    }

    @Override
    public void pressed(FormSession session, String id, long confirmed) {
        this.rest.pressed(session, id, confirmed);
    }

    @Override
    public void closed(FormSession session, CloseReason why) {
        this.rest.closed(session, why);
    }

    private static int anchorOf(FootprintGrid<String> grid, String id) {
        for (int i = 0; i < grid.cols() * grid.rows(); i++) {
            Piece<String> p = grid.pieceAtAnchor(i);
            if (p != null && p.item().equals(id)) {
                return i;
            }
        }
        return -1;
    }
}
