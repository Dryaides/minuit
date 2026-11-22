package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Section anchors, the read-only status row and the rail that widens for a long name, on the centred panel. */
class SettingsSectionsTest {

    /** Every string drawn. */
    private static class Texts extends Draw {
        final List<String> drawn = new ArrayList<>();

        @Override protected void rect(int x0, int y0, int x1, int y1, int argb) { }
        @Override protected void string(String text, int x, int y, int argb) { this.drawn.add(text); }
        @Override public int width(String text) { return 6 * text.length(); }
        @Override public String cut(String text, int maxWidth) {
            return text.substring(0, Math.max(0, Math.min(text.length(), maxWidth / 6)));
        }
        @Override public void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH, float alpha) { }
        @Override protected void pushPose(float x, float y, float scale) { }
        @Override protected void popPose() { }
        @Override public void scissor(int x0, int y0, int x1, int y1) { }
        @Override public void endScissor() { }
        @Override public void tooltip(List<String> lines, int x, int y) { }
    }

    private static SettingsPanel panel(SettingsModel model) {
        return new SettingsPanel(Themes.SLATE, null, 0, 0, model, "World", () -> { }, null);
    }

    private static void toggles(SettingsPanel panel, SettingsModel model, String prefix, int count) {
        for (int i = 0; i < count; i++) {
            boolean[] value = {true};
            panel.toggle(model.add(Setting.of(prefix + i, true, () -> value[0], v -> value[0] = v)),
                    "Toggle " + i, "Description " + i);
        }
    }

    private static SettingRowComponent heading(SettingsPanel panel, String id) {
        for (SettingsPanel.Tab tab : panel.tabs()) {
            for (SettingsPanel.Row row : tab.rows) {
                if (id.equals(row.section)) {
                    return row.built;
                }
            }
        }
        throw new AssertionError("no section " + id);
    }

    private static List<String> drawn(SettingsPanel panel) {
        Texts d = new Texts();
        panel.draw(d, -1, -1, 0F);
        return d.drawn;
    }

    /**
     * A rail entry scrolls the one list to its section instead of replacing it. The section lands
     * where the first heading sat, the rail lights it, a wheel back to the top lights the first again, and the last
     * section stays lit when the list ends before its heading reaches the top.
     */
    @Test
    void railEntriesScrollOneListAndTheLightFollows() {
        SettingsModel model = new SettingsModel();
        SettingsPanel panel = panel(model).tab("world", "World").section("terrain", "Terrain");
        toggles(panel, model, "t", 6);
        panel.section("water", "Water");
        toggles(panel, model, "w", 8);
        panel.section("air", "Air");
        toggles(panel, model, "a", 3);
        model.begin();
        panel.railSections(true);

        int listTop = heading(panel, "terrain").y;
        assertEquals("terrain", panel.shownSection());

        panel.scrollTo("water");
        assertEquals(listTop, heading(panel, "water").y);
        assertEquals("water", panel.shownSection());

        panel.mouseScrolled(110, 120, 100);
        panel.tick();
        assertEquals(listTop, heading(panel, "terrain").y);
        assertEquals("terrain", panel.shownSection());

        panel.scrollTo("air");
        assertTrue(heading(panel, "air").y > listTop, "the list ends before Air reaches the top");
        assertEquals("air", panel.shownSection());
    }

    /** The mod changes what the supplier returns; the next frame shows the new value, with no rebuild. */
    @Test
    void statusRowShowsTheValueOfEachFrame() {
        SettingsModel model = new SettingsModel();
        AtomicReference<String> state = new AtomicReference<>("Ready");
        SettingsPanel panel = panel(model).tab("world", "World").status("Generator", null, state::get);
        model.begin();
        assertTrue(drawn(panel).contains("Ready"));
        state.set("Busy");
        List<String> after = drawn(panel);
        assertTrue(after.contains("Busy"));
        assertTrue(!after.contains("Ready"));
    }

    /**
     * Short names keep the released 86 px rail; a name that would be cut widens it until the name shows whole and
     * the rows move right with it; a very long name stops at a bound that leaves the rows half the panel.
     */
    @Test
    void railWidensForANameThatWouldBeCut() {
        SettingsModel model = new SettingsModel();
        SettingsPanel panel = panel(model).tab("sound", "Sound").tab("video", "Video");
        toggles(panel, model, "s", 1);
        model.begin();
        assertEquals(SettingsPanel.RAIL, panel.rail().w);

        panel.tab("water", "Water and waves");
        toggles(panel, model, "w", 1);
        assertTrue(panel.rail().w > SettingsPanel.RAIL);
        assertTrue(drawn(panel).contains("Water and waves"));
        model.tab("water");
        panel.rebuildContent();
        SettingRowComponent row = panel.tabs().get(2).rows.get(0).built;
        assertTrue(row.x > panel.rail().x + panel.rail().w);

        panel.tab("long", "A name far too long for any rail of a settings page");
        toggles(panel, model, "l", 1);
        model.tab("long");
        panel.rebuildContent();
        SettingRowComponent last = panel.tabs().get(3).rows.get(0).built;
        assertTrue(last.w >= SettingsPanel.WIDTH / 2, "rows keep half the panel, got " + last.w);
    }

    /**
     * A switch above the rows: every row starts under it, and a wheel over the rows moves them while the switch stays
     * where it was put.
     */
    @Test
    void controlAboveTheRowsStaysWhileTheyScroll() {
        SettingsModel model = new SettingsModel();
        BaseComponent[] above = new BaseComponent[1];
        SettingsPanel panel = panel(model).tab("world", "World")
                .aboveRows(14, box -> above[0] = new ToggleComponent(box, "Mod on", true, on -> { }));
        toggles(panel, model, "t", 12);
        model.begin();
        drawn(panel);
        SettingRowComponent first = panel.tabs().get(0).rows.get(0).built;
        int switchY = above[0].y;
        assertTrue(first.y >= above[0].y + above[0].h, "the first row starts under the switch");
        int firstY = first.y;
        panel.mouseScrolled(first.x + 20, first.y + 40, -4);
        drawn(panel);
        assertTrue(panel.tabs().get(0).rows.get(0).built.y < firstY, "the rows moved up");
        assertEquals(switchY, above[0].y);
    }

    /** Title x of "Mod on" (above the rows), "Toggle 0" and "Toggle 1", from the first layout of one panel. */
    private static int[] titleXs(boolean lead) {
        SettingsModel model = new SettingsModel();
        boolean[] on = {true};
        SettingsPanel panel = panel(model).tab("world", "World")
                .aboveRowsToggle(model.add(Setting.of("on", true, () -> on[0], v -> on[0] = v)), "Mod on");
        toggles(panel, model, "t", 2);
        if (lead) {
            panel.lead(Icon.FLAME.glyph16(), 16);
        }
        model.begin();
        int[] x = {-1, -1, -1};
        Texts d = new Texts() {
            @Override protected void string(String text, int tx, int y, int argb) {
                if (text.equals("Mod on")) {
                    x[0] = tx;
                } else if (text.startsWith("Toggle ")) {
                    x[1 + text.charAt(7) - '0'] = tx;
                }
            }
        };
        panel.draw(d, -1, -1, 0F);
        return x;
    }

    /**
     * A toggle above the rows belongs to no tab (the first layout threw on the tab lookup). A pictured row below
     * moves its whole group's titles right by the slot, and leaves the row above, which is in no group, where it was.
     */
    @Test
    void rowAboveTheRowsBuildsBesideAPicturedGroup() {
        int[] plain = titleXs(false);
        int[] pictured = titleXs(true);
        assertEquals(pictured[1], pictured[2], "the group aligns on its widest slot");
        assertTrue(pictured[1] >= plain[1] + 16, "titles clear the 16 px slot");
        assertEquals(plain[0], pictured[0], "a row outside any group is not shifted");
    }

    /** The mod changes what the title supplier returns; the next frame draws the new title on the same row. */
    @Test
    void rowTitleFromASupplierChangesWithoutARebuild() {
        SettingsModel model = new SettingsModel();
        AtomicReference<String> title = new AtomicReference<>("Shadows");
        SettingsPanel panel = panel(model).tab("video", "Video");
        toggles(panel, model, "v", 1);
        panel.titleFrom(title::get);
        model.begin();
        SettingRowComponent row = panel.tabs().get(0).rows.get(0).built;
        assertTrue(drawn(panel).contains("Shadows"));
        title.set("Shadows (restart)");
        assertTrue(drawn(panel).contains("Shadows (restart)"));
        assertTrue(row == panel.tabs().get(0).rows.get(0).built, "the same row, not a rebuilt one");
    }

    @Test
    void rowDetailsFromASupplierShowTheTextOfTheMoment() {
        SettingsModel model = new SettingsModel();
        AtomicReference<String> details = new AtomicReference<>("Uses 2 GB");
        SettingsPanel panel = panel(model).tab("video", "Video");
        toggles(panel, model, "v", 1);
        panel.detailsFrom(details::get);
        model.begin();
        drawn(panel);
        SettingRowComponent row = panel.tabs().get(0).rows.get(0).built;
        assertTrue(row.tooltipAt(row.x + 4, row.y + 4).contains("Uses 2 GB"));
        details.set("Uses 4 GB");
        assertTrue(row.tooltipAt(row.x + 4, row.y + 4).contains("Uses 4 GB"));
    }

    /**
     * Round Earth's case: a three-option choice forced to a dropdown is one stop for the keyboard instead of three,
     * and resolutions forced to segments cut their long labels, each of which shows whole under the mouse.
     */
    @Test
    void forcedChoiceFormsAndCutSegmentLabels() {
        SettingsModel model = new SettingsModel();
        int[] quality = {0};
        int[] preset = {0};
        SettingsPanel panel = panel(model).tab("capture", "Capture")
                .choice(model.add(Setting.of("q", 0, () -> quality[0], v -> quality[0] = v)), "Quality", null,
                        "Auto", "Fast", "Fancy")
                .asDropdown()
                .choice(model.add(Setting.of("p", 0, () -> preset[0], v -> preset[0] = v)), "Size", null,
                        "Preset (512 x 512)", "Preset (1024 x 1024)", "Preset (2048 x 2048)", "Preset (4096 x 4096)")
                .asSegments();
        model.begin();
        drawn(panel);
        assertEquals(1, panel.tabs().get(0).rows.get(0).built.stops().size());
        SettingRowComponent sizes = panel.tabs().get(0).rows.get(1).built;
        assertEquals(4, sizes.stops().size());
        boolean whole = false;
        for (int x = sizes.x; x < sizes.x + sizes.w && !whole; x += 2) {
            for (int y = sizes.y; y < sizes.y + sizes.h && !whole; y++) {
                List<String> tip = panel.tooltipAt(x, y);
                whole = tip != null && tip.contains("Preset (2048 x 2048)");
            }
        }
        assertTrue(whole, "the cut third label shows whole in a tooltip");
    }

    /**
     * In game: a settings panel hosted in a window kept the details tip over the hovered row, because the window
     * did not pass the row's box up. The window draws its content from 4 px right of its edge and 18 px down (under
     * the title bar, see WindowPageTest), so the root must get the row's own box moved by that much.
     */
    @Test
    void aRowInAWindowKeepsItsBoxForTheTipAtTheRoot() {
        SettingsModel model = new SettingsModel();
        SettingsPanel panel = panel(model).tab("terrain", "Terrain");
        toggles(panel, model, "t", 2);
        panel.details("Carves tunnels under the surface");
        model.begin();
        WindowComponent window = new WindowComponent("test:settings-tip", panel, new Box("w", 30, 20, 0, 0));
        PanelComponent root = new PanelComponent(Themes.SLATE, null, 0, 0) {
            {
                add(window);
            }

            @Override
            public int width() {
                return 900;
            }

            @Override
            public int height() {
                return 600;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
        assertEquals(1F, window.scale(), "the window draws its content unscaled here");
        drawn(panel);
        SettingRowComponent row = panel.tabs().get(0).rows.get(1).built;
        int ox = window.x + 4;
        int oy = window.y + 18;
        Box avoid = root.tooltipAvoids(ox + row.x + 4, oy + row.y + 4);
        assertEquals(new Box("row", ox + row.x, oy + row.y, row.w, row.h), avoid);
    }

    /**
     * Round Earth: in two columns, the last row alone on its line has the second column empty beside it; the room it
     * offers the tip is that cell, where the second column's row sits on the line above, as tall as the lone row.
     */
    @Test
    void aLoneRowInTwoColumnsOffersTheEmptyCellBesideItToItsTip() {
        SettingsModel model = new SettingsModel();
        SettingsPanel panel = SettingsPanel.fullScreenThemed(FullScreen.Mode.EDGE_TO_EDGE, Themes.SLATE, null, 1600, 900,
                model, "World", () -> { }, null).columns(2, 420).tab("terrain", "Terrain");
        toggles(panel, model, "t", 3);
        panel.details("Carves tunnels under the surface");
        model.begin();
        panel.rebuildContent();
        drawn(panel);
        List<SettingsPanel.Row> rows = panel.tabs().get(0).rows;
        SettingRowComponent right = rows.get(1).built;
        SettingRowComponent lone = rows.get(2).built;
        assertEquals(rows.get(0).built.y, right.y, "two rows on the first line");
        assertTrue(lone.y > right.y, "the third row starts the second line");
        Box room = panel.tooltipRoom(lone.x + 4, lone.y + 4);
        assertEquals(right.x, room.x());
        assertEquals(lone.y, room.y());
        assertEquals(right.w, room.w());
        // nothing lies under the last line: at 900 px tall the free column runs far past the 27 px line
        assertTrue(room.h() > 600, "the room reaches down the empty column, it was " + room.h());
    }
}
