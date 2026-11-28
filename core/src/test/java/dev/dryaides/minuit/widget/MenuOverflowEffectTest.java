package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Moving a toolbar tool into the overflow menu is layout: its 160 ms disappear fade must not run. */
class MenuOverflowEffectTest {
    private static final class Part extends BaseComponent {
        Part() {
            super(0, 0, 60, 20);
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        }
    }

    private long now = 1000;

    MenuOverflowEffectTest() {
        HostState.clock(() -> this.now);
    }

    @AfterEach
    void restore() {
        HostState.clock(System::currentTimeMillis);
    }

    @Test
    void toolPushedIntoOverflowHidesWithoutFading() {
        PanelComponent panel = new PanelComponent(Themes.MINIMALIST, null, 0, 0) {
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
        MenuComponent menu = new MenuComponent(new Box("m", 0, 0, 20, 20), panel);
        Part first = new Part();
        Part second = new Part();
        second.effect(On.DISAPPEAR, Effects.fade().ms(160));
        List<MenuComponent.Tool> row = List.of(
                new MenuComponent.Tool(first, ContextMenuComponent.Item.action("First", () -> { })),
                new MenuComponent.Tool(second, ContextMenuComponent.Item.action("Second", () -> { })));
        menu.collapse(row, 0, 100, 4);
        this.now = 1010;
        assertFalse(second.visible());
        assertTrue(second.settled());
    }
}
