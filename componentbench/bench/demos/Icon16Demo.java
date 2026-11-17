package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.ButtonComponent;
import dev.dryaides.minuit.Icon;
import dev.dryaides.minuit.IconArt;

/** The opt-in 16 px icon set: the whole sheet beside the 9 px one, a tile, and buttons with the big art. */
public final class Icon16Demo implements Demo {
    private static final int COLS = 12;

    @Override
    public void states(Stage stage) {
        Icon[] icons = Icon.values();
        int rows = (icons.length + COLS - 1) / COLS;
        stage.state("16 px sheet", 8 + COLS * 20, 8 + rows * 20, s -> s.paint((d, t) -> {
            for (int i = 0; i < icons.length; i++) {
                d.icon(icons[i].glyph16(), 8 + i % COLS * 20, 8 + i / COLS * 20, t.palette().text());
            }
        }));
        stage.state("9 px beside 16 px", 8 + COLS * 28, 8 + rows * 20, s -> s.paint((d, t) -> {
            for (int i = 0; i < icons.length; i++) {
                int x = 8 + i % COLS * 28;
                int y = 8 + i / COLS * 20;
                d.icon(icons[i].glyph(), x, y + 3, t.palette().textFaint());
                d.icon(icons[i].glyph16(), x + 10, y, t.palette().text());
            }
        }));
        stage.state("tiles and buttons", 200, 56, s -> {
            s.paint((d, t) -> {
                d.icon(IconArt.tile(0x3F9E4A, Icon.SETTINGS.glyph16()), 8, 8, 0xFFFFFFFF);
                d.icon(IconArt.tile(0xC0443C, Icon.TRASH.glyph16()), 34, 8, 0xFFFFFFFF);
                d.icon(IconArt.tile(0x3F6FD9, Icon.USERS.glyph16()), 60, 8, 0xFFFFFFFF);
            });
            s.add(new ButtonComponent(new Box("party", 92, 8, 100, 20), "Party", () -> { }).icon(Icon.USERS.glyph16()));
            s.add(new ButtonComponent(new Box("find", 92, 30, 100, 20), "Search", () -> { }).icon(Icon.SEARCH.glyph16()));
        });
    }
}
