package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.theme.Palette.Role;
import dev.dryaides.minuit.widget.PlayerEntry;
import dev.dryaides.minuit.widget.PlayerListPart;
import dev.dryaides.minuit.widget.Span;
import dev.dryaides.minuit.widget.Tip;
import dev.dryaides.minuit.widget.TipCardComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A server's player list as a tip card (refs/tab_list/myth_smp_custom_tab_2026-11-16.jpg): a title between two
 * icons, an info line with the ping, the rows with a deaths column and the game's ping sprites (read from the cached
 * game jar), a footer, corner marks.
 */
public final class PlayerListDemo implements Demo {
    private static final IconArt BONE = IconArt.item("minecraft:bone");
    private static final IconArt STAR = IconArt.item("minecraft:nether_star");

    private static PlayerEntry player(String name, int latency, boolean spectator, AsyncImage skin) {
        return new PlayerEntry(UUID.nameUUIDFromBytes(name.getBytes()), name, null, skin, latency, spectator, "", 0);
    }

    private static IconArt[] pingScale() {
        int[] rgb = {0x8A8A8A, 0xC0443C, 0xD9822B, 0xD9C23B, 0x8FBF3F, 0x3F9E4A};
        IconArt[] arts = new IconArt[rgb.length];
        for (int i = 0; i < rgb.length; i++) {
            arts[i] = IconArt.tile(rgb[i], Icon.USERS.glyph16());
        }
        return arts;
    }

    private static Tip card(List<PlayerEntry> online, Map<String, Integer> deaths, boolean customPing) {
        PlayerListPart players = new PlayerListPart(() -> online)
                .stat(BONE, 0xFF5555, p -> deaths.getOrDefault(p.name(), 0));
        if (customPing) {
            players.ping(pingScale());
        } else {
            players.ping();
        }
        return Tip.card().center()
                .line(Span.icon(STAR), Span.of(" Survival SMP ", Role.TEXT).bold(), Span.icon(STAR))
                .line(Span.of("Day 42 · " + players.count() + " online · ", Role.TEXT_SOFT), Span.rgb("48 ms", 0x55FF55))
                .rule(Tip.RuleStyle.ORNAMENT)
                .part(players)
                .rule(Tip.RuleStyle.ORNAMENT)
                .line(Span.of("5 beacons lit out of 8", Role.TEXT_SOFT))
                .build();
    }

    @Override
    public void states(Stage stage) {
        stage.state("three players, deaths and ping", 200, 110, s -> {
            List<PlayerEntry> online = List.of(player("Steve", 48, false, Mc.skin("Steve")),
                    player("Alex", 210, false, Mc.skin("Alex")), player("Kai", 640, false, Mc.skin("Kai")));
            s.add(new TipCardComponent(new Box("c", 8, 8, 0, 0), card(online, Map.of("Steve", 11, "Alex", 8, "Kai", 2), false)));
        });
        stage.state("custom ping icons", 200, 150, s -> {
            List<PlayerEntry> online = List.of(player("Steve", 40, false, Mc.skin("Steve")),
                    player("Alex", 200, false, Mc.skin("Alex")), player("Kai", 400, false, Mc.skin("Kai")),
                    player("Zuri", 700, false, Mc.skin("Zuri")), player("Noor", 1200, false, Mc.skin("Noor")),
                    player("Efe", -1, false, Mc.skin("Efe")));
            s.add(new TipCardComponent(new Box("c", 8, 8, 0, 0), card(online, Map.of("Steve", 11, "Alex", 8, "Kai", 2), true)));
        });
        stage.state("spectator last, skin loading, no ping yet", 200, 120, s -> {
            List<PlayerEntry> online = List.of(player("Zuri", 30, true, Mc.skin("Zuri")),
                    player("Noor", 1200, false, AsyncImage.pending()), player("Efe", -1, false, Mc.skin("Efe")),
                    player("Ari", 95, false, Mc.skin("Ari")));
            s.add(new TipCardComponent(new Box("c", 8, 8, 0, 0), card(online, Map.of("Ari", 3, "Noor", 14), false)));
        });
        stage.state("25 players wrap into two columns", 330, 210, s -> {
            List<PlayerEntry> online = new ArrayList<>();
            for (int i = 0; i < 25; i++) {
                String skin = Mc.PLAYERS.get(i % Mc.PLAYERS.size());
                online.add(player(skin + (i / Mc.PLAYERS.size() + 1), 40 + i * 45, false, Mc.skin(skin)));
            }
            s.add(new TipCardComponent(new Box("c", 8, 8, 0, 0), card(online, Map.of(), false)));
        });
    }
}
