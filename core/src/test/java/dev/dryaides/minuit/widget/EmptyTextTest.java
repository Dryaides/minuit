package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Themes;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EmptyTextTest {

    @Test
    void emptyListGrowsToHoldEveryLineOfItsEmptyText() {
        List<String> drawn = new ArrayList<>();
        Draw d = new Draw() {
            @Override
            protected void rect(int x0, int y0, int x1, int y1, int argb) {
            }

            @Override
            protected void string(String text, int x, int y, int argb) {
                drawn.add(text);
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
            public void scissor(int x0, int y0, int x1, int y1) {
            }

            @Override
            public void endScissor() {
            }

            @Override
            public void tooltip(java.util.List<String> lines, int x, int y) {
            }
        };
        ListComponent<String> list = new ListComponent<String>(new Box("l", 0, 0, 200, 100), 16,
                (dd, theme, item, row, hovered, selected) -> { }, item -> { });
        list.emptyText("No pets yet", "Tame one first");
        list.draw(d, Themes.byId("goodboy"), -1, -1, 1F);
        // two 8 px font lines with 2 px leading = 20, 3 px kept above and below = 26, the well's 1 px edges = 28;
        // under the declared 100, so no cap
        assertEquals(2 * (8 + 2) + 2 * 3 + 2, list.box().h());
        assertEquals(List.of("No pets yet", "Tame one first"), drawn);
    }
}
