package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RowItemStripTest {
    /** A font of 6 px per character that records the text and the item icons drawn. */
    private static final class Recorder extends Draw {
        final List<String> texts = new ArrayList<>();
        final List<Integer> textX = new ArrayList<>();
        final List<Integer> itemX = new ArrayList<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
            this.texts.add(text);
            this.textX.add(x);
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
        public void item(ItemView item, int x, int y) {
            this.itemX.add(x);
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

    private static List<ItemView> items(int n) {
        List<ItemView> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(ItemView.of("minecraft:stone"));
        }
        return list;
    }

    /** A 200 px row, a label of 38 characters (228 px at 6 px each) cannot fit beside tag, 4 icons and count. */
    @Test
    void labelEndsBeforeTheStrip() {
        Recorder d = new Recorder();
        new RowItemStrip("A very long group name that cannot fit").tag("pack").items(items(4)).count("6 items")
                .draw(d, Themes.MINIMALIST, new Box("r", 10, 0, 200, 20), false);
        assertEquals(4, d.itemX.size());
        int labelEnd = d.textX.get(d.texts.size() - 1) + 6 * d.texts.get(d.texts.size() - 1).length();
        int firstDrawn = d.texts.indexOf("pack");
        int stripLeft = Math.min(d.itemX.get(0), d.textX.get(firstDrawn));
        // the label is drawn last; it must end before the tag, the leftmost part of the strip
        assertTrue(labelEnd <= stripLeft, "label ends at " + labelEnd + ", strip starts at " + stripLeft);
        assertTrue(d.texts.get(d.texts.size() - 1).endsWith("..."));
    }

    @Test
    void nineItemsWithCapFourDrawFourIconsAndPlusFive() {
        Recorder d = new Recorder();
        new RowItemStrip("Boots").items(items(9)).maxIcons(4)
                .draw(d, Themes.MINIMALIST, new Box("r", 0, 0, 200, 20), false);
        assertEquals(4, d.itemX.size());
        assertTrue(d.texts.contains("+5"));
    }
}
