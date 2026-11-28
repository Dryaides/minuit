package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A widget nested in a container is told once when its panel closes, so it can free what it holds. */
class PanelClosedTest {

    private static final class Held extends BaseComponent {
        int closed;

        Held() {
            super(0, 0, 10, 10);
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        }

        @Override
        protected void panelClosed() {
            this.closed++;
        }
    }

    private static PanelComponent panel(BaseComponent part) {
        return new PanelComponent(null, null, 0, 0) {
            {
                add(part);
            }

            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 100;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
    }

    @Test
    void aWidgetInASectionInAStackInASplitPaneHearsTheClose() {
        Held inSection = new Held();
        Held inStack = new Held();
        Held inPane = new Held();
        SectionComponent section = new SectionComponent(new Box("section", 0, 0, 100, 40), "Title", false);
        section.add(inSection);
        StackComponent stack = new StackComponent(new Box("stack", 0, 0, 100, 80));
        stack.add(section);
        stack.add(inStack);
        SplitPaneComponent split = new SplitPaneComponent(new Box("split", 0, 0, 200, 100),
                SplitPaneComponent.Orientation.HORIZONTAL, stack, inPane);

        panel(split).closingAll();

        // a closed section still passes the close on: what it holds was made while it was open
        assertEquals(1, inSection.closed);
        assertEquals(1, inStack.closed);
        assertEquals(1, inPane.closed);
    }
    @Test
    void aRemovedWidgetLosesTheKeyboardAndHearsTheCloseOnce() {
        Held held = new Held();
        PanelComponent panel = panel(held);
        panel.focus(held);

        assertEquals(true, panel.remove(held));

        assertEquals(null, panel.focus());
        assertEquals(false, held.focused());
        assertEquals(false, panel.widgets().contains(held));
        assertEquals(1, held.closed);
        assertEquals(false, panel.remove(held));
        panel.closingAll();
        assertEquals(1, held.closed);
    }
}
