package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Themes;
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
                .rail(true)
                .density(SettingsPanel.Density.COMFORTABLE)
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

    /**
     * A 1600x900 window: the released page keeps two 340 px columns; a page that asks for three up to 420 px gets
     * three on a line, each wider than 340 and none past 420.
     */
    @Test
    void wideWindowTakesMoreColumnsOnlyWhenAsked() {
        List<SettingRowComponent> plain = built(panel(FullScreen.Mode.EDGE_TO_EDGE, 1600, 900, 4));
        assertEquals(340, plain.get(1).w);
        assertEquals(plain.get(1).y, plain.get(2).y);
        assertTrue(plain.get(3).y > plain.get(1).y);

        SettingsModel model = new SettingsModel();
        SettingsPanel panel = SettingsPanel.fullScreenThemed(FullScreen.Mode.EDGE_TO_EDGE, Themes.SLATE, null, 1600, 900,
                model, "Trailblazer", () -> { }, null).columns(3, 420).tab("map", Icon.SPEAKER, "Minimap");
        for (int i = 0; i < 4; i++) {
            boolean[] value = {true};
            panel.toggle(model.add(Setting.of("t" + i, true, () -> value[0], v -> value[0] = v)), "Toggle " + i, null);
        }
        model.begin();
        panel.rebuildContent();
        List<SettingRowComponent> rows = built(panel);
        assertEquals(rows.get(0).y, rows.get(1).y);
        assertEquals(rows.get(0).y, rows.get(2).y);
        assertTrue(rows.get(3).y > rows.get(0).y);
        assertTrue(rows.get(0).w > 340 && rows.get(0).w <= 420, "cell width " + rows.get(0).w);
    }

    /** Box.columns cuts the row into equal cells, so each cell must hold the widest label whole (3 px each side). */
    @Test
    void segmentCellsHoldTheWidestLabel() {
        SettingsModel model = new SettingsModel();
        int[] v = {0};
        SettingsPanel panel = SettingsPanel.fullScreenThemed(FullScreen.Mode.EDGE_TO_EDGE, Themes.SLATE, null, 960, 540,
                model, "Trailblazer", () -> { }, null).tab("map", Icon.SPEAKER, "Minimap")
                .choice(model.add(Setting.of("c", 0, () -> v[0], x -> v[0] = x)), "Detail", null, "Auto", "Blocks", "On");
        model.begin();
        panel.rebuildContent();
        BaseComponent control = built(panel).get(0).control();
        assertTrue(control.w / 3 - 6 >= TextMeasure.width("Blocks"), "cell " + control.w / 3);
    }

    /** An action row has no reset, yet its button ends where a slider's control ends, clear of the column gutter. */
    @Test
    void actionButtonEndsOnTheTrackedRowsEdge() {
        SettingsModel model = new SettingsModel();
        int[] v = {5};
        SettingsPanel panel = SettingsPanel.fullScreenThemed(FullScreen.Mode.EDGE_TO_EDGE, Themes.SLATE, null, 960, 540,
                model, "Trailblazer", () -> { }, null).tab("map", Icon.SPEAKER, "Minimap")
                .slider(model.add(Setting.of("s", 5, () -> v[0], x -> v[0] = x)), "Range", null, 0, 10, 1, (java.util.function.IntFunction<String>) null)
                .action("Clear cache", null, "Clear", () -> { });
        model.begin();
        panel.rebuildContent();
        List<SettingRowComponent> rows = built(panel);
        SettingRowComponent slider = rows.get(0);
        SettingRowComponent action = rows.get(1);
        assertEquals(slider.y, action.y, "side by side");
        assertEquals(slider.x + slider.w - (slider.control().x + slider.control().w),
                action.x + action.w - (action.control().x + action.control().w));
    }

    /** Rows with two description lines, scrolled to the end: the last row ends inside the list's box. */
    @Test
    void lastTwoLineRowShowsWholeAtTheEnd() {
        SettingsModel model = new SettingsModel();
        SettingsPanel panel = SettingsPanel.fullScreenThemed(FullScreen.Mode.EDGE_TO_EDGE, Themes.SLATE, null, 960, 300,
                model, "Trailblazer", () -> { }, null).tab("map", Icon.SPEAKER, "Minimap");
        for (int i = 0; i < 13; i++) {
            boolean[] value = {true};
            panel.toggle(model.add(Setting.of("t" + i, true, () -> value[0], x -> value[0] = x)), "Toggle " + i,
                    "A description long enough to wrap onto a second line in a column of this width, row " + i);
        }
        model.begin();
        panel.rebuildContent();
        ScrollComponent list = panel.list();
        list.setScroll(100000);
        for (SettingRowComponent row : built(panel)) {
            assertTrue(row.y + row.h <= list.y + list.h, "row at " + row.y + " h " + row.h + " past " + (list.y + list.h));
        }
    }

    /** A spanning row whose choice is too wide for one cell stacks it under the text over the whole spanned width. */
    @Test
    void spanningStackedChoiceRunsFromTheLeftColumnToTheRightColumnsEdge() {
        SettingsModel model = new SettingsModel();
        boolean[] on = {false, false};
        int[] relief = {3};
        SettingsPanel panel = SettingsPanel.fullScreenThemed(FullScreen.Mode.EDGE_TO_EDGE, Themes.SLATE, null, 960, 540,
                model, "Trailblazer", () -> { }, null).tab("world", Icon.SPEAKER, "World")
                .toggle(model.add(Setting.of("a", false, () -> on[0], v -> on[0] = v)), "Edge fog", null)
                .toggle(model.add(Setting.of("b", false, () -> on[1], v -> on[1] = v)), "Rain", null)
                .choice(model.add(Setting.of("r", 3, () -> relief[0], v -> relief[0] = v)), "Far relief", null,
                        "Auto", "Off", "1", "2", "3", "4", "5")
                .spanColumns();
        model.begin();
        panel.rebuildContent();
        List<SettingRowComponent> rows = built(panel);
        SettingRowComponent left = rows.get(0);
        SettingRowComponent right = rows.get(1);
        SettingRowComponent span = rows.get(2);
        assertEquals(SettingRowComponent.Shape.STACKED, span.shape());
        assertEquals(left.x, span.control().x);
        assertEquals(right.x + right.w, span.control().x + span.control().w);
    }

    /** Two tracked blocks and two tracked custom rows, one of each off its default: the filter keeps those two and the tab header. */
    @Test
    void modifiedOnlyKeepsTrackedBlocksAndCustomRowsOffDefault() {
        SettingsPanel panel = panel(FullScreen.Mode.EDGE_TO_EDGE, 960, 540, 0);
        SettingsModel model = panel.model();
        String[] picked = {"grey", "slate", "blue", "red"};
        String[] names = {"offBlock", "defaultBlock", "offRow", "defaultRow"};
        String[] defaults = {"slate", "slate", "red", "red"};
        for (int i = 0; i < 4; i++) {
            int at = i;
            Setting<String> s = model.add(Setting.of(names[i], defaults[i], () -> picked[at], v -> picked[at] = v));
            if (i < 2) {
                panel.block(20, box -> new SwatchPickerComponent(box, SwatchPickerComponent.DYES, 0, v -> { })).tracks(s);
            } else {
                panel.custom(names[i], "", 14, box -> new SwatchPickerComponent(box, SwatchPickerComponent.DYES, 0, v -> { })).tracks(s);
            }
        }
        model.begin();
        model.changedOnly = true;
        assertEquals(1 + 2, panel.results().size());
    }
}
