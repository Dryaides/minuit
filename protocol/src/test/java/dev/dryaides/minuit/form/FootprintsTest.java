package dev.dryaides.minuit.form;

import dev.dryaides.minuit.footprint.FootprintGrid;
import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.footprint.Size;
import dev.dryaides.minuit.wire.FootprintWire;
import dev.dryaides.minuit.wire.InputMessage;
import dev.dryaides.minuit.wire.ScreenMessage;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Oracles: the bytes written by hand in FORMS_WIRE.md (footprints), and the Savaru picture, 8 by 9 with an axe 1x2
 * at (0,0), a pickaxe 1x2 at (1,0) and a sword 2x3 at (2,0).
 */
class FootprintsTest {

    static final Map<String, Size> SIZES = Map.of("axe", new Size(1, 2), "pickaxe", new Size(1, 2),
            "sword", new Size(2, 3), "shield", new Size(2, 2));

    static byte[] bytes(Object... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (Object p : parts) {
            if (p instanceof String s) {
                out.writeBytes(s.getBytes(StandardCharsets.UTF_8));
            } else {
                out.write((Integer) p);
            }
        }
        return out.toByteArray();
    }

    @Test
    void piecesMatchTheDocBytes() {
        byte[] doc = bytes(0x01, 0x05, "sword", 0x02, 0x00, 0x02, 0x03, 0x00, 0x00, 0x14, "minecraft:iron_sword",
                0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x05, "Sword", 0x00);
        FootprintWire.Piece sword = new FootprintWire.Piece("sword", 2, 0, 2, 3, false,
                new Image.Item("minecraft:iron_sword"), 1, 0, 0, Text.lit("Sword"), List.of());
        assertArrayEquals(doc, FootprintWire.pieces(List.of(sword)));
        assertEquals(List.of(sword), FootprintWire.readPieces(doc));
        byte[] move = bytes(0x05, "sword", 0x00, 0x04, 0x01, 0x01, 0x00);
        FootprintWire.Move m = new FootprintWire.Move("sword", "", 4, 1, true, FootprintWire.Mode.MOVE);
        assertArrayEquals(move, FootprintWire.move(m));
        assertEquals(m, FootprintWire.readMove(move));
    }

    Footprints savaru() {
        FootprintGrid<String> g = new FootprintGrid<>(8, 9, new FootprintRules<String>() {
            @Override
            public Size size(String item) {
                return SIZES.get(item);
            }
        });
        g.place("axe", 0, 0, false);
        g.place("pickaxe", 1, 0, false);
        g.place("sword", 2, 0, false);
        return new Footprints().grid("stash", g);
    }

    static FootprintWire.Move to(String id, int col, int row) {
        return new FootprintWire.Move(id, "", col, row, false, FootprintWire.Mode.MOVE);
    }

    @Test
    void overlappingMoveIsRefusedAndNothingMoves() {
        Footprints f = savaru();
        assertEquals(Footprints.Result.BLOCKED, f.apply("stash", to("sword", 0, 0)));
        assertEquals("sword", f.grid("stash").pieceAt(3, 2).item());
        assertEquals(2, f.grid("stash").ownerAt(3, 2));
    }

    @Test
    void exchangeOnlyWhenTheOtherPieceFitsTheVacatedPlace() {
        Footprints f = savaru();
        f.grid("stash").place("shield", 5, 0, false);
        // Shield onto the sword alone: the sword 2x3 fits where the shield was (columns 5-6 are free below it).
        assertEquals(Footprints.Result.DONE, f.apply("stash", to("shield", 2, 0)));
        assertEquals("sword", f.grid("stash").pieceAt(6, 2).item());
        assertEquals("shield", f.grid("stash").pieceAt(3, 1).item());
        // Pickaxe onto the shield: the shield 2x2 back at (1,0) would cover the pickaxe's new cells.
        assertEquals(Footprints.Result.NO_ROOM_TO_EXCHANGE, f.apply("stash", to("pickaxe", 2, 0)));
        assertEquals("pickaxe", f.grid("stash").pieceAt(1, 1).item());
        assertEquals("shield", f.grid("stash").pieceAt(2, 0).item());
    }

    /**
     * Over the wire: the sword dropped on the axe and the pickaxe comes back where it was, then dropped on free
     * cells at (4,3) lands there; each answer is a patch of field 20 acking the move's seq.
     */
    @Test
    void sessionAnswersEachMoveWithTheGridAndTheAck() {
        List<byte[]> sent = new ArrayList<>();
        FormServer<String> server = new FormServer<String>((p, b) -> sent.add(b), () -> 5_000);
        Footprints f = new Footprints(id -> new FootprintWire.Piece(id, 0, 0, 1, 1, false,
                new Image.Item("minecraft:" + id), 1, 0, 0, Text.lit(id), List.of()), null);
        f.grid("stash", savaru().grid("stash"));
        Form form = Form.custom("test:stash").footprints("stash", 8, 9, f.pieces("stash")).build();
        FormSession s = server.open("p", form, f);

        server.receive("p", new InputMessage.Change(s.id(), 1, "stash", FootprintWire.move(to("sword", 0, 0))).encode());
        ScreenMessage.Patch refused = lastPatch(sent);
        assertEquals(1, refused.ack());
        assertEquals(new FootprintWire.Piece("sword", 2, 0, 2, 3, false, new Image.Item("minecraft:sword"), 1, 0, 0,
                Text.lit("sword"), List.of()), sword(refused));

        server.receive("p", new InputMessage.Change(s.id(), 2, "stash", FootprintWire.move(to("sword", 4, 3))).encode());
        ScreenMessage.Patch moved = lastPatch(sent);
        assertEquals(2, moved.ack());
        assertEquals(4, sword(moved).col());
        assertEquals(3, sword(moved).row());
    }

    /** A modified client drops the sword into the disabled grid "bank": the server keeps it in the stash. */
    @Test
    void moveIntoADisabledGridIsRefused() {
        List<byte[]> sent = new ArrayList<>();
        FormServer<String> server = new FormServer<String>((p, b) -> sent.add(b), () -> 5_000);
        Footprints f = new Footprints(id -> new FootprintWire.Piece(id, 0, 0, 1, 1, false,
                new Image.Item("minecraft:" + id), 1, 0, 0, Text.lit(id), List.of()), null);
        f.grid("stash", savaru().grid("stash"));
        f.grid("bank", new FootprintGrid<>(4, 4, new FootprintRules<String>() {
            @Override
            public Size size(String item) {
                return SIZES.get(item);
            }
        }));
        Form form = Form.custom("test:stash").footprints("stash", 8, 9, f.pieces("stash"))
                .footprints("bank", 4, 4, f.pieces("bank")).build();
        FormSession s = server.open("p", form, f);
        s.enabled("bank", false);

        FootprintWire.Move intoBank = new FootprintWire.Move("sword", "bank", 0, 0, false, FootprintWire.Mode.MOVE);
        server.receive("p", new InputMessage.Change(s.id(), 1, "stash", FootprintWire.move(intoBank)).encode());
        assertEquals(1, lastPatch(sent).ack());
        assertEquals(2, sword(lastPatch(sent)).col());
        assertEquals("sword", f.grid("stash").pieceAt(3, 2).item());
        assertEquals(null, f.grid("bank").pieceAt(0, 0));
    }

    static ScreenMessage.Patch lastPatch(List<byte[]> sent) {
        for (int i = sent.size() - 1; i >= 0; i--) {
            if (ScreenMessage.decode(sent.get(i)) instanceof ScreenMessage.Patch p
                    && p.sets().get(0).tag() == FootprintWire.PIECES) {
                return p;
            }
        }
        throw new AssertionError("no pieces patch");
    }

    static FootprintWire.Piece sword(ScreenMessage.Patch patch) {
        return FootprintWire.readPieces(patch.sets().get(0).value()).stream()
                .filter(p -> p.id().equals("sword")).findFirst().orElseThrow();
    }
}
