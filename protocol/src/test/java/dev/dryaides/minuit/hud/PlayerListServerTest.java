package dev.dryaides.minuit.hud;

import dev.dryaides.minuit.form.Image;
import dev.dryaides.minuit.form.Text;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** FORMS_WIRE.md, section Hud: the same call reaches a client without minuit as the game's header and objective. */
class PlayerListServerTest {

    @Test
    void aVanillaClientGetsTheHeaderWordsAndTheFirstColumnAsTheListObjective() {
        UUID frisou = UUID.fromString("0f1e2d3c-4b5a-6978-8796-a5b4c3d2e1f0");
        List<String> seen = new ArrayList<>();
        List<byte[]> sent = new ArrayList<>();
        PlayerListServer<String> lists = new PlayerListServer<>((player, bytes) -> sent.add(bytes),
                new PlayerListServer.Vanilla<>() {
                    @Override
                    public boolean hasPlayerList(String player) {
                        return false;
                    }

                    @Override
                    public void headerFooter(String player, String header, String footer) {
                        seen.add("header " + header + " | footer " + footer);
                    }

                    @Override
                    public void scores(String player, String title, Map<UUID, Integer> scores) {
                        seen.add("objective " + title + " " + scores);
                    }
                });

        lists.show("steve", PlayerList.replacing()
                .header(PlayerList.Line.of(new PlayerList.Icon(new Image.Item("minecraft:totem_of_undying")),
                        new PlayerList.Words(Text.lit("Myth SMP"))))
                .column(new PlayerList.Column("deaths", Text.Style.BAD, new Image.Item("minecraft:skeleton_skull")))
                .build());
        lists.values("steve", List.of(new PlayerList.Number(frisou, "deaths", 11)));

        assertEquals(List.of("header Myth SMP | footer ", "objective deaths {" + frisou + "=11}"), seen);
        assertTrue(sent.isEmpty());
    }
}
