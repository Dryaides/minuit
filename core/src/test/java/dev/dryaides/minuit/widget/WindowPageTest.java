package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.Slide;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.internal.HostState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WindowPageTest {

    private long now = 1000;
    private int closed;
    private int pressed;

    @AfterEach
    void restore() {
        HostState.clock(System::currentTimeMillis);
    }

    private PanelComponent page(boolean withButton) {
        return new PanelComponent(null, null, 0, 0) {
            {
                if (withButton) {
                    add(new ButtonComponent(new Box("b", 10, 10, 40, 20), "go", () -> WindowPageTest.this.pressed++));
                }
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
            public void closing() {
                WindowPageTest.this.closed++;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
    }

    /**
     * Swapping pages leaves the window where it is, runs the old page's closing() once, and a click halfway
     * through the glide lands on what is drawn under the pointer: the button is drawn shifted right by
     * 12 % of 200 px times the 0.125 of the way left at half time (ease-out cubic), so a point just right of its
     * resting edge hits it and the same point after landing does not.
     */
    @Test
    void pageSwapKeepsThePlaceAndMapsTheMouseThroughTheGlide() {
        HostState.clock(() -> this.now);
        WindowComponent window = new WindowComponent("test:page-swap", page(false), new Box("w", 30, 20, 0, 0));
        int x = window.x;
        int y = window.y;
        float scale = window.scale();

        window.page(page(true), Slide.RIGHT);
        window.tooltipAt(x + 5, y + 25);
        assertEquals(1, this.closed);
        assertEquals(x, window.x);
        assertEquals(y, window.y);
        assertEquals(scale, window.scale());

        this.now += TabsComponent.SLIDE_MS / 2;
        double mx = x + 4 + 51.5;
        double my = y + 18 + 20;
        assertTrue(window.mouseClicked(mx, my, 0));
        assertEquals(1, this.pressed);

        this.now += TabsComponent.SLIDE_MS;
        window.mouseClicked(mx, my, 0);
        assertEquals(1, this.pressed);
        assertFalse(window.collapsed());
    }

    /**
     * Meccha's "How to play" window: a window with no banner and no trailing row got Escape and
     * threw. Its page does not use Escape, so the key goes back to the panel holding the window.
     */
    @Test
    void escapeOnAPlainWindowIsLeftToThePanel() {
        WindowComponent window = new WindowComponent("test:plain", page(false), new Box("w", 30, 20, 0, 0));
        assertFalse(window.keyPressed(InputKey.ESCAPE, false));
    }
}
