package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.Redraw;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An accordion placing a child is layout, not an appearance: the child's appear does not replay. */
class AccordionPlacementEffectTest {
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

    private static final class Part extends BaseComponent {
        Part() {
            super(0, 0, 80, 20);
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        }
    }

    private long now = 1000;

    AccordionPlacementEffectTest() {
        HostState.clock(() -> this.now);
    }

    @AfterEach
    void restore() {
        HostState.clock(System::currentTimeMillis);
        Redraw.take();
    }

    /** Fade of 160 ms, declared while hidden so it does not start: had the reopening at 1020 played it, it would still run at 1100. */
    @Test
    void closingAndReopeningASectionDoesNotReplayItsChildsAppear() {
        AccordionComponent accordion = new AccordionComponent(new Box("a", 0, 0, 200, 150), AccordionComponent.Mode.SINGLE);
        Part part = accordion.item("Section", "").add(new Part(), 0, 0);
        Draw d = new Blank();
        accordion.setOpen(0, true);
        accordion.draw(d, Themes.MINIMALIST, 0, 0, 1F);
        assertTrue(part.visible());
        accordion.setOpen(0, false);
        this.now = 1010;
        accordion.draw(d, Themes.MINIMALIST, 0, 0, 1F);
        assertFalse(part.visible());
        part.effect(On.APPEAR, Effects.fade().ms(160));
        accordion.setOpen(0, true);
        this.now = 1020;
        accordion.draw(d, Themes.MINIMALIST, 0, 0, 1F);
        assertTrue(part.visible());
        this.now = 1100;
        assertTrue(part.settled());
    }
}
