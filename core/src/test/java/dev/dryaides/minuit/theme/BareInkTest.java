package dev.dryaides.minuit.theme;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.widget.BarListComponent;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.internal.ThemeFiles;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BareInkTest {

    private static final class Inks extends Draw {
        final List<Integer> inks = new ArrayList<>();

        @Override
        protected void rect(int x0, int y0, int x1, int y1, int argb) {
        }

        @Override
        protected void string(String text, int x, int y, int argb) {
            this.inks.add(argb);
        }

        @Override
        public int width(String text) {
            return 6 * text.length();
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
        public void tooltip(List<String> lines, int x, int y) {
        }
    }

    /**
     * A bare bar list inside a light window drew the HUD's white text, barely
     * readable on the window. WCAG 1.4.3 asks 4.5:1 of body text, the ratio labels are held to on their own
     * face; a palette whose body text ships under it on its face is held to that, as the face tests do.
     */
    @Test
    void bareTextInAWindowReadsOnTheWindowFaceInEveryChroma() throws Exception {
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(
                Path.of("src/main/resources/assets/minuit/minuit"), "minuit"), s -> { }));
        List<String> short_ = new ArrayList<>();
        for (ThemeFamily family : Themes.families(null)) {
            for (ThemeFamily.Chroma chroma : family.chromas()) {
                for (ThemeChoice.Variant variant : new ThemeChoice.Variant[] {ThemeChoice.Variant.LIGHT,
                        ThemeChoice.Variant.DARK}) {
                    if (!chroma.has(variant)) {
                        continue;
                    }
                    Palette p = chroma.palette(variant);
                    Theme theme = new Theme("t", p, family.frame());
                    BarListComponent bars = new BarListComponent(new Box("b", 8, 8, 120, 30))
                            .row("FUEL").row("LOX").valueFormat(0, f -> Math.round(f * 100) + "%").bare(true);
                    bars.set(0, 0.6).set(1, 0.3);
                    PanelComponent window = new PanelComponent(theme, (k, a) -> k, 0, 0) {
                        {
                            add(bars);
                        }

                        @Override
                        public int width() {
                            return 140;
                        }

                        @Override
                        public int height() {
                            return 50;
                        }

                        @Override
                        protected void drawBackground(Draw d, int mx, int my) {
                            this.theme.frame().panel(d, this.theme.palette(), 0, 0, 140, 50);
                        }
                    };
                    Inks d = new Inks();
                    window.draw(d, -100, -100, 0F);
                    int face = FaceStyle.face(family.frame(), p) | 0xFF000000;
                    double bar = Math.min(4.5, Shapes.contrast(p.text() | 0xFF000000, face)) - 0.005;
                    String at = family.id() + "." + chroma.id() + "." + variant;
                    assertFalse(d.inks.isEmpty(), at + ": no text drawn");
                    for (int ink : d.inks) {
                        double r = Shapes.contrast(ink | 0xFF000000, face);
                        if ((ink >>> 24) != 0xFF || r < bar) {
                            short_.add(at + String.format(": %08X at %.2f", ink, r));
                        }
                    }
                }
            }
        }
        assertTrue(short_.isEmpty(), String.join(", ", short_));
    }
}
