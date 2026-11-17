package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The full-screen settings layouts against the design's table (FT3) and the approved mockups. */
class SettingsPanelTest {

    private static SettingsPanel panel(FullScreen.Mode mode, int w, int h, int toggles) {
        SettingsModel model = new SettingsModel();
        SettingsPanel panel = SettingsPanel.fullScreenThemed(mode, Themes.SLATE, null, w, h, model, "Trailblazer",
                () -> { }, null)
                .tab("map", Icon.SPEAKER, "Minimap")
                .group("Display");
        for (int i = 0; i < toggles; i++) {
            boolean[] value = {true};
            Setting<Boolean> s = model.add(Setting.of("t" + i, true, () -> value[0], v -> value[0] = v));
            panel.toggle(s, "Toggle " + i, "Description " + i);
        }
        model.begin();
        panel.rebuildContent();
        return panel;
    }

    private static List<SettingRowComponent> built(SettingsPanel panel) {
        List<SettingRowComponent> out = new ArrayList<>();
        for (SettingsPanel.Row row : panel.tabs().get(0).rows) {
            out.add(row.built);
        }
        return out;
    }

    /** 960x540 holds two 340 columns 12 apart: rows go left, right, next line, under a header across both. */
    @Test
    void fiveRowsFillTwoColumnsLineByLineUnderASpanningHeader() {
        SettingsPanel panel = panel(FullScreen.Mode.EDGE_TO_EDGE, 960, 540, 5);
        List<SettingRowComponent> rows = built(panel);
        SettingRowComponent header = rows.get(0);
        assertEquals(2 * 340 + 12, header.w);
        for (int i = 1; i <= 5; i++) {
            SettingRowComponent row = rows.get(i);
            assertEquals(340, row.w, "row " + i);
            assertTrue(row.y > header.y, "row " + i + " under the header");
        }
        assertEquals(rows.get(1).y, rows.get(2).y);
        assertEquals(rows.get(3).y, rows.get(4).y);
        assertTrue(rows.get(3).y > rows.get(1).y);
        assertTrue(rows.get(5).y > rows.get(3).y);
        assertEquals(header.x, rows.get(1).x);
        assertEquals(header.x, rows.get(3).x);
        assertEquals(header.x, rows.get(5).x);
        assertEquals(header.x + 340 + 12, rows.get(2).x);
        assertEquals(header.x + 340 + 12, rows.get(4).x);

        List<BaseComponent> stops = panel.stops();
        int last = -1;
        for (int i = 1; i <= 5; i++) {
            int at = stops.indexOf(rows.get(i).stops().get(0));
            assertTrue(at > last, "row " + i + " comes after the one before it");
            last = at;
        }
    }

    /** At 480x270 the frame is 470 wide and the 376 column sits in it with 47 px of face on each side (mockup 8). */
    @Test
    void framedKeepsOneCentredColumn() {
        SettingsPanel panel = panel(FullScreen.Mode.FRAMED, 480, 270, 2);
        List<SettingRowComponent> rows = built(panel);
        SettingRowComponent first = rows.get(1);
        assertEquals(first.x, rows.get(2).x);
        assertTrue(rows.get(2).y > first.y);
        int columnLeft = first.x - 2 - 4 - SettingsPanel.RAIL - 6;
        int columnRight = first.x + first.w + ScrollComponent.BAR + 6;
        assertEquals(376, columnRight - columnLeft);
        assertEquals(47, columnLeft - 5);
        assertEquals(47, 475 - columnRight);
    }
}
