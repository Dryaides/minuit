package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class StatDecimalsTest {

    private static final class Texts extends Draw {
        final List<String> drawn = new ArrayList<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
            this.drawn.add(text);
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

    private static List<String> drawn(StatComponent stat) {
        Texts d = new Texts();
        stat.draw(d, Themes.MINIMALIST, -1, -1, 0F);
        return d.drawn;
    }

    /** No number exists for NaN or an infinity: the stat shows a dash, never 0.00 or a doubled minus sign. */
    @Test
    void nanAndInfinitiesShowADash() {
        StatComponent stat = new StatComponent(new Box("s", 0, 0, 200, 40), "Speed", 0).decimals(2);
        stat.set(Double.NaN);
        assertTrue(drawn(stat).contains("-"), drawn(stat).toString());
        stat.set(Double.NEGATIVE_INFINITY);
        assertTrue(drawn(stat).contains("-"), drawn(stat).toString());
        stat.set(-1.5);
        assertTrue(drawn(stat).contains("-1.50"), drawn(stat).toString());
    }

    /** The most negative long has no positive twin; its digits still read with one minus sign. */
    @Test
    void mostNegativeLongKeepsOneMinusSign() {
        StatComponent stat = new StatComponent(new Box("s", 0, 0, 400, 40), "Debt", 0).decimals(2);
        stat.set(Long.MIN_VALUE);
        assertTrue(drawn(stat).contains("-92233720368547758.08"), drawn(stat).toString());
    }
}
