package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Themes;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A small mod's page gets a short screen with no extra call; a page with several tabs keeps its rail. */
class SettingsCompactTest {

    private static final int LEFT = 100;
    private static final int TOP = 50;

    private static SettingsPanel panel(int tabs, int rowsPerTab) {
        SettingsModel model = new SettingsModel();
        SettingsPanel panel = new SettingsPanel(Themes.SLATE, null, LEFT, TOP, model, "Small mod", () -> { }, null);
        for (int t = 0; t < tabs; t++) {
            panel.tab("tab" + t, Icon.CHIP, "Tab " + t);
            for (int i = 0; i < rowsPerTab; i++) {
                boolean[] value = {true};
                Setting<Boolean> s = model.add(Setting.of("t" + t + "_" + i, true, () -> value[0], v -> value[0] = v));
                panel.toggle(s, "Toggle " + i, "What toggle " + i + " does");
            }
        }
        model.begin();
        return panel;
    }

    @Test
    void oneTabDrawsNoRailAndRowsStartAtTheEdgePadding() {
        SettingsPanel panel = panel(1, 3);
        assertFalse(panel.railShown());
        assertFalse(panel.rail().visible());
        // EDGE = 6: the rows' scroll box starts at the panel's left padding
        assertEquals(panel.bounds().x() + 6, panel.list().x);
    }

    @Test
    void sevenCompactRowsMakeAPanelShorterThanTheOld240() {
        SettingsPanel panel = panel(1, 7);
        assertEquals(SettingsPanel.Density.COMPACT, panel.density());
        // a toggle row with no description: max(8 text, 16 reset, 12 switch) + 2 * 4 padding = 24
        int row = 24;
        // header 28, the list's 2 px top inset, 7 rows 2 px apart, its 4 px bottom room and the theme's bleed, edge 6
        int list = 2 + 7 * row + 6 * 2 + 4 + FrameStyle.bleedOf(Themes.SLATE.frame()).bottom();
        assertEquals(28 + list + 6, panel.height());
        assertTrue(panel.height() < 240);
    }

    @Test
    void threeTabsKeepTodaysRailAndSize() {
        SettingsPanel panel = panel(3, 10);
        assertTrue(panel.railShown());
        assertEquals(SettingsPanel.RAIL, panel.rail().w);
        assertEquals(376, panel.width());
        assertEquals(240, panel.height());
        assertEquals(LEFT + 6 + SettingsPanel.RAIL + 4, panel.list().x);
    }
}
