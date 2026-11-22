package dev.dryaides.minuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OverlayClickThroughTest {

    private final int[] pressed = {0};
    private PanelComponent panel;
    private DropdownComponent dropdown;

    private void screen() {
        PanelComponent[] holder = new PanelComponent[1];
        this.dropdown = new DropdownComponent(new Box("sort", 10, 10, 60, 14), "Sort", 10, 60,
                list -> holder[0].overlay = list);
        ButtonComponent button = new ButtonComponent(new Box("ok", 120, 60, 50, 14), "OK", () -> this.pressed[0]++);
        this.panel = new PanelComponent(Themes.MINIMALIST, null, 0, 0) {
            {
                add(dropdown);
                add(button);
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
        holder[0] = this.panel;
    }

    /** A dropdown is open: one click on a button elsewhere must close the list and press the button. */
    @Test
    void oneClickOnAButtonClosesTheDropdownAndPressesIt() {
        screen();
        this.panel.mouseClicked(20, 15, 0);
        assertNotNull(this.panel.overlay());

        this.panel.mouseClicked(130, 65, 0);

        assertNull(this.panel.overlay());
        assertEquals(1, this.pressed[0]);
    }

    /** A click on the opener while its list is open closes the list and does not open it again. */
    @Test
    void aClickOnTheOpenerOnlyClosesTheList() {
        screen();
        this.panel.mouseClicked(20, 15, 0);
        assertNotNull(this.panel.overlay());

        this.panel.mouseClicked(20, 15, 0);

        assertNull(this.panel.overlay());
        assertEquals(0, this.pressed[0]);
    }

    /** A popover's opener toggles it: one click on the opener while it is open closes it, and it stays closed. */
    @Test
    void aClickOnAPopoverOpenerClosesItAndItStaysClosed() {
        ButtonComponent[] opener = new ButtonComponent[1];
        PopoverComponent[] pop = new PopoverComponent[1];
        PanelComponent screen = new PanelComponent(Themes.MINIMALIST, null, 0, 0) {
            {
                opener[0] = add(new ButtonComponent(new Box("more", 10, 10, 60, 14), "More", () -> pop[0].toggle()));
                pop[0] = add(new PopoverComponent(opener[0], this).title("T").text("Body"));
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
        Draw d = quietDraw();
        screen.mouseClicked(20, 15, 0);
        assertTrue(pop[0].isOpen());
        screen.drawBase(d, 20, 15, 1F);
        screen.drawOverlay(d, 20, 15, 1F);

        screen.mouseClicked(20, 15, 0);
        screen.drawBase(d, 20, 15, 1F);
        screen.drawOverlay(d, 20, 15, 1F);

        assertFalse(pop[0].isOpen());
    }

    private static Draw quietDraw() {
        return new Draw() {
            @Override
            protected void rect(int x0, int y0, int x1, int y1, int argb) {
            }

            @Override
            protected void string(String text, int x, int y, int argb) {
            }

            @Override
            public int width(String text) {
                return TextMeasure.width(text);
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
            public void tooltip(java.util.List<String> lines, int x, int y) {
            }
        };
    }
}
