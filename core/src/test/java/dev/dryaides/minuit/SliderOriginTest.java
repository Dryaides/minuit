package dev.dryaides.minuit;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.widget.Ink;
import dev.dryaides.minuit.widget.SliderComponent;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * The hand editor rows: an offset from -1 to 1 (here -100 to 100) filled from 0. The track of a 164 px slider
 * is 164 - 24 (value room) - 8 (ends) = 132 px, so 0 sits at 66 and -0.5 at 33: the fill runs 33 to 66, left of the
 * centre. The value is written in the accent only while it differs from the default; at the default it takes the
 * ink of a slider without the mark. Slate's teal accent differs from its text ink (Minimalist's accent is its white).
 */
class SliderOriginTest {
    @Test
    void fillsFromTheOriginAndMarksOnlyAChangedValue() {
        SliderComponent slider = new SliderComponent(new Box("v", 0, 0, 164, 16), -100, 100, -50, v -> { })
                .origin(0).defaultValue(0).markChanged(true);
        assertArrayEquals(new int[] {33, 66}, slider.fillSpan());

        int accent = Themes.SLATE.palette().accent();
        int plain = valueInk(new SliderComponent(new Box("v", 0, 0, 164, 16), -100, 100, -50, v -> { }));
        assertNotEquals(accent, plain);
        assertEquals(accent, valueInk(slider));
        slider.value(0);
        assertEquals(plain, valueInk(slider));
    }

    private static int valueInk(SliderComponent slider) {
        Ink d = new Ink();
        slider.draw(d, Themes.SLATE, -1, -1, 1F);
        return d.inks.get(Integer.toString(slider.value()));
    }

    private static final class Ink extends Draw {
        @Override
        public void tooltip(List<String> lines, int x, int y) {
        }

        final Map<String, Integer> inks = new HashMap<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
            this.inks.put(text, argb);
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
