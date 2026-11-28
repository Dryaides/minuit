package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Heading;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TitleFontTest {
    private static final class Recorder extends Draw {
        final List<String> calls = new ArrayList<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            calls.add("rect " + x0 + " " + y0 + " " + x1 + " " + y1 + " " + Integer.toHexString(argb));
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
            calls.add("string " + text + " " + x + " " + y + " " + Integer.toHexString(argb));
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
            calls.add("blit " + texture);
        }

        @Override
        public void blitTintedTiles(String texture, int[] boxes, int count, int texW, int texH, int argb) {
            calls.add("tiles " + texture + " " + count);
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

    /** The advances column of the shipped metrics file, read here without TitleFont. */
    private static Map<Integer, Integer> advancesInFile() throws Exception {
        Map<Integer, Integer> out = new HashMap<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                TitleFontTest.class.getResourceAsStream("/assets/minuit/textures/gui/title_font.txt"), StandardCharsets.US_ASCII))) {
            for (String line = r.readLine(); line != null; line = r.readLine()) {
                String[] p = line.trim().split("\\s+");
                if (p[0].equals("g")) {
                    out.put(Integer.parseInt(p[1], 16), Integer.parseInt(p[5]));
                }
            }
        }
        return out;
    }

    @Test
    void widthIsTheSumOfTheAdvancesInTheMetricsFile() throws Exception {
        Map<Integer, Integer> adv = advancesInFile();
        int sum = 0;
        for (char c : "STYLE".toCharArray()) {
            sum += adv.get((int) c);
        }
        assertEquals(sum, TitleFont.builtIn().width("STYLE"));
    }

    @Test
    void aThemeWithoutTitleFontDrawsTitlesAsSectionsToday() {
        Theme plain = Themes.MINIMALIST;
        Recorder section = new Recorder();
        Heading.SECTION.draw(section, plain, "Enchanted items", 4, 6);
        Recorder title = new Recorder();
        Heading.TITLE.draw(title, plain, "Enchanted items", 4, 6);
        assertEquals(section.calls, title.calls);

        Recorder titled = new Recorder();
        Heading.TITLE.draw(titled, plain.withTitleFont(), "Enchanted items", 4, 6);
        assertTrue(titled.calls.stream().anyMatch(c -> c.startsWith("tiles minuit:textures/gui/title_font.png")), titled.calls::toString);
        assertTrue(titled.calls.stream().noneMatch(c -> c.startsWith("string")), titled.calls::toString);
    }
}
