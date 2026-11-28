package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.draw.Glyph;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.ContextMenuComponent;
import dev.dryaides.minuit.widget.SideRailComponent;
import dev.dryaides.minuit.widget.SideRailComponent.Edge;
import dev.dryaides.minuit.widget.SidebarComponent;

/** The 16 px icon set, every theme's default: the whole sheet beside the 9 px one, a tile, buttons, and the rows old and new. */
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
        stage.state("flight path", 60, 28, s -> s.paint((d, t) -> {
            d.icon(Glyph.FLIGHT_PATH, 8, 6, t.palette().text());
            d.icon(Glyph.FLIGHT_PATH_RETRO, 36, 6, t.palette().text());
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
        // MarkSize: thin rows (context menu 14, sidebar 14, rail 16) draw 9 px marks, rows of 18 and more 16 px.
        // Render at --scale 1, 2, 3 and 4: each place keeps one drawing at every scale.
        stage.state("marks by room", 400, 130, s -> {
            s.add(new SideRailComponent(new Box("thin rail panel", 22, 8, 40, 110), Edge.LEFT)
                    .action(Icon.SORT, "Sort", () -> { }).action(Icon.SETTINGS, "Settings", () -> { }));
            s.add(new SideRailComponent(new Box("roomy rail panel", 92, 8, 40, 110), Edge.LEFT).iconSize(16)
                    .action(Icon.SORT, "Sort", () -> { }).action(Icon.SETTINGS, "Settings", () -> { }));
            SidebarComponent.Item[] items = {
                    SidebarComponent.Item.of("Files").children(SidebarComponent.Item.of("Maps")),
                    SidebarComponent.Item.of("Worlds").children(SidebarComponent.Item.of("Seeds"))};
            s.add(new SidebarComponent(new Box("thin sidebar", 140, 8, 80, 56), s.panel()).groups(SidebarComponent.Group.of("Rows 14", items)));
            s.add(new SidebarComponent(new Box("roomy sidebar", 140, 66, 80, 60), s.panel()).iconSize(16)
                    .groups(SidebarComponent.Group.of("Rows 18", items)));
            ContextMenuComponent menu = s.add(new ContextMenuComponent(new Box("menu area", 0, 0, 400, 130), s.panel())
                    .items(ContextMenuComponent.Item.check("Grid", true, on -> { }),
                            ContextMenuComponent.Item.submenu("Sort", ContextMenuComponent.Item.action("Name", () -> { }))));
            menu.open(230, 10);
            ContextMenuComponent roomy = s.add(new ContextMenuComponent(new Box("roomy menu area", 0, 0, 400, 130), s.panel())
                    .iconSize(16)
                    .items(ContextMenuComponent.Item.check("Grid", true, on -> { }).icon(Icon.LIST),
                            ContextMenuComponent.Item.submenu("Sort", ContextMenuComponent.Item.action("Name", () -> { })).icon(Icon.SORT)));
            roomy.open(230, 64);
        });
        stage.state("kit icons in rows 9 set then 16 set", 296, 90, s -> {
            for (int col = 0; col < 2; col++) {
                int x = 8 + col * 144;
                boolean old = col == 0;
                SidebarComponent.Item[] items = {
                        SidebarComponent.Item.of("Settings").icon(old ? Icon.SETTINGS.glyph() : Icon.SETTINGS.glyph16()),
                        SidebarComponent.Item.of("Files").icon(old ? Icon.FOLDER.glyph() : Icon.FOLDER.glyph16()),
                        SidebarComponent.Item.of("Stone").icon(ItemView.of("minecraft:stone"))};
                s.add(new SidebarComponent(new Box("side" + col, x, 8, 136, 50), s.panel()).groups(SidebarComponent.Group.of("Rows", items)));
                s.add(new ButtonComponent(new Box("leave" + col, x, 62, 70, 20), "Leave", () -> { })
                        .icon(old ? Icon.EXIT.glyph() : Icon.EXIT.glyph16()));
            }
        });
    }
}
