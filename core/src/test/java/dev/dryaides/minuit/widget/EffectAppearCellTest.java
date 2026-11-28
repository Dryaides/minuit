package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.Redraw;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A removed widget's disappear, and a grid cell's lift, against the times and pixels the effects state. */
class EffectAppearCellTest {
    private static final class Tops extends Draw {
        final Map<Integer, Integer> top = new HashMap<>();
        private final List<Float> dys = new ArrayList<>();
        private float dy;

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            this.top.putIfAbsent(argb, Math.round(y0 + this.dy));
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
            this.dys.add(this.dy);
            this.dy += y;
        }

        @Override
        protected void popPose() {
            this.dy = this.dys.remove(this.dys.size() - 1);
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

    private static final class Clicky extends BaseComponent {
        int clicks;
        int closed;

        Clicky() {
            super(10, 10, 80, 20);
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (isOver(mx, my)) {
                this.clicks++;
                return true;
            }
            return false;
        }

        @Override
        protected void panelClosed() {
            this.closed++;
        }
    }

    private long now = 1000;

    EffectAppearCellTest() {
        HostState.clock(() -> this.now);
    }

    @AfterEach
    void restore() {
        HostState.clock(System::currentTimeMillis);
        Redraw.take();
    }

    private static PanelComponent panel(BaseComponent part) {
        return new PanelComponent(Themes.MINIMALIST, null, 0, 0) {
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

    /** Effects.fade().ms(160): the removed widget stays drawn 160 ms, takes no click meanwhile, then leaves. */
    @Test
    void aRemovedWidgetTakesNoClickWhileItFadesAndLeavesAfterItsTime() {
        Clicky w = new Clicky();
        w.effect(On.DISAPPEAR, Effects.fade().ms(160));
        PanelComponent panel = panel(w);
        Tops d = new Tops();
        panel.draw(d, 0, 0, 1F);
        assertTrue(panel.mouseClicked(20, 15, 0));
        assertEquals(1, w.clicks);

        panel.remove(w);
        this.now = 1080;
        panel.draw(d, 20, 15, 1F);
        assertFalse(panel.mouseClicked(20, 15, 0));
        assertEquals(1, w.clicks);
        this.now = 1159;
        panel.draw(d, 20, 15, 1F);
        assertTrue(panel.widgets().contains(w));
        assertEquals(0, w.closed);

        this.now = 1160;
        panel.draw(d, 20, 15, 1F);
        assertFalse(panel.widgets().contains(w));
        assertEquals(1, w.closed);
    }

    /**
     * Three cells a row, 30 tall with 4 px gaps: the hovered cell's face rises Effects.lift(1)'s one pixel once its
     * 90 ms are over, while its right neighbour and the cell under it stay at their layout rows, 10 and 44.
     */
    @Test
    void aLiftedCellLeavesItsNeighboursWhereTheyAre() {
        int[] inks = {0xFF000011, 0xFF000022, 0xFF000033, 0xFF000044};
        GridComponent<Integer> grid = new GridComponent<>(new Box("g", 10, 10, 100, 0), 3, 30, 4, 4,
                List.of(0, 1, 2, 3), (d, t, item, cell, hov, sel) -> d.fill(cell.x(), cell.y(), cell.right(),
                cell.y() + cell.h(), inks[item]), item -> { });
        grid.cellEffect(On.HOVER, Effects.lift(1));
        Tops d = new Tops();
        grid.draw(d, Themes.MINIMALIST, 20, 20, 1F);
        this.now = 1200;
        d.top.clear();
        grid.draw(d, Themes.MINIMALIST, 20, 20, 1F);

        assertEquals(9, d.top.get(inks[0]));
        assertEquals(10, d.top.get(inks[1]));
        assertEquals(44, d.top.get(inks[3]));
    }
}
