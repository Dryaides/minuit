package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.internal.TipLayout;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The furnace recipe of the game (eight cobblestone round an empty centre) hosted in an item tip. */
class TipComponentTest {

    private record Drawn(String id, float x, float y) {
    }

    /** Keeps every item drawn, at its place on screen. */
    private static final class Items extends Draw {
        final List<Drawn> items = new ArrayList<>();
        private final Deque<float[]> poses = new ArrayDeque<>();
        private float tx;
        private float ty;

        @Override
        public void item(ItemView item, int x, int y) {
            this.items.add(new Drawn(item.id(), this.tx + x, this.ty + y));
        }

        @Override
        protected void pushPose(float x, float y, float scale) {
            this.poses.push(new float[] {this.tx, this.ty});
            this.tx += x;
            this.ty += y;
        }

        @Override
        protected void popPose() {
            float[] was = this.poses.pop();
            this.tx = was[0];
            this.ty = was[1];
        }

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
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
    void aRecipeBuiltElsewhereDrawsItsItemsInsideTheTipInTheGameBox() {
        ItemView c = ItemView.of("minecraft:cobblestone");
        RecipeComponent recipe = new RecipeComponent(new Box("furnace", 500, 300, 0, 0))
                .ingredients(c, c, c, c, null, c, c, c, c).result(ItemView.of("minecraft:furnace"));
        Items d = new Items();
        TipLayout layout = TipLayout.of(d, Tip.card().line("Crafted from").component(recipe).build(), null);
        layout.drawParts(d, 40, 20);

        assertEquals(9, d.items.size(), "eight cobblestone and the furnace");
        assertEquals(8, d.items.stream().filter(i -> i.id().equals("minecraft:cobblestone")).count());
        for (Drawn i : d.items) {
            assertTrue(i.x() >= 40 && i.x() + 16 <= 40 + layout.partsWidth()
                    && i.y() >= 20 && i.y() + 16 <= 20 + layout.partsHeight(), i + " inside the tip's parts");
        }
    }
}
