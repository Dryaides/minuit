package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DrawerFooterTest {

    private static final class Block extends BaseComponent {
        Block(int w, int h) {
            super(0, 0, w, h);
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        }
    }

    /**
     * A 200x100 area, sheet on the right edge: the sheet ends at y 100 with no bottom inset, and the
     * drawer pads its inside by 8, so a footer stays 8 above the sheet's end whatever else is laid out.
     */
    @Test
    void footerPinsToTheSheetEndAndTheScrollEndsAboveIt() {
        PanelComponent panel = new PanelComponent(Themes.MINIMALIST, null, 0, 0) {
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
        DrawerComponent drawer = new DrawerComponent(new Box("area", 0, 0, 200, 100), SurfaceSide.RIGHT, 120);
        Block content = new Block(0, 300);
        Block footer = new Block(0, 20);
        drawer.content(content).footer(footer).action("OK", ButtonComponent.Role.PRIMARY, () -> { });
        drawer.open(panel);

        Box foot = drawer.footerBounds();
        Box view = drawer.viewBounds();
        assertNotNull(view);
        assertEquals(100 - 8, foot.bottom());
        assertTrue(view.bottom() <= foot.y(), "scroll view " + view.bottom() + " reaches into the footer at " + foot.y());
        assertTrue(foot.w() > 0, "a width of 0 fills");

        int before = drawer.scrollRange();
        content.h = 400;
        assertEquals(before + 100, drawer.scrollRange());
    }
}
