package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.internal.HostState;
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

    private record Drawn(String text, int x, int y, int argb) {
    }

    /** 6 px per character; keeps every string drawn with its place. */
    private static final class Recorder extends Draw {
        final List<Drawn> texts = new ArrayList<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
            this.texts.add(new Drawn(text, x, y, argb));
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

    /** The game draws the list objective's integer at the column's right edge minus its width, before the ping. */
    @Test
    void listScoresEndOnOneEdgeAfterTheNames() {
        Map<String, Integer> score = Map.of("Steve", 0, "Alexandra", 125);
        List<PlayerEntry> online = List.of(player("Steve", false), player("Alexandra", false));
        Recorder d = drawn(new PlayerListPart(() -> online)
                .score(p -> List.of(Span.rgb(Integer.toString(score.get(p.name())), 0xFFFF55))).ping());

        Drawn zero = d.find("0");
        Drawn big = d.find("125");
        assertEquals(big.x() + 18, zero.x() + 6, "0 ends where 125 ends");
        assertEquals(d.find("Steve").y(), zero.y());
        assertTrue(big.x() >= d.find("Alexandra").x() + 6 * "Alexandra".length(), "scores sit after the longest name");
    }

    /**
     * A 1.20.3 fixed format whose component is gold "Lv " then green "12": the game draws the component as one string,
     * each sibling in its own colour, ending on the column's edge like a plain score.
     */
    @Test
    void aTwoColourFormatKeepsBothColoursEndToEnd() {
        List<PlayerEntry> online = List.of(player("Steve", false), player("Alex", false));
        Recorder d = drawn(new PlayerListPart(() -> online).score(p -> p.name().equals("Steve")
                ? List.of(Span.rgb("Lv ", 0xFFAA00), Span.rgb("12", 0x55FF55))
                : List.of(Span.rgb("7", 0xFFFF55))).ping());

        Drawn lv = d.find("Lv ");
        Drawn twelve = d.find("12");
        assertEquals(lv.x() + 18, twelve.x(), "12 follows Lv on the same line");
        assertTrue(lv.argb() != twelve.argb(), "gold and green stay two colours");
        assertEquals(twelve.x() + 12, d.find("7").x() + 6, "the runs end where the plain score ends");
    }

    /** PlayerTabOverlay.extractRenderState skips extractTablistScore for a spectator; a survival row with no score shows 0. */
    @Test
    void aSpectatorRowHasNoScoreCell() {
        List<PlayerEntry> online = List.of(player("Steve", false), player("Ghost", true));
        Recorder d = drawn(new PlayerListPart(() -> online).score(p -> List.of(Span.rgb("0", 0xFFFF55))));

        assertEquals(1, d.texts.stream().filter(t -> t.text().equals("0")).count(), "one score, the survival row's");
        assertEquals(d.find("Steve").y(), d.find("0").y());
    }

    /**
     * The game's text fallback: hearts 3 px apart or less, so 22 containers (score 44, 86 / 22 under 4) is text and
     * 21 (score 42, 4 px) still hearts; the text is multiplayer.player.list.hp, "%shp", of half the score.
     */
    @Test
    void fortyFourPointsTurnToTwentyTwoHp() {
        Words english = (key, args) -> key.equals("multiplayer.player.list.hp") ? String.format("%shp", args) : key;
        assertTrue(!PlayerListPart.Hearts.of(42).asText());
        PlayerListPart.Hearts h = PlayerListPart.Hearts.of(44);
        assertTrue(h.asText());
        assertEquals("22.0hp", h.text(new Recorder(), english));
    }

    /**
     * PlayerTabOverlay.HealthState: health 20 drops to 14 at tick 100, so the hearts blink until tick 120, lit when
     * (120 - tick) % 6 is 3 or more, and the six lost points stay drawn behind the score until 20 ticks have passed.
     */
    @Test
    void twentyToFourteenBlinksForASecondAndKeepsTheLostHearts() {
        PlayerListPart.HealthState s = PlayerListPart.HealthState.of(20).at(20, 50).at(14, 100);
        assertTrue(!s.blinking(100), "120 - 100 = 20, 20 % 6 = 2");
        assertTrue(s.blinking(103), "17 % 6 = 5");
        assertTrue(!s.blinking(120), "the blink is over");
        assertEquals(20, s.at(14, 120).displayed());
        assertEquals(14, s.at(14, 120).at(14, 121).displayed());
        PlayerListPart.Hearts h = PlayerListPart.Hearts.of(14, 20, true);
        assertEquals(7, h.full());
        assertEquals(10, h.slots());
    }

    /**
     * The game's gui ticks stop in a paused solo game, so a loss's 20-tick blink must too: a hit, 10 ticks, a pause of
     * 5 seconds, then 10 more ticks ends the blink, not the pause.
     */
    @Test
    void theHeartsBlinkHoldsWhileTheGameIsPaused() {
        long[] wall = {1_000};
        boolean[] paused = {false};
        java.util.function.LongSupplier clock = HostState.clock();
        try {
            HostState.clock(() -> wall[0]);
            HostState.paused(() -> paused[0]);
            PlayerListPart.GuiTicks ticks = new PlayerListPart.GuiTicks();
            long hit = ticks.now();
            PlayerListPart.HealthState s = PlayerListPart.HealthState.of(20).at(14, hit);
            wall[0] += 10 * 50;
            assertEquals(hit + 10, ticks.now());
            paused[0] = true;
            wall[0] += 5_000;
            assertEquals(hit + 10, ticks.now(), "no tick passes in pause");
            paused[0] = false;
            wall[0] += 10 * 50;
            assertEquals(hit + 20, ticks.now());
            assertTrue(!s.blinking(ticks.now()), "the blink ends 20 ticks of play after the hit");
        } finally {
            HostState.clock(clock);
            HostState.paused(() -> false);
        }
    }

    /** extractTablistHearts of the 26.3 jar: max(score, 20) / 2 containers, floor(min(86 / containers, 9)) apart. */
    @Test
    void sevenPointsOnTwentyHealthAreThreeHeartsAndAHalfOverTen() {
        PlayerListPart.Hearts h = PlayerListPart.Hearts.of(7);
        assertEquals(10, h.containers());
        assertEquals(3, h.full());
        assertTrue(h.half());
        assertEquals(8, h.step());
        assertTrue(!h.asText());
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
