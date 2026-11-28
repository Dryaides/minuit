package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Faded;
import dev.dryaides.minuit.internal.Inspector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A quiet button's plate is a role drawn through {@link Faded} at its rest opacity; a hover tint is a fill of the same RGB at that alpha. */
class ColorInspectFadedTest {
    private static final int ROLE = 0xFF3A5F8C;
    private static final float REST = 0x66 / 255F;

    private static final class Pixels extends Draw {
        final List<Integer> sent = new ArrayList<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            this.sent.add(argb);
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

    @AfterEach
    void stopRecording() {
        Inspector.target = null;
        Inspector.inks = null;
    }

    private static Set<Integer> record(Pixels d) {
        Set<Integer> inks = new HashSet<>();
        Inspector.target = d;
        Inspector.inks = inks;
        return inks;
    }

    @Test
    void roleFadedToRestIsListedAndDrawnAtRestAlpha() {
        Pixels d = new Pixels();
        Set<Integer> inks = record(d);
        Faded.draw(d, 0, 0, REST, Arrays.asList("test-plate", ROLE), p -> p.fill(0, 0, 10, 10, ROLE));
        assertTrue(ColorInspect.drew(inks, ROLE));
        assertEquals(List.of(0x663A5F8C), d.sent);
    }

    @Test
    void overlayOfTheSameRgbAtRestAlphaIsNotListed() {
        Pixels d = new Pixels();
        Set<Integer> inks = record(d);
        d.fill(0, 0, 10, 10, 0x663A5F8C);
        assertFalse(ColorInspect.drew(inks, ROLE));
    }
}
