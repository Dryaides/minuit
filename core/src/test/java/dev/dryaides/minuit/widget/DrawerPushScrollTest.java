package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Themes;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Meccha's map catalog: a card grid in a 100 px scroll box, a side sheet pushing the grid. The player
 * ticks "Hide installed" while scrolled: the grid came back offset from the top of the box.
 */
class DrawerPushScrollTest {
    private static final class Blank extends Draw {
        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
        }

        @Override
        public int width(String text) {
            return 6 * text.length();
        }

        @Override
        public String cut(String text, int maxWidth) {
            return text;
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
    }

    private final ScrollComponent scroll = new ScrollComponent(new Box("maps", 0, 0, 200, 100));
    /** Three 40 px rows a gap of 4 apart per row: 12 cards make 4 rows, 172 px. */
    private final GridComponent<Integer> grid;

    DrawerPushScrollTest() {
        scroll.fit(false);
        grid = scroll.add(new GridComponent<>(new Box("grid", 0, 0, 180, 0), 3, 40, 4, 4, cards(12),
                (d, theme, item, cell, hovered, selected) -> { }, item -> { }));
        grid.minCellWidth(50);
    }

    private static List<Integer> cards(int n) {
        return Collections.nCopies(n, 1);
    }

    private static PanelComponent panel() {
        return new PanelComponent(Themes.MINIMALIST, null, 0, 0) {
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
    void hidingCardsWhileScrolledPutsTheGridBackAtTheTop() {
        scroll.setScroll(1000);
        DrawerComponent sheet = new DrawerComponent(new Box("area", 0, 0, 200, 100), SurfaceSide.RIGHT, 80)
                .modal(false).push(grid);
        sheet.open(panel());

        scroll.setScroll(0);
        grid.setItems(cards(3));
        sheet.close();
        sheet.push(null);
        scroll.draw(new Blank(), Themes.MINIMALIST, -1, -1, 0F);

        assertEquals(0, scroll.scroll());
        assertEquals(scroll.y, grid.cell(0).y());
        assertEquals(180, grid.w);
        assertEquals(40, grid.h);
    }

    @Test
    void shrinkingContentAtTheEndClampsTheScroll() {
        scroll.setScroll(1000);
        grid.setItems(cards(9));
        scroll.draw(new Blank(), Themes.MINIMALIST, -1, -1, 0F);

        int content = 3 * 44 - 4 + FrameStyle.bleedOf(Themes.MINIMALIST.frame()).bottom();
        assertEquals(content - 100, scroll.scroll());
        assertEquals(scroll.y - scroll.scroll(), grid.y);
    }
}
