package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.theme.Themes;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Rule (TODO, "icon sizes"): a place keeps its size in GUI px (9 in a thin
 * row, 16 in an icon place, or the iconSize the mod set) and a finer picture is drawn into it from its full source
 * with every screen pixel the place has: at GUI scale 4, a 16 GUI px place is 64 screen pixels.
 */
class IconNoCapTest {
    private static final class Recorder extends Draw {
        final List<Float> scales = new ArrayList<>();

        float scale() {
            float s = 1F;
            for (float f : this.scales) {
                s *= f;
            }
            return s;
        }

        @Override
        public int guiScale() {
            return 4;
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

        int screenSide = -1;
        int sourceSide = -1;

        @Override
        public void image(String texture, int x, int y, int w, int h, int texW, int texH, float alpha) {
            this.screenSide = Math.round(w * scale() * guiScale());
            this.sourceSide = texW;
        }

        @Override
        protected void pushPose(float x, float y, float scale) {
            this.scales.add(scale);
        }

        @Override
        protected void popPose() {
            this.scales.remove(this.scales.size() - 1);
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

    private static PanelComponent panel() {
        return new PanelComponent(Themes.MINIMALIST, null, 0, 0) {
            @Override
            public int width() {
                return 200;
            }

            @Override
            public int height() {
                return 200;
            }

            @Override
            protected void drawBackground(Draw d, int mx, int my) {
            }
        };
    }

    private static Recorder tab(int pixels) {
        Recorder d = new Recorder();
        new TabsComponent(new Box("t", 0, 0, 200, 28), List.of("Home", "Shop"), 1, i -> { })
                .icon(0, IconArt.texture("mymod:textures/gui/face.png", pixels))
                .iconSize(16)
                .render(d, Themes.MINIMALIST, -1, -1, false);
        return d;
    }

    /** A 64x64 picture in a 16 GUI px tab icon at GUI scale 4: 64 screen pixels, drawn from the whole 64 px source. */
    @Test
    void sixtyFourPxPictureFillsASixteenPxPlaceAtFullResolution() {
        Recorder d = tab(64);
        assertEquals(64, d.screenSide);
        assertEquals(64, d.sourceSide);
    }

    /** A 48x48 picture in the same 16 GUI px place still takes all 64 screen pixels, not 48 (one whole step). */
    @Test
    void fortyEightPxPictureFillsTheWholePlace() {
        assertEquals(64, tab(48).screenSide);
    }

    /** A 14 px breadcrumb: the place is 9 GUI px (36 screen px) unless the mod sets iconSize 12 (48), source whole. */
    @Test
    void thinRowPlaceIsNineUnlessTheModSetsIconSize() {
        for (int[] c : new int[][] {{0, 36}, {12, 48}}) {
            Recorder d = new Recorder();
            BreadcrumbComponent bar = new BreadcrumbComponent(new Box("b", 0, 0, 200, 14), panel(), i -> { })
                    .crumbs(List.of(BreadcrumbComponent.Crumb.of("Home").icon(IconArt.texture("mymod:textures/gui/face.png", 64)),
                            BreadcrumbComponent.Crumb.of("Shop")));
            if (c[0] > 0) {
                bar.iconSize(c[0]);
            }
            bar.render(d, Themes.MINIMALIST, -1, -1, false);
            assertEquals(14, bar.h);
            assertEquals(c[1], d.screenSide);
            assertEquals(64, d.sourceSide);
        }
    }
}
