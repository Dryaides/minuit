package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ListComponent;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.widget.RowCard;
import java.util.List;

/** Card rows of a list: accent, phase edge, leader ring, muted. */
public final class RowCardDemo implements Demo {
    private static final int W = 230;
    private static final int GOLD = 0xFFE8B923;
    private static final int GREEN = 0xFF4CAF50;
    private static final int BLUE = 0xFF4A90D9;

    @Override
    public void states(Stage stage) {
        stage.state("own entry accent", W, 70, s -> s.add(list(
                new RowCard("Sky Ruins").subtitle("Round 2 of 5").accent(true).badge("Lobby").trailing(0),
                new RowCard("Lava Pit").subtitle("Waiting").badge("Open"))));
        stage.state("phase edge colours", W, 70, s -> s.add(list(
                new RowCard("Sky Ruins").subtitle("Playing").tint(GREEN).badge("Live"),
                new RowCard("Lava Pit").subtitle("Voting").tint(BLUE).titleColour(BLUE).icon(IconArt.item("minecraft:diamond")).badge("Vote"))));
        stage.state("leader ring on the first head", W, 70, s -> {
            AsyncImage steve = AsyncImage.of(AvatarDemo.STEVE, 64, 64);
            s.add(list(
                    new RowCard("Sky Ruins").subtitle("3 players").heads(List.of(steve, steve, steve)).leaderRing(GOLD),
                    new RowCard("Lava Pit").subtitle("2 players").heads(List.of(steve, steve))));
        });
        stage.state("muted row", W, 70, s -> {
            AsyncImage steve = AsyncImage.of(AvatarDemo.STEVE, 64, 64);
            s.add(list(
                    new RowCard("Sky Ruins").subtitle("Playing").tint(GREEN).heads(List.of(steve)).badge("Live"),
                    new RowCard("Lava Pit").subtitle("Full").tint(BLUE).heads(List.of(steve, steve)).badge("Full").muted(true)));
        });
    }

    private static ListComponent<RowCard> list(RowCard first, RowCard second) {
        ListComponent<RowCard> list = new ListComponent<>(new Box("rows", 8, 8, W - 16, 56), 28,
                RowCard.renderer(card -> card), card -> { });
        list.setItems(List.of(first, second));
        return list;
    }
}
