package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The bench layout check found "Novembre 2026" cut in French: the header must hold the longest month of every shipped language. */
class CalendarTitleTest {
    private static final List<String> FRENCH = List.of("Janvier", "Février", "Mars", "Avril", "Mai", "Juin", "Juillet",
            "Août", "Septembre", "Octobre", "Novembre", "Décembre");

    /** 6 px a character, the width TextMeasure assumes by default. */
    private static final class Font extends Draw {
        final List<String> drawn = new ArrayList<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
            drawn.add(text);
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

        @Override
        public void tooltip(List<String> lines, int x, int y) {
        }
    }

    private static List<String> drawn(int w, int h, List<String> months, YearMonth shown) {
        CalendarComponent c = new CalendarComponent(new Box("c", 0, 0, w, h), d -> { });
        if (months != null) {
            c.monthNames(months);
        }
        c.show(shown);
        Font d = new Font();
        c.draw(d, Themes.MINIMALIST, -1, -1, 0F);
        return d.drawn;
    }

    @Test
    void smallestGridHoldsTheLongestTitles() {
        assertTrue(drawn(84, CalendarComponent.HEIGHT, FRENCH, YearMonth.of(2026, 11)).contains("Novembre 2026"));
        assertTrue(drawn(84, CalendarComponent.HEIGHT, null, YearMonth.of(2026, 9)).contains("September 2026"));
    }

    @Test
    void tooSmallForTheGridSplitsMonthAndYear() {
        List<String> shown = drawn(60, 20, FRENCH, YearMonth.of(2026, 11));
        assertTrue(shown.contains("Novembre") && shown.contains("2026"), shown.toString());
    }
}
