package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DropdownSelectTest {

    @Test
    void pickingTheThirdLabelSelectsItAndCallsBackWithItsIndex() {
        List<Integer> picked = new ArrayList<>();
        DropdownComponent dropdown = DropdownComponent.of(new Box("d", 0, 0, 90, 20), List.of("A", "B", "C"), 1, picked::add);
        assertEquals(1, dropdown.selected());
        assertEquals("B", dropdown.label);

        dropdown.open();
        BaseComponent list = dropdown.openList();
        // the keys skip the selected "B": Down rings "A", Down again rings "C"
        list.keyPressed(InputKey.DOWN, false);
        list.keyPressed(InputKey.DOWN, false);
        list.activate();

        assertEquals(List.of(2), picked);
        assertEquals("C", dropdown.label);
        assertEquals(null, dropdown.openList());
    }

    @Test
    void aBoxSizedByTheLabelsShowsTheWidestOneWhole() {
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
                return TextMeasure.width(text);
            }

            @Override
            public String cut(String text, int maxWidth) {
                StringBuilder kept = new StringBuilder();
                for (char c : text.toCharArray()) {
                    if (TextMeasure.width(kept.toString() + c) > maxWidth) {
                        break;
                    }
                    kept.append(c);
                }
                return kept.toString();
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
        // width 0: the parent leaves the dropdown all the room its labels ask for
        DropdownComponent dropdown = DropdownComponent.of(new Box("q", 0, 0, 0, 20),
                List.of("Low", "Medium", "High", "Ultra"), 1, i -> { });
        dropdown.draw(d, Themes.byId("goodboy"), -1, -1, 1F);
        assertEquals(List.of("Medium"), drawn);
    }
}
