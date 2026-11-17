package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.ThemeFiles;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FaceStyleTest {

    /** WCAG 2 relative luminance, written from the spec rather than taken from the kit. */
    private static double luminance(int argb) {
        double sum = 0;
        double[] weight = {0.2126, 0.7152, 0.0722};
        for (int i = 0; i < 3; i++) {
            double v = (argb >> (16 - 8 * i) & 0xFF) / 255.0;
            sum += weight[i] * (v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4));
        }
        return sum;
    }

    private static double ratio(int a, int b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    /** {@code rgb} at {@code alpha} over the opaque {@code under}. */
    private static int over(int rgb, double alpha, int under) {
        int out = 0xFF000000;
        for (int s = 0; s <= 16; s += 8) {
            out |= (int) Math.round((rgb >> s & 0xFF) * alpha + (under >> s & 0xFF) * (1 - alpha)) << s;
        }
        return out;
    }

    /** White under minuit's flat black dim at {@code percent}. */
    private static int whiteDimmed(int percent) {
        return over(0, Math.round(255 * percent / 100F) / 255.0, 0xFFFFFFFF);
    }

    private static double worst(int text, int face, double alpha, int bright) {
        return Math.min(ratio(text, over(face, alpha, bright)), ratio(text, over(face, alpha, 0xFF000000)));
    }

    /**
     * WCAG 1.4.11 (3:1, the faint target): a disabled row's text reads on the full-screen face of every shipped family
     * and chroma at the default pair (opacity 80, dim 75), on a white sky under the dim and on black. A palette whose
     * disabled text ships under 3:1 on its opaque face is held to its own ratio.
     */
    @Test
    void disabledTextReadsOnTheFaceAtTheDefaults() throws Exception {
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
                    Palette base = chroma.palette(variant);
                    int face = FaceStyle.face(family.frame(), base);
                    double bar = Math.min(3, ratio(base.disabledText(), face | 0xFF000000)) - 0.005;
                    Palette p = new Theme("t", base, family.frame()).withFace(0.8F, 75).palette();
                    double alpha = Math.round((face >>> 24) * 0.8F) / 255.0;
                    double r = worst(p.disabledText(), face, alpha, whiteDimmed(75));
                    if (r < bar) {
                        short_.add(family.id() + "." + chroma.id() + "." + variant + ": " + String.format("%.2f", r));
                    }
                }
            }
        }
        assertTrue(short_.isEmpty(), String.join(", ", short_));
    }

    /**
     * WCAG 1.4.3 (4.5:1 for body text): TEXT and TEXT_SOFT read on the full-screen face of every shipped family and
     * chroma at the default pair (opacity 80, dim 75) and over the whole safe corner (opacity 60 and up with dim 35
     * and up, read off the floor table), on the brightest backdrop (a white sky under the dim) and the darkest
     * (black). A palette that ships under 4.5:1 on its opaque face is held to its own ratio. Elsewhere the inks are
     * best effort: never worse than the palette's own. Writes the lowest safe opacity per dim to the floor note.
     */
    @Test
    void softTextReadsOnTheFace() throws Exception {
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(
                Path.of("src/main/resources/assets/minuit/minuit"), "minuit"), s -> { }));
        List<ThemeFamily> families = Themes.families(null);
        assertFalse(families.isEmpty());
        List<String> short_ = new ArrayList<>();
        int[] floorByDim = new int[21];
        for (ThemeFamily family : families) {
            for (ThemeFamily.Chroma chroma : family.chromas()) {
                for (ThemeChoice.Variant variant : new ThemeChoice.Variant[] {ThemeChoice.Variant.LIGHT,
                        ThemeChoice.Variant.DARK}) {
                    if (!chroma.has(variant)) {
                        continue;
                    }
                    Palette base = chroma.palette(variant);
                    int face = FaceStyle.face(family.frame(), base);
                    double own = Math.min(ratio(base.textSoft(), face | 0xFF000000), ratio(base.text(), face | 0xFF000000));
                    double bar = Math.min(4.5, own) - 0.005;
                    String name = family.id() + "." + chroma.id() + "." + variant;
                    Theme theme = new Theme("t", base, family.frame());
                    for (int dim = 0; dim <= 100; dim += 5) {
                        for (int percent = 0; percent < 100; percent += 5) {
                            Palette p = theme.withFace(percent / 100F, dim).palette();
                            double alpha = Math.round((face >>> 24) * (percent / 100F)) / 255.0;
                            int white = whiteDimmed(dim);
                            for (int[] role : new int[][] {{p.text(), base.text()}, {p.textSoft(), base.textSoft()}}) {
                                double r = worst(role[0], face, alpha, white);
                                boolean safe = percent == 80 && dim == 75 || percent >= 60 && dim >= 35;
                                // The kit blends through float mixes; at a face of 13/255 that moves a ratio by 0.02.
                                if (safe ? r < bar : r < worst(role[1], face, alpha, white) - 0.05) {
                                    short_.add(name + " at " + percent + " dim " + dim + ": " + String.format("%.2f", r)
                                            + " own " + String.format("%.2f", worst(role[1], face, alpha, white)));
                                }
                            }
                        }
                    }
                    for (int d = 0; d <= 20; d++) {
                        int floor = 100;
                        for (int percent = 95; percent >= 5; percent -= 5) {
                            Palette p = FaceStyle.palette(base, family.frame(), percent / 100F, d * 5);
                            double alpha = (face >>> 24) / 255.0 * percent / 100.0;
                            if (Math.min(worst(p.text(), face, alpha, whiteDimmed(d * 5)),
                                    worst(p.textSoft(), face, alpha, whiteDimmed(d * 5))) < bar) {
                                break;
                            }
                            floor = percent;
                        }
                        floorByDim[d] = Math.max(floorByDim[d], floor);
                    }
                }
            }
        }
        StringBuilder floors = new StringBuilder("| dim % | lowest opacity % where every built-in palette keeps TEXT and TEXT_SOFT at min(4.5, own) |\n|---|---|\n");
        for (int d = 0; d <= 20; d++) {
            floors.append("| ").append(d * 5).append(" | ").append(floorByDim[d]).append(" |").append('\n');
        }
        System.out.print(floors);
        Path note = Path.of("../../../_temp/v21");
        if (java.nio.file.Files.isDirectory(note)) {
            java.nio.file.Files.writeString(note.resolve("face-opacity-floor-by-dim.md"), "# Face opacity floor by dim"
                    + System.lineSeparator() + System.lineSeparator() + "Written by FaceStyleTest." + System.lineSeparator()
                    + System.lineSeparator() + floors);
        }
        assertTrue(short_.isEmpty(), String.join("\n", short_));
    }
}
