package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Two settings rows with a slider each; the player drags the first slider. With peekOnDrag on,
 * the second row draws at the 15 % of the picture he sent while the dragged row (title, track, handle, reset) stays
 * whole; off, both rows draw whole as before.
 */
class PeekOnDragTest {
    private static final Box TOP = new Box("top", 10, 10, 300, 40);
    private static final Box BOTTOM = new Box("bottom", 10, 60, 300, 40);

    @Test
    void theOtherRowFadesAndTheDraggedRowStaysWhole() {
        Recorder d = dragFirstRow(true);
        assertFalse(d.at(TOP).isEmpty());
        assertFalse(d.at(BOTTOM).isEmpty());
        d.at(TOP).forEach(a -> assertEquals(1F, a, 1e-6F));
        d.at(BOTTOM).forEach(a -> assertEquals(0.15F, a, 1e-6F));
    }

    @Test
    void withTheOptionOffBothRowsDrawWhole() {
        Recorder d = dragFirstRow(false);
        assertFalse(d.at(BOTTOM).isEmpty());
        d.at(TOP).forEach(a -> assertEquals(1F, a, 1e-6F));
        d.at(BOTTOM).forEach(a -> assertEquals(1F, a, 1e-6F));
    }

    private static Recorder dragFirstRow(boolean peek) {
        long[] now = {1_000_000L};
        HostState.clock(() -> now[0]);
        HostState.reducedMotion(true);
        try {
            SliderComponent first = new SliderComponent(new Box("a", 0, 0, 120, 12), 0, 100, 40, v -> { });
            SliderComponent second = new SliderComponent(new Box("b", 0, 0, 120, 12), 0, 100, 60, v -> { });
            PanelComponent panel = new PanelComponent(Themes.MINIMALIST, null, 0, 0) {
                {
                    add(new SettingRowComponent(TOP, "Offset X", "Moves the arm", first).onReset(() -> { }).changed(true));
                    add(new SettingRowComponent(BOTTOM, "Offset Y", "Moves the arm", second).onReset(() -> { }).changed(true));
                }

                @Override
                public int width() {
                    return 320;
                }

                @Override
                public int height() {
                    return 110;
                }

                @Override
                protected void drawBackground(Draw d, int mx, int my) {
                }
            }.peekOnDrag(peek);
            panel.draw(new Recorder(), 0, 0, 1F);
            int x = first.x + first.w / 2;
            int y = first.y + first.h / 2;
            panel.mouseClicked(x, y, 0);
            panel.mouseDragged(x + 10, y, 0, 10, 0);
            panel.draw(new Recorder(), x + 10, y, 1F);
            now[0] += 50;
            Recorder seen = new Recorder();
            panel.draw(seen, x + 10, y, 1F);
            return seen;
        } finally {
            Peek.clear();
            HostState.reducedMotion(false);
            HostState.clock(System::currentTimeMillis);
        }
    }

    private static final class Recorder extends Draw {
        @Override
        public void tooltip(List<String> lines, int x, int y) {
        }

        private final List<int[]> corners = new ArrayList<>();
        private final List<Float> alphas = new ArrayList<>();

        List<Float> at(Box row) {
            List<Float> out = new ArrayList<>();
            for (int i = 0; i < this.corners.size(); i++) {
                int[] c = this.corners.get(i);
                if (row.contains(c[0], c[1])) {
                    out.add(this.alphas.get(i));
                }
            }
            return out;
        }

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            this.corners.add(new int[] {x0, y0});
            this.alphas.add(alpha());
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
            this.corners.add(new int[] {x, y});
            this.alphas.add(alpha());
        }

        @Override
        public int width(String text) {
            return 6 * text.length();
        }

        @Override
        public String cut(String text, int maxWidth) {
            return text.substring(0, Math.min(text.length(), maxWidth / 6));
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
    }
}
