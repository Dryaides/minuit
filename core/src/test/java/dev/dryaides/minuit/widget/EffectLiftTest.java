package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.Redraw;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The hover lift a card has had since 2.0, now any widget's: 2 px over 90 ms, ease-out cubic
 * (2 x (1 - (1 - t/90)^3)), rounded to whole pixels: 0.49 at 8 ms, 0.54 at 9 ms, 1.49 at 33 ms, 1.52 at 34 ms.
 */
class EffectLiftTest {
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

    private static final class Plain extends BaseComponent {
        boolean held;

        Plain() {
            super(0, 0, 100, 40);
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        }

        @Override
        protected boolean effectPressed() {
            return held;
        }
    }

    private final Draw d = new Blank();
    private long now;

    EffectLiftTest() {
        HostState.clock(() -> this.now);
    }

    @AfterEach
    void restore() {
        HostState.clock(System::currentTimeMillis);
        HostState.reducedMotion(false);
        HostState.playerMotion(null);
        Redraw.take();
    }

    private int liftAt(Plain w, long ms) {
        this.now = ms;
        w.draw(this.d, Themes.MINIMALIST, 50, 20, 1F);
        return -w.faceDy();
    }

    private int liftAt(BaseComponent w, long ms, int mx, int my) {
        this.now = ms;
        w.draw(this.d, Themes.MINIMALIST, mx, my, 1F);
        return -w.faceDy();
    }

    @Test
    void liftFollowsTheCardCurveInWholePixels() {
        Plain w = new Plain();
        w.effect(On.HOVER, Effects.lift(2));
        assertEquals(0, liftAt(w, 1000));
        assertEquals(0, liftAt(w, 1008));
        assertEquals(1, liftAt(w, 1009));
        assertEquals(1, liftAt(w, 1033));
        assertEquals(2, liftAt(w, 1034));
        assertEquals(2, liftAt(w, 1200));
        // Held down it drops back from 2: 1.40 at 10 ms, 0.34 at 40 ms.
        w.held = true;
        assertEquals(2, liftAt(w, 1300));
        assertEquals(1, liftAt(w, 1310));
        assertEquals(0, liftAt(w, 1340));
    }

    @Test
    void redrawIsAskedOnlyWhileAnEffectRuns() {
        Plain still = new Plain();
        Plain lifting = new Plain();
        lifting.effect(On.HOVER, Effects.lift(2).ms(300));
        liftAt(still, 1000);
        liftAt(lifting, 1000);
        // The hover glow has settled by 1150 (90 ms in); the 300 ms lift has not.
        Redraw.take();
        liftAt(still, 1150);
        assertFalse(Redraw.take());
        liftAt(lifting, 1150);
        assertTrue(Redraw.take());
        liftAt(lifting, 1400);
        assertFalse(Redraw.take());
        assertEquals(2, -lifting.faceDy());
    }

    @Test
    void reducedMotionShowsTheEndStateAtOnce() {
        HostState.reducedMotion(true);
        Plain w = new Plain();
        w.effect(On.HOVER, Effects.lift(2));
        assertEquals(2, liftAt(w, 1000));
    }

    @Test
    void playerMotionNoneShowsTheEndStateAtOnce() {
        // Effects design, section 5: under NONE a lift jumps to its end state, as under reduced motion.
        HostState.playerMotion(MotionStyle.NONE);
        Plain w = new Plain();
        w.effect(On.HOVER, Effects.lift(2));
        assertEquals(2, liftAt(w, 1000));
    }

    @Test
    void aHeldButtonDropsItsHoverLift() {
        ButtonComponent b = new ButtonComponent(new Box("b", 0, 0, 100, 20), "Go", () -> { });
        b.effect(On.HOVER, Effects.lift(1));
        liftAt(b, 1000, 50, 10);
        assertEquals(1, liftAt(b, 1200, 50, 10));
        assertTrue(b.mouseClicked(50, 10, 0));
        // The drop starts on the first frame that sees the press: 1 x (1 - t/90)^3 is 1 at 0 ms, 0 at 90 ms.
        assertEquals(1, liftAt(b, 1400, 50, 10));
        assertEquals(0, liftAt(b, 1490, 50, 10));
    }

    @Test
    void selectedButtonAndMarkedSlotRunTheirSelectedEffect() {
        ButtonComponent b = new ButtonComponent(new Box("b", 0, 0, 100, 20), "Go", () -> { });
        b.effect(On.SELECTED, Effects.lift(1));
        SlotComponent slot = new SlotComponent(new Box("s", 0, 30, 18, 18));
        slot.effect(On.SELECTED, Effects.lift(1));
        liftAt(b, 1000, 300, 300);
        liftAt(slot, 1000, 300, 300);
        assertEquals(0, liftAt(b, 1200, 300, 300));
        assertEquals(0, liftAt(slot, 1200, 300, 300));
        b.selected(true);
        slot.marked(true);
        liftAt(b, 1300, 300, 300);
        liftAt(slot, 1300, 300, 300);
        assertEquals(1, liftAt(b, 1500, 300, 300));
        assertEquals(1, liftAt(slot, 1500, 300, 300));
    }
}
