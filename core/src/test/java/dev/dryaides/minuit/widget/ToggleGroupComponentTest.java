package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.theme.FrameStyles;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.PressStyle;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.RasterDraw;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToggleGroupComponentTest {

    private final List<Set<Integer>> heard = new ArrayList<>();

    private ToggleGroupComponent group(ToggleGroupComponent.Mode mode, Set<Integer> on) {
        return new ToggleGroupComponent(new Box("", 0, 0, 90, 16), List.of("A", "B", "C"), mode, on, heard::add);
    }

    /** Item i spans x 30 i to 30 i + 30; a click in its middle. */
    private static void click(ToggleGroupComponent g, int i) {
        g.mouseClicked(30 * i + 15, 8, 0);
    }

    @Test
    void singleKeepsOneOnAndMayEmptyUnlessRequired() {
        ToggleGroupComponent g = group(ToggleGroupComponent.Mode.SINGLE, Set.of(0));
        click(g, 2);
        assertEquals(Set.of(2), g.on());
        click(g, 2);
        assertEquals(Set.of(), g.on());
        g.required(true);
        click(g, 1);
        click(g, 1);
        assertEquals(Set.of(1), g.on());
        assertEquals(List.of(Set.of(2), Set.of(), Set.of(1)), heard);
    }

    @Test
    void multipleTogglesEachItemAlone() {
        ToggleGroupComponent g = group(ToggleGroupComponent.Mode.MULTIPLE, Set.of(0));
        click(g, 1);
        click(g, 2);
        click(g, 0);
        assertEquals(Set.of(1, 2), g.on());
    }

    @Test
    void disabledItemIgnoresClicksAndLeavesTheKeyboardPath() {
        ToggleGroupComponent g = group(ToggleGroupComponent.Mode.MULTIPLE, Set.of());
        g.disabled(1, true, "Not here");
        click(g, 1);
        assertEquals(Set.of(), g.on());
        assertEquals(List.of(), heard);
        assertEquals(2, g.stops().size());
        g.stops().get(1).activate();
        assertEquals(Set.of(2), g.on());
    }

    @Test
    void silentSetInSingleKeepsOnlyOne() {
        ToggleGroupComponent g = group(ToggleGroupComponent.Mode.SINGLE, Set.of(1, 2));
        assertEquals(1, g.on().size());
        assertEquals(List.of(), heard);
    }

    /** In every family the mark changes pixels of the marked segment only (x 30 to 59), never its neighbours. */
    @Test
    void markerDrawsInsideTheMarkedSegmentOnly() {
        for (Theme theme : List.of(Themes.SLATE, Themes.VANILLA, Themes.MINIMALIST,
                new Theme("bubbly", dev.dryaides.minuit.internal.ThemeFiles.builtIn("cream", ThemeChoice.Variant.LIGHT),
                        FrameStyles.BUBBLY))) {
            ToggleGroupComponent plain = group(ToggleGroupComponent.Mode.SINGLE, Set.of(0));
            ToggleGroupComponent marked = group(ToggleGroupComponent.Mode.SINGLE, Set.of(0)).marked(() -> 1);
            RasterDraw a = new RasterDraw(90, 16);
            RasterDraw b = new RasterDraw(90, 16);
            plain.draw(a, theme, -1, -1, 0F);
            marked.draw(b, theme, -1, -1, 0F);
            int changed = 0;
            for (int i = 0; i < 90 * 16; i++) {
                if (a.pixels()[i] != b.pixels()[i]) {
                    int x = i % 90;
                    assertTrue(x >= 30 && x < 60, theme.id() + ": pixel changed at x " + x);
                    changed++;
                }
            }
            assertTrue(changed > 0, theme.id() + ": no mark drawn");
        }
    }

    /** Orbit's soft-key darkens in place (no lip, no press travel): every label of a joined row keeps one baseline. */
    @Test
    void orbitChosenSegmentLabelStaysOnTheRowBaseline() {
        Palette p = dev.dryaides.minuit.internal.ThemeFiles.builtIn("orbit", "sunside", ThemeChoice.Variant.DARK);
        int[] xs = {0, 30, 60, 90};
        int[] faces = {p.raised(), p.primary(), p.raised()};
        boolean[] chosen = {false, true, false};
        int[] shift = PressStyle.OVERLAP.row(new RasterDraw(90, 16), p, FrameStyles.ORBIT, xs, 0, 16, faces, chosen);
        assertEquals(List.of(0, 0, 0), List.of(shift[0], shift[1], shift[2]));
        assertEquals(16, PressStyle.faceHeight(FrameStyles.ORBIT, 16));
    }

    /** FILL tints the marked segment's face, so far more of its cell changes than a 1 px line, and nothing outside it. */
    @Test
    void fillMarkTintsTheMarkedFace() {
        Theme theme = new Theme("orbit", dev.dryaides.minuit.internal.ThemeFiles.builtIn("orbit", "sunside", ThemeChoice.Variant.DARK),
                FrameStyles.ORBIT);
        ToggleGroupComponent plain = group(ToggleGroupComponent.Mode.SINGLE, Set.of(0));
        ToggleGroupComponent filled = group(ToggleGroupComponent.Mode.SINGLE, Set.of(0)).marked(() -> 1)
                .markStyle(ToggleGroupComponent.MarkStyle.FILL);
        RasterDraw a = new RasterDraw(90, 16);
        RasterDraw b = new RasterDraw(90, 16);
        plain.draw(a, theme, -1, -1, 0F);
        filled.draw(b, theme, -1, -1, 0F);
        int changed = 0;
        for (int i = 0; i < 90 * 16; i++) {
            if (a.pixels()[i] != b.pixels()[i]) {
                int x = i % 90;
                assertTrue(x >= 29 && x <= 60, "pixel changed at x " + x);
                changed++;
            }
        }
        assertTrue(changed > 28 * 14 / 2, "only " + changed + " pixels tinted");
    }

    private static ToggleGroupComponent labelled(int width, String... labels) {
        return new ToggleGroupComponent(new Box("", 0, 0, width, 16), List.of(labels), ToggleGroupComponent.Mode.SINGLE,
                Set.of(0), s -> { });
    }

    /**
     * Font 6 px per char, labels drawn at 0.75 with 6 px of face padding: "Auto" needs 24 px, a digit 11. Seven equal
     * cells in 140 px are 20 px wide and cut "Auto" (18 px of ink in 14 px of room).
     */
    @Test
    void cutLabelGetsItsWidthFromTheCellsWithRoom() {
        ToggleGroupComponent g = labelled(140, "Auto", "0", "1", "2", "3", "4", "5");
        List<BaseComponent> cells = g.stops();
        int sum = 0;
        for (BaseComponent c : cells) {
            sum += c.w;
        }
        assertEquals(140, sum);
        assertTrue(cells.get(0).w >= 24, "Auto cell " + cells.get(0).w);
        for (int i = 2; i < 7; i++) {
            assertTrue(Math.abs(cells.get(i).w - cells.get(1).w) <= 1);
            assertEquals(cells.get(i - 1).x + cells.get(i - 1).w, cells.get(i).x);
        }
    }

    @Test
    void labelsThatFitKeepEqualCells() {
        List<BaseComponent> cells = labelled(90, "A", "B", "C").stops();
        assertEquals(List.of(30, 30, 30), List.of(cells.get(0).w, cells.get(1).w, cells.get(2).w));
    }
}
