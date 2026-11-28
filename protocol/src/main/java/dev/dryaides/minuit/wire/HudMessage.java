package dev.dryaides.minuit.wire;

import dev.dryaides.minuit.form.Text;
import dev.dryaides.minuit.hud.PlayerList;

import java.util.ArrayList;
import java.util.List;

/**
 * A message on {@code minuit:hud}, server to client, sent only to a client announcing {@link Caps#PLAYERLIST_1}:
 * {@code varint op}, then the op's body. {@link #decode} throws {@link WireException} on an unknown op or a broken cap.
 */
public sealed interface HudMessage {

    int SET = 0;
    int VALUES = 1;
    int CLEAR = 2;

    byte[] encode();

    static HudMessage decode(byte[] bytes) {
        if (bytes.length > Limits.HUD_BYTES) {
            throw new WireException(bytes.length + " bytes, cap " + Limits.HUD_BYTES);
        }
        ByteReader in = new ByteReader(bytes);
        int op = in.varint();
        try {
            HudMessage message = switch (op) {
                case SET -> {
                    boolean replace = in.bool();
                    List<PlayerList.Line> header = readLines(in);
                    int count = Fields.count(in, Limits.HUD_COLUMNS, "columns");
                    List<PlayerList.Column> columns = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        String id = in.str(Limits.COLUMN_ID);
                        Text.Style style = WireEnums.of(Text.Style.values(), in.u8(), "style");
                        columns.add(new PlayerList.Column(id, style, in.bool() ? Fields.readImage(in) : null));
                    }
                    yield new Set(new PlayerList(replace, header, columns, readLines(in)));
                }
                case VALUES -> {
                    int count = Fields.count(in, Limits.HUD_VALUES, "values");
                    List<PlayerList.Value> values = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        java.util.UUID player = in.uuid();
                        String column = in.str(Limits.COLUMN_ID);
                        int tag = in.u8();
                        values.add(switch (tag) {
                            case 0 -> new PlayerList.Number(player, column, in.svarint());
                            case 1 -> new PlayerList.Said(player, column, Fields.readText(in, 1));
                            default -> throw new WireException("value tag " + tag);
                        });
                    }
                    yield new Values(values);
                }
                case CLEAR -> new Clear();
                default -> throw new WireException("hud op " + op);
            };
            return Fields.end(in, message);
        } catch (IllegalArgumentException e) {
            throw new WireException(e.getMessage());
        }
    }

    /** The card; values whose column it still has stay. */
    record Set(PlayerList card) implements HudMessage {

        @Override
        public byte[] encode() {
            ByteWriter out = new ByteWriter().varint(SET).bool(card.replace());
            writeLines(out, card.header());
            out.varint(card.columns().size());
            for (PlayerList.Column column : card.columns()) {
                out.str(column.id(), Limits.COLUMN_ID).u8(column.style().wire()).bool(column.image() != null);
                if (column.image() != null) {
                    Fields.writeImage(out, column.image());
                }
            }
            writeLines(out, card.footer());
            return checked(out.toBytes());
        }
    }

    record Values(List<PlayerList.Value> values) implements HudMessage {

        public Values {
            values = List.copyOf(values);
            if (values.size() > Limits.HUD_VALUES) {
                throw new WireException(values.size() + " values, cap " + Limits.HUD_VALUES);
            }
        }

        @Override
        public byte[] encode() {
            ByteWriter out = new ByteWriter().varint(VALUES).varint(values.size());
            for (PlayerList.Value value : values) {
                out.uuid(value.player()).str(value.column(), Limits.COLUMN_ID);
                if (value instanceof PlayerList.Number number) {
                    out.u8(0).svarint(number.value());
                } else {
                    out.u8(1);
                    Fields.writeText(out, ((PlayerList.Said) value).text(), 1, true);
                }
            }
            return checked(out.toBytes());
        }
    }

    /** Forgets the card, its values and the request. */
    record Clear() implements HudMessage {

        @Override
        public byte[] encode() {
            return new ByteWriter().varint(CLEAR).toBytes();
        }
    }

    private static void writeLines(ByteWriter out, List<PlayerList.Line> lines) {
        out.varint(lines.size());
        for (PlayerList.Line line : lines) {
            out.varint(line.parts().size());
            for (PlayerList.Part part : line.parts()) {
                if (part instanceof PlayerList.Words words) {
                    out.u8(0);
                    Fields.writeText(out, words.text(), 1, true);
                } else {
                    out.u8(1);
                    Fields.writeImage(out, ((PlayerList.Icon) part).image());
                }
            }
        }
    }

    private static List<PlayerList.Line> readLines(ByteReader in) {
        int count = Fields.count(in, Limits.HUD_LINES, "lines");
        List<PlayerList.Line> lines = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int parts = Fields.count(in, Limits.LINE_PARTS, "line parts");
            List<PlayerList.Part> line = new ArrayList<>(parts);
            for (int j = 0; j < parts; j++) {
                int tag = in.u8();
                line.add(switch (tag) {
                    case 0 -> new PlayerList.Words(Fields.readText(in, 1));
                    case 1 -> new PlayerList.Icon(Fields.readImage(in));
                    default -> throw new WireException("line part tag " + tag);
                });
            }
            lines.add(new PlayerList.Line(line));
        }
        return lines;
    }

    private static byte[] checked(byte[] bytes) {
        if (bytes.length > Limits.HUD_BYTES) {
            throw new WireException(bytes.length + " bytes, cap " + Limits.HUD_BYTES);
        }
        return bytes;
    }
}
