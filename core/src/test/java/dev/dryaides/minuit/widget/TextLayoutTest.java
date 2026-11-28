package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.RichText;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextLayoutTest {

    /** Every glyph 6 px wide, space included; keeps the rects it was asked to fill. */
    private static final class Fixed extends Draw {
        final List<int[]> rects = new ArrayList<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
            this.rects.add(new int[] {x0, y0, x1, y1});
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
        }

        @Override
        public int width(String text) {
            return 6 * text.codePointCount(0, text.length());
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
        public void tooltip(List<String> lines, int x, int y) {
        }

        @Override
        public void scissor(int x0, int y0, int x1, int y1) {
        }

        @Override
        public void endScissor() {
        }
    }

    private static final Draw FIXED = new Fixed();

    private static List<String> plain(TextLayout layout) {
        List<String> out = new ArrayList<>();
        for (TextLayout.Line line : layout.lines()) {
            out.add(line.plain());
        }
        return out;
    }

    /** Meccha's Supporter card: the greedy wrap (rule off) leaves "5." alone; the fix moves "and" down. */
    @Test
    void mecchaSentenceNoLongerEndsOnALoneWord() {
        String sentence = "Supporters get 5 a day and 30 a month instead of 2 and 5.";
        assertEquals(List.of("Supporters get 5 a day and", "30 a month instead of 2 and", "5."),
                plain(TextLayout.lay(FIXED, sentence, 0, 166, 10, TextStyle.DEFAULT.withMinLastWords(0))));
        List<String> lines = plain(TextLayout.lay(FIXED, sentence, 0, 166, 10, TextStyle.DEFAULT));
        assertEquals(List.of("Supporters get 5 a day and", "30 a month instead of 2", "and 5."), lines);
        assertEquals(sentence, String.join(" ", lines));
    }

    @Test
    void oneWordLinesStayAsTheyAre() {
        assertEquals(List.of("a", "b"), plain(TextLayout.lay(FIXED, "a b", 0, 6, 10, TextStyle.DEFAULT)));
    }

    /** At 100 px the greedy lines leave 4, 10, 16 and 4 px over 4, 4, 3 and 4 gaps: all under a space per gap. */
    @Test
    void justifiedLinesEndAtTheEdgeWithEvenGaps() {
        String text = "an ox at the inn ate a fig and a yam by the old elm as we sat on the hay";
        TextLayout layout = TextLayout.lay(FIXED, text, 0, 100, 10, TextStyle.DEFAULT.withAlign(TextStyle.Align.JUSTIFY));
        List<TextLayout.Line> lines = layout.lines();
        assertEquals(FIXED.wrapAll(text, 100).size(), lines.size());
        for (int i = 0; i < lines.size(); i++) {
            TextLayout.Line line = lines.get(i);
            assertTrue(line.right() <= 100);
            List<Integer> gaps = new ArrayList<>();
            int end = -1;
            for (TextLayout.Placed p : line.runs()) {
                if (p.run().text().isBlank()) {
                    continue;
                }
                if (end >= 0) {
                    gaps.add(p.x() - end);
                }
                end = p.x() + FIXED.width(p.run().text().strip());
            }
            if (i < lines.size() - 1) {
                assertEquals(100, line.right(), "line " + i);
                int min = gaps.stream().mapToInt(Integer::intValue).min().orElse(0);
                int max = gaps.stream().mapToInt(Integer::intValue).max().orElse(0);
                assertTrue(max - min <= 1, "gaps " + gaps);
            } else {
                assertEquals(0, line.left());
                assertEquals(FIXED.width("the hay"), line.width());
            }
        }
    }

    @Test
    void maxLinesEndsInAnEllipsis() {
        String text = "an ox at the inn ate a fig and a yam by the old elm as we sat on the hay";
        TextLayout layout = TextLayout.lay(FIXED, text, 0, 100, 10, TextStyle.DEFAULT.withMaxLines(2));
        assertEquals(2, layout.lines().size());
        assertTrue(layout.cut());
        TextLayout.Line last = layout.lines().get(1);
        assertTrue(last.plain().endsWith("..."), last.plain());
        assertTrue(last.right() <= 100);
    }

    /**
     * "ab cd ef gh ij" fills 84 of 100 px: 16 px over 4 gaps, 4 more per gap, so the link "cd ef" sits at 22 to
     * 56. Its underline and its hit area run unbroken over that stretch, the widened gap inside it included.
     */
    @Test
    void aJustifiedLinkIsUnderlinedAndClickableAcrossItsWidenedGap() {
        String url = "https://example.org";
        RichText text = RichText.parse("ab [cd ef](" + url + ") gh ij kl mn op");
        TextLayout layout = TextLayout.lay(FIXED, text, 100, 10, TextStyle.DEFAULT.withAlign(TextStyle.Align.JUSTIFY));
        TextLayout.Line first = layout.lines().get(0);
        assertEquals("ab cd ef gh ij", first.plain());

        Fixed d = new Fixed();
        LinkAreas links = new LinkAreas();
        links.line(d, first, 0, 0, 0xFFFFFFFF, 0xFF5555FF, 0, -1, -1, false);
        List<int[]> under = new ArrayList<>();
        for (int[] r : d.rects) {
            if (r[1] == 9 && r[2] > r[0]) {
                under.add(r);
            }
        }
        under.sort((a, b) -> Integer.compare(a[0], b[0]));
        assertEquals(22, under.get(0)[0]);
        for (int i = 1; i < under.size(); i++) {
            assertEquals(under.get(i - 1)[2], under.get(i)[0], "hole or doubled pixel at " + under.get(i)[0]);
        }
        assertEquals(56, under.get(under.size() - 1)[2]);

        for (int x = 22; x < 56; x++) {
            assertEquals(url, links.at(x + 0.5, 4), "x " + x);
        }
        assertEquals(null, links.at(21.5, 4));
        assertEquals(null, links.at(56.5, 4));
    }

    /** A 3 px box cannot hold a 6 px glyph: the glyph starts at the box's left edge, never left of it. */
    @Test
    void aLineWiderThanTheBoxStartsAtItsLeftEdge() {
        for (TextStyle.Align align : new TextStyle.Align[] {TextStyle.Align.CENTER, TextStyle.Align.RIGHT}) {
            TextLayout layout = TextLayout.lay(FIXED, "a", 0, 3, 10, TextStyle.DEFAULT.withAlign(align));
            assertEquals(0, layout.lines().get(0).left(), align.name());
        }
    }

    /** Two leading spaces leave 36 of 48 px; "abcdefg" needs 42, so it moves down whole, as a word does. */
    @Test
    void aFirstWordAfterLeadingSpacesMovesDownWhole() {
        TextLayout layout = TextLayout.lay(FIXED, "  abcdefg", 0, 48, 10, TextStyle.DEFAULT);
        List<String> words = new ArrayList<>();
        for (String line : plain(layout)) {
            if (!line.isBlank()) {
                words.add(line.strip());
            }
        }
        assertEquals(List.of("abcdefg"), words);
    }
}
