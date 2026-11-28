package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The theme page bug: scrolled 40 px, the Brightness toggle group drew its labels 40 px under its
 * buttons. A scroll moves only the group; its labels must follow it and stay inside its box.
 */
class ScrolledLabelsTest {
    private static final class Recorder extends Draw {
        final List<int[]> texts = new ArrayList<>();
        private final float[] stack = new float[48];
        private int depth;
        private float tx;
        private float ty;
        private float ts = 1F;

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
            texts.add(new int[] {Math.round(tx + ts * x), Math.round(ty + ts * y)});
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
            stack[depth * 3] = tx;
            stack[depth * 3 + 1] = ty;
            stack[depth * 3 + 2] = ts;
            depth++;
            tx += ts * x;
            ty += ts * y;
            ts *= scale;
        }

        @Override
        protected void popPose() {
            depth--;
            tx = stack[depth * 3];
            ty = stack[depth * 3 + 1];
            ts = stack[depth * 3 + 2];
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

    @Test
    void toggleLabelsFollowTheScroll() {
        ScrollComponent scroll = new ScrollComponent(new Box("body", 0, 0, 220, 60));
        scroll.add(new BaseComponent(new Box("tall", 0, 0, 200, 140)) {
            @Override
            protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            }
        });
        ToggleGroupComponent group = scroll.add(new ToggleGroupComponent(new Box("variants", 0, 50, 200, 16),
                List.of("Light", "Dark", "Glass", "Auto"), ToggleGroupComponent.Mode.SINGLE, Set.of(0), on -> { }));
        Recorder d = new Recorder();
        scroll.draw(d, Themes.MINIMALIST, -1, -1, 0F);
        scroll.setScroll(40);
        d.texts.clear();
        scroll.draw(d, Themes.MINIMALIST, -1, -1, 0F);

        assertEquals(10, group.y);
        assertEquals(4, d.texts.size());
        for (int[] at : d.texts) {
            assertTrue(at[1] >= group.y && at[1] + 8 <= group.y + group.h,
                    "label at y " + at[1] + " outside the group at " + group.y + ".." + (group.y + group.h));
        }
    }
}
