package dev.dryaides.minuit.wire;

import dev.dryaides.minuit.form.Image;
import dev.dryaides.minuit.form.Text;
import dev.dryaides.minuit.hud.PlayerList;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The {@code minuit:hud} messages of FORMS_WIRE.md, section Hud, bytes written by hand from the spec. */
class HudWireTest {

    private static byte[] bytes(Object... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (Object part : parts) {
            if (part instanceof String s) {
                out.writeBytes(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            } else {
                out.write((Integer) part);
            }
        }
        return out.toByteArray();
    }

    @Test
    void setMatchesTheSpecBytes() {
        byte[] wire = bytes(
                0x00,                                  // set
                0x01,                                  // replace the game's list
                0x01,                                  // one header line
                0x01,                                  // one part
                0x00, 0x00, 0x08, "Myth SMP",          // a text, a literal
                0x01,                                  // one column
                0x06, "deaths",                        // id
                0x05,                                  // bad
                0x01, 0x00, 0x18, "minecraft:skeleton_skull", // an image, an item
                0x00);                                 // no footer line

        PlayerList card = PlayerList.replacing()
                .header(PlayerList.Line.of(Text.lit("Myth SMP")))
                .column(new PlayerList.Column("deaths", Text.Style.BAD, new Image.Item("minecraft:skeleton_skull")))
                .build();

        assertArrayEquals(wire, new HudMessage.Set(card).encode());
        assertEquals(new HudMessage.Set(card), HudMessage.decode(wire));
    }

    @Test
    void valuesMatchTheSpecBytes() {
        byte[] wire = bytes(
                0x01,                                  // values
                0x01,                                  // one value
                0x0F, 0x1E, 0x2D, 0x3C, 0x4B, 0x5A, 0x69, 0x78,
                0x87, 0x96, 0xA5, 0xB4, 0xC3, 0xD2, 0xE1, 0xF0, // player
                0x06, "deaths",                        // column
                0x00, 0x16);                           // an int, svarint 11

        UUID frisou = UUID.fromString("0f1e2d3c-4b5a-6978-8796-a5b4c3d2e1f0");
        HudMessage.Values values = new HudMessage.Values(List.of(new PlayerList.Number(frisou, "deaths", 11)));

        assertArrayEquals(wire, values.encode());
        assertEquals(values, HudMessage.decode(wire));
    }

    @Test
    void nineColumnsAreRefused() {
        byte[] wire = bytes(0x00, 0x00, 0x00, 0x09);   // set, no request, no header line, 9 columns: cap 8

        assertThrows(WireException.class, () -> HudMessage.decode(wire));
    }

    @Test
    void goodGoesOutAsAccentOnTheScreenChannel() {
        Text ping = new Text.Tr("example.ping", "48 ms", List.of(), Text.Style.GOOD);

        assertArrayEquals(bytes(0x02, 0x02, 0x0C, "example.ping", 0x05, "48 ms", 0x00), Fields.text(ping));
    }
}
