package dev.dryaides.minuit;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tab list of refs/tab_list/myth_smp_custom_tab_2026-11-16.jpg, and the game's own list rules from
 * {@code PlayerTabOverlay} as read from the 26.3 client jar: latency levels, spectators last, a new column past 20 rows.
 */
class PlayerListPartTest {

    private record Drawn(String text, int x, int y) {
    }

    /** 6 px per character; keeps every string drawn with its place. */
    private static final class Recorder extends Draw {
        final List<Drawn> texts = new ArrayList<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
            this.texts.add(new Drawn(text, x, y));
        }

        @Override
        public int width(String text) {
            return 6 * text.length();
        }

        @Override
        public String cut(String text, int maxWidth) {
            return text.substring(0, Math.min(text.length(), maxWidth / 6));
        }

        @Override
        public void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH, float alpha) {
        }

        @Override
        protected void pushPose(float x, float y, float scale) {
        }

        @Override
        protected void popPose() {
        }

        @Override
        public void scissor(int x0, int y0, int x1, int y1) {
        }

        @Override
        public void endScissor() {
        }

        @Override
        public void tooltip(List<String> lines, int x, int y) {
        }

        Drawn find(String text) {
            return this.texts.stream().filter(t -> t.text().equals(text)).findFirst().orElseThrow();
        }
    }

    private static final TipInk WHITE = new TipInk() {
        @Override
        public int get(Palette.Role role) {
            return 0xFFFFFFFF;
        }

        @Override
        public boolean themed() {
            return true;
        }
    };

    private static PlayerEntry player(String name, boolean spectator) {
        return player(name, "", spectator);
    }

    private static PlayerEntry player(String name, String team, boolean spectator) {
        return new PlayerEntry(UUID.nameUUIDFromBytes(name.getBytes()), name, null, null, 40, spectator, team, 0);
    }

    private static Recorder drawn(PlayerListPart part) {
        Recorder d = new Recorder();
        int w = part.width(d);
        part.height(d);
        part.draw(d, 0, 0, w, WHITE);
        return d;
    }

    @Test
    void thePicturesRowsKeepTheirOrderWithCountsRightAligned() {
        Map<String, Integer> deaths = Map.of("Frisou", 11, "LeVraiKapy", 8, "Oxidax_", 2);
        List<PlayerEntry> online = List.of(player("Oxidax_", false), player("Frisou", false),
                player("LeVraiKapy", false));
        Recorder d = drawn(new PlayerListPart(() -> online)
                .stat(Icon.CLOSE.glyph(), 0xFF5555, p -> deaths.get(p.name())).ping());

        int frisou = d.find("Frisou").y();
        int kapy = d.find("LeVraiKapy").y();
        int oxidax = d.find("Oxidax_").y();
        assertTrue(frisou < kapy && kapy < oxidax, "rows in the picture's order");

        Drawn eleven = d.find("11");
        Drawn eight = d.find("8");
        Drawn two = d.find("2");
        int right = eleven.x() + 12;
        assertEquals(right, eight.x() + 6, "8 ends where 11 ends");
        assertEquals(right, two.x() + 6, "2 ends where 11 ends");
        assertEquals(frisou, eleven.y());
        assertEquals(oxidax, two.y());
    }

    @Test
    void latencyLevelsFollowTheGamesThresholds() {
        assertEquals(0, PlayerListPart.pingLevel(-1));
        assertEquals(5, PlayerListPart.pingLevel(0));
        assertEquals(5, PlayerListPart.pingLevel(149));
        assertEquals(4, PlayerListPart.pingLevel(150));
        assertEquals(4, PlayerListPart.pingLevel(299));
        assertEquals(3, PlayerListPart.pingLevel(300));
        assertEquals(3, PlayerListPart.pingLevel(599));
        assertEquals(2, PlayerListPart.pingLevel(600));
        assertEquals(2, PlayerListPart.pingLevel(999));
        assertEquals(1, PlayerListPart.pingLevel(1000));
    }

    @Test
    void aSpectatorSortsLast() {
        List<PlayerEntry> online = List.of(player("aaron", true), player("Zoe", false), player("bob", false));
        Recorder d = drawn(new PlayerListPart(() -> online));

        assertTrue(d.find("bob").y() < d.find("Zoe").y(), "names sort without case");
        assertTrue(d.find("Zoe").y() < d.find("aaron").y(), "the spectator comes after every other player");
    }

    @Test
    void teamsOrderBeforeNamesAndAfterSpectators() {
        List<PlayerEntry> online = List.of(player("Zed", "a", false), player("amy", "b", false),
                player("Bob", "", false), player("Al", "", true));
        Recorder d = drawn(new PlayerListPart(() -> online));

        assertTrue(d.find("Bob").y() < d.find("Zed").y(), "no team sorts before team a");
        assertTrue(d.find("Zed").y() < d.find("amy").y(), "team a before team b, whatever the names");
        assertTrue(d.find("amy").y() < d.find("Al").y(), "the spectator stays last despite having no team");
    }

    @Test
    void twentyOnePlayersOpenASecondColumn() {
        List<PlayerEntry> twenty = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            twenty.add(player(String.format("P%02d", i), false));
        }
        List<PlayerEntry> twentyOne = new ArrayList<>(twenty);
        twentyOne.add(player("P20", false));

        Recorder one = drawn(new PlayerListPart(() -> twenty));
        assertEquals(1, one.texts.stream().map(Drawn::x).distinct().count(), "20 rows fit one column");

        Recorder two = drawn(new PlayerListPart(() -> twentyOne));
        assertEquals(2, two.texts.stream().map(Drawn::x).distinct().count(), "21 players: two columns");
        assertEquals(two.find("P00").y(), two.find("P11").y(), "11 rows in the first column, the 12th starts the second");
    }
}
