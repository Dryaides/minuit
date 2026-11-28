package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A phone's screens: two fields at the same place on two pages, back, forward and home as a browser has them. */
class PageStackComponentTest {

    private static PanelComponent panel(BaseComponent part) {
        return new PanelComponent(null, null, 0, 0) {
            {
                add(part);
            }

            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 100;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
    }

    @Test
    void onlyTheShownPageTakesKeysAndTheHistoryWalksBackAndForward() {
        PageStackComponent pages = new PageStackComponent(new Box("screen", 0, 0, 200, 100));
        TextFieldComponent name = pages.add("spawn", new TextFieldComponent(new Box("name", 10, 10, 100, 16), "", t -> { }));
        TextFieldComponent server = pages.add("settings", new TextFieldComponent(new Box("server", 10, 10, 100, 16), "", t -> { }));
        PanelComponent panel = panel(pages);

        panel.mouseClicked(20, 15, 0);
        panel.charTyped('a');
        assertEquals("a", name.text());

        pages.show("settings");
        panel.charTyped('b');
        assertEquals("a", name.text());
        assertEquals("", server.text());
        assertEquals(List.of(server), pages.stops());

        panel.mouseClicked(20, 15, 0);
        panel.charTyped('c');
        assertEquals("a", name.text());
        assertEquals("c", server.text());

        assertEquals(true, pages.back());
        assertEquals("spawn", pages.current());
        assertEquals(false, pages.canBack());
        assertEquals(true, pages.forward());
        assertEquals("settings", pages.current());

        assertEquals(true, pages.home());
        assertEquals("spawn", pages.current());
        assertEquals(false, pages.canForward());
        assertEquals(true, pages.back());
        assertEquals("settings", pages.current());
    }
}
