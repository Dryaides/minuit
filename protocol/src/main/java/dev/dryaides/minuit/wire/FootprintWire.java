package dev.dryaides.minuit.wire;

import dev.dryaides.minuit.form.Image;
import dev.dryaides.minuit.form.Text;

import java.util.ArrayList;
import java.util.List;

/** The {@code footprints} node's pieces field (tag 20) and its move value, as FORMS_WIRE.md writes them. */
public final class FootprintWire {

    public static final int COLS = 16;
    public static final int ROWS = 17;
    public static final int BLOCKED = 18;
    public static final int TURNING = 19;
    public static final int PIECES = 20;
    public static final int MAX_CELLS = 1024;
    public static final int MAX_PIECES = 1024;
    public static final int MAX_SIDE = 8;
    public static final int MAX_LORE = 8;

    /** One piece as the client draws it; w and h as placed. */
    public record Piece(String id, int col, int row, int w, int h, boolean turned, Image image, long count,
                        int rarity, int argb, Text name, List<Text> lore) {
        public Piece {
            lore = List.copyOf(lore);
        }
    }

    public enum Mode { MOVE, QUICK_MOVE, THROW }

    /** A move sent back: the piece, the grid it goes to (empty for its own), its anchor and turn. */
    public record Move(String pieceId, String targetGrid, int col, int row, boolean turned, Mode mode) {
    }

    private FootprintWire() {
    }

    public static byte[] pieces(List<Piece> pieces) {
        if (pieces.size() > MAX_PIECES) {
            throw new WireException(pieces.size() + " pieces, cap " + MAX_PIECES);
        }
        ByteWriter out = new ByteWriter().varint(pieces.size());
        for (Piece p : pieces) {
            if (p.lore().size() > MAX_LORE) {
                throw new WireException(p.lore().size() + " lore lines, cap " + MAX_LORE);
            }
            out.str(p.id(), Limits.NODE_ID).varint(p.col()).varint(p.row()).varint(p.w()).varint(p.h())
                    .bool(p.turned());
            Fields.writeImage(out, p.image());
            out.varlong(p.count()).u8(p.rarity());
            out.u8(p.argb() >>> 24).u8(p.argb() >>> 16 & 0xFF).u8(p.argb() >>> 8 & 0xFF).u8(p.argb() & 0xFF);
            Fields.writeText(out, p.name(), 1);
            out.varint(p.lore().size());
            for (Text line : p.lore()) {
                Fields.writeText(out, line, 1);
            }
        }
        return out.toBytes();
    }

    public static List<Piece> readPieces(byte[] value) {
        ByteReader in = new ByteReader(value);
        int count = Fields.count(in, MAX_PIECES, "pieces");
        List<Piece> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String id = in.str(Limits.NODE_ID);
            int col = Fields.count(in, MAX_CELLS, "col");
            int row = Fields.count(in, MAX_CELLS, "row");
            int w = side(in);
            int h = side(in);
            boolean turned = in.bool();
            Image image = Fields.readImage(in);
            long n = in.varlong();
            int rarity = in.u8();
            if (rarity > 4) {
                throw new WireException("rarity " + rarity);
            }
            int argb = in.u8() << 24 | in.u8() << 16 | in.u8() << 8 | in.u8();
            Text name = Fields.readText(in, 1);
            int lines = Fields.count(in, MAX_LORE, "lore");
            List<Text> lore = new ArrayList<>(lines);
            for (int l = 0; l < lines; l++) {
                lore.add(Fields.readText(in, 1));
            }
            out.add(new Piece(id, col, row, w, h, turned, image, n, rarity, argb, name, lore));
        }
        return Fields.end(in, out);
    }

    /**
     * The fallback text: one line per piece ("Diamond Sword x1, 2x3"). A text holds at most
     * {@link Limits#TEXT_ARGS} arguments, so past seven pieces the last line counts the rest.
     */
    public static Text listed(List<Piece> pieces) {
        int shown = pieces.size() <= Limits.TEXT_ARGS ? pieces.size() : Limits.TEXT_ARGS - 1;
        List<Text> lines = new ArrayList<>(Limits.TEXT_ARGS);
        for (int i = 0; i < shown; i++) {
            Piece p = pieces.get(i);
            lines.add(Text.tr("minuit.footprint.piece", "%s x%s, %sx%s", p.name(), Text.lit(Long.toString(p.count())),
                    Text.lit(Integer.toString(p.w())), Text.lit(Integer.toString(p.h()))));
        }
        if (shown < pieces.size()) {
            lines.add(Text.tr("minuit.footprint.more", "%s more", Text.lit(Integer.toString(pieces.size() - shown))));
        }
        return new Text.Tr("", String.join("\n", java.util.Collections.nCopies(lines.size(), "%s")), lines,
                Text.Style.PLAIN);
    }

    private static int side(ByteReader in) {
        int v = in.varint();
        if (v < 1 || v > MAX_SIDE) {
            throw new WireException("piece side " + v);
        }
        return v;
    }

    public static byte[] move(Move m) {
        return new ByteWriter().str(m.pieceId(), Limits.NODE_ID).str(m.targetGrid(), Limits.NODE_ID)
                .varint(m.col()).varint(m.row()).bool(m.turned()).u8(m.mode().ordinal()).toBytes();
    }

    public static Move readMove(byte[] value) {
        ByteReader in = new ByteReader(value);
        String id = in.str(Limits.NODE_ID);
        String target = in.str(Limits.NODE_ID);
        int col = Fields.count(in, MAX_CELLS, "col");
        int row = Fields.count(in, MAX_CELLS, "row");
        boolean turned = in.bool();
        Mode mode = WireEnums.of(Mode.values(), in.u8(), "move mode");
        return Fields.end(in, new Move(id, target, col, row, turned, mode));
    }
}
