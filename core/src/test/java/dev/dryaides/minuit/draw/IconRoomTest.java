package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.widget.DropdownComponent;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.ReorderListComponent;
import dev.dryaides.minuit.widget.SideRailComponent;
import dev.dryaides.minuit.widget.SidebarComponent;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Rule: icons never set the layout. Each size below is the one minuit 2.x gave with the 9x9
 * icons; a 16x16 drawing or a 16 px item in the same place must leave it unchanged.
 */
class IconRoomTest {

    private static PanelComponent panel() {
        return new PanelComponent(Themes.MINIMALIST, null, 0, 0) {
            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 200;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
    }

    private static int sidebarRowH(IconArt art) {
        SidebarComponent sidebar = new SidebarComponent(new Box("side", 0, 0, 120, 200), panel())
                .groups(SidebarComponent.Group.of("Look", SidebarComponent.Item.of("Theme").icon(art)));
        for (int row = 0; ; row++) {
            if ("Theme".equals(sidebar.rowText(row))) {
                return sidebar.rowBox(row).h();
            }
        }
    }

    @Test
    void sidebarRowsStayFourteen() {
        assertEquals(14, sidebarRowH(Icon.SETTINGS.glyph()));
        assertEquals(14, sidebarRowH(Icon.SETTINGS.glyph16()));
        assertEquals(14, sidebarRowH(ItemView.of("minecraft:stone")));
    }

    @Test
    void sideRailTabsStaySixteen() {
        assertEquals(16, new SideRailComponent(new Box("p", 0, 0, 200, 200), SideRailComponent.Edge.LEFT)
                .action(Icon.SETTINGS.glyph(), "nine", () -> { }).side());
        assertEquals(16, new SideRailComponent(new Box("p", 0, 0, 200, 200), SideRailComponent.Edge.LEFT)
                .action(Icon.SETTINGS.glyph16(), "sixteen", () -> { }).side());
    }

    @Test
    void reorderRowsStayFourteenWhateverTheArt() {
        ReorderListComponent<String> kit = new ReorderListComponent<>(new Box("l", 0, 0, 120, 100), List.of("a"), s -> s)
                .icon(s -> Icon.FOLDER);
        ReorderListComponent<String> own = new ReorderListComponent<>(new Box("l", 0, 0, 120, 100), List.of("a"), s -> s)
                .iconArt(s -> Icon.FOLDER.glyph16());
        assertEquals(14, kit.rowBox(0).h());
        assertEquals(14, own.rowBox(0).h());
    }

    @Test
    void dropdownRowsDoNotFollowTheArt() {
        int nine = DropdownComponent.of(new Box("d", 0, 0, 90, 20), List.of("A", "B"), 0, i -> { })
                .icon(0, Icon.SETTINGS.glyph()).popupHeight();
        int sixteen = DropdownComponent.of(new Box("d", 0, 0, 90, 20), List.of("A", "B"), 0, i -> { })
                .icon(0, Icon.SETTINGS.glyph16()).popupHeight();
        int item = DropdownComponent.of(new Box("d", 0, 0, 90, 20), List.of("A", "B"), 0, i -> { })
                .icon(0, ItemView.of("minecraft:stone")).popupHeight();
        assertEquals(nine, sixteen);
        assertEquals(nine, item);
    }
}
