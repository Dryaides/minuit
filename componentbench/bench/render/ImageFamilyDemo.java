package bench.render;

import dev.dryaides.minuit.widget.CheckboxComponent;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.ThemeFamily;
import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.ThemeFiles;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * A format 2 family from images drawn from greyscale art made here: metrics, control parts, hotbar marker, decor and
 * an animated sprite, rendered over its base style for the 3.0 family lots. Writes the pack and demo.png into outdir.
 */
public final class ImageFamilyDemo {
    private static final String NS = "imgdemo";
    private static final String FAMILY = "demo_sprites";

    private ImageFamilyDemo() {
    }

    public static void main(String[] args) throws Exception {
        String chroma = args.length > 0 ? args[0] : "stone";
        Path out = Path.of(args.length > 1 ? args[1] : "out/imgdemo");
        Path assets = Path.of(System.getProperty("bench.assets"));
        String mcJar = System.getProperty("bench.mcjar", "");
        Textures textures = new Textures(out.resolve("pack/assets"), mcJar);
        ImageFamily.install(new BenchImages(textures));
        Path dir = out.resolve("pack/assets/" + NS + "/minuit/themes/" + FAMILY);
        Path sprites = dir.resolve("sprites");
        Files.createDirectories(sprites);

        // frame_dark / face / frame_light along the grey: 0 dark rim, 128 face, 255 light rim
        bevel(sprites.resolve("button.png"), 8, 8, 2);
        bevel(sprites.resolve("tab.png"), 8, 8, 2);
        bevel(sprites.resolve("tab_selected.png"), 8, 8, 3);
        box(sprites.resolve("checkbox.png"), 9, false);
        box(sprites.resolve("checkbox_on.png"), 9, true);
        box(sprites.resolve("radio.png"), 9, false);
        box(sprites.resolve("radio_on.png"), 9, true);
        bevel(sprites.resolve("toggle_knob.png"), 8, 8, 1);
        bevel(sprites.resolve("scroller_thumb.png"), 4, 6, 1);
        bevel(sprites.resolve("bar.png"), 6, 6, 1);
        bevel(sprites.resolve("bar_fill.png"), 6, 6, 1);
        ring(sprites.resolve("hotbar_selection.png"), 24, 24);
        leaf(sprites.resolve("corner_tl.png"), false, false);
        leaf(sprites.resolve("corner_tr.png"), true, false);
        leaf(sprites.resolve("corner_bl.png"), false, true);
        leaf(sprites.resolve("corner_br.png"), true, true);
        bevel(sprites.resolve("banner.png"), 60, 14, 2);
        pulse(sprites.resolve("knob.png"), 4);

        String map = "{\"map\": [\"frame_dark\", \"face\", \"frame_light\"]}";
        String json = "{\"style\": \"slate\", \"order\": 900, \"chromas\": [\"" + chroma + "\"],\n"
                + " \"sprites\": {\"format\": 2, \"folder\": \"sprites\",\n"
                + "  \"metrics\": {\"corner\": 0, \"buttonCorner\": 0, \"tabGap\": -2, \"scrollerGap\": 1, \"pressTravel\": 2},\n"
                + "  \"parts\": {\n"
                + "   \"button\": {\"inset\": 2, \"tint\": " + map + "},\n"
                + "   \"tab\": {\"inset\": 2, \"tint\": {\"map\": [\"frame_dark\", \"raised\", \"frame_light\"]}},\n"
                + "   \"tab_selected\": {\"inset\": 3, \"tint\": {\"map\": [\"frame_dark\", \"primary\", \"frame_light\"]}},\n"
                + "   \"checkbox\": {\"inset\": 2, \"fill\": \"stretch\", \"tint\": {\"map\": [\"frame_dark\", \"well\", \"accent\"]}},\n"
                + "   \"checkbox_on\": {\"inset\": 2, \"fill\": \"stretch\", \"tint\": {\"map\": [\"frame_dark\", \"well\", \"accent\"]}},\n"
                + "   \"radio\": {\"inset\": 2, \"fill\": \"stretch\", \"tint\": {\"map\": [\"frame_dark\", \"well\", \"accent\"]}},\n"
                + "   \"radio_on\": {\"inset\": 2, \"fill\": \"stretch\", \"tint\": {\"map\": [\"frame_dark\", \"well\", \"accent\"]}},\n"
                + "   \"toggle_knob\": {\"inset\": 1, \"tint\": " + map + "},\n"
                + "   \"scroller_thumb\": {\"inset\": 1, \"tint\": {\"map\": [\"frame_dark\", \"text_soft\", \"frame_light\"]}},\n"
                + "   \"bar\": {\"inset\": 1, \"tint\": {\"map\": [\"frame_dark\", \"well\", \"well_edge\"]}},\n"
                + "   \"bar_fill\": {\"inset\": 1, \"tint\": " + map + "},\n"
                + "   \"hotbar_selection\": {\"inset\": 4, \"outset\": {\"top\": 3, \"left\": 3, \"right\": 3, \"bottom\": 3},"
                + " \"tint\": {\"map\": [\"good\", \"accent\", \"frame_light\"]}},\n"
                + "   \"corner_tl\": {\"outset\": 2, \"tint\": {\"multiply\": \"good\"}},\n"
                + "   \"corner_tr\": {\"outset\": 2, \"tint\": {\"multiply\": \"good\"}},\n"
                + "   \"corner_bl\": {\"outset\": 2, \"tint\": {\"multiply\": \"good\"}},\n"
                + "   \"corner_br\": {\"outset\": 2, \"tint\": {\"multiply\": \"good\"}},\n"
                + "   \"banner\": {\"inset\": 2, \"outset\": {\"top\": 4}, \"tint\": {\"map\": [\"frame_dark\", \"warn\", \"frame_light\"]}},\n"
                + "   \"knob\": {\"frames\": 4, \"frametime\": 150, \"tint\": {\"multiply\": \"accent\"}}}}}\n";
        Files.writeString(dir.resolve("family.json"), json, StandardCharsets.UTF_8);

        List<ThemeFiles.Entry> entries = new ArrayList<>(ThemeFiles.fromDirectory(dir.getParent().getParent(), NS));
        String chromaText = Files.readString(assets.resolve("minuit/minuit/chromas/" + chroma + ".json"), StandardCharsets.UTF_8);
        entries.add(new ThemeFiles.Entry("minuit:minuit/chromas/" + chroma + ".json", "minuit", "chromas/" + chroma + ".json", chromaText));
        List<ThemeFamily> loaded = ThemeFiles.assemble(entries, m -> System.err.println("theme file: " + m));
        FrameStyle image = loaded.stream().filter(f -> f.id().equals(FAMILY)).findFirst().orElseThrow().frame();
        Palette p = ThemeFiles.builtIn(chroma, ThemeChoice.Variant.LIGHT);
        FrameStyle base = ((ImageFamily) image).base();

        BenchFont font = new BenchFont(mcJar);
        BufferedImage a = render(base, p, font, textures);
        BufferedImage b = render(image, p, font, textures);
        BufferedImage both = new BufferedImage(a.getWidth(), a.getHeight() * 2 + 4, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = both.createGraphics();
        g.drawImage(a, 0, 0, null);
        g.drawImage(b, 0, a.getHeight() + 4, null);
        g.dispose();
        write(out.resolve("demo.png"), both, 3);
        System.out.println("base style above, " + FAMILY + " below: " + out.resolve("demo.png"));
    }

    /** One row of every lot's part: panel with decor and banner, tabs, checkboxes, radios, knob, scroller, bars, hotbar. */
    private static BufferedImage render(FrameStyle s, Palette p, BenchFont font, Textures textures) {
        BufferedImage img = new BufferedImage(420, 90, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x808080));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.dispose();
        BenchDraw d = new BenchDraw(img, 1, font, textures);
        s.panel(d, p, 6, 10, 100, 70);
        s.header(d, p, 9, 13, 94, 14);
        s.button(d, p, 14, 50, 60, 20, dev.dryaides.minuit.widget.ButtonComponent.Role.SECONDARY, p.raised(), Shapes.Relief.RAISED);
        s.tab(d, p, 116, 8, 40, 16, true, false);
        s.tab(d, p, 154, 10, 40, 14, false, false);
        s.tab(d, p, 192, 10, 40, 14, false, true);
        s.checkbox(d, p, 116, 32, 11, CheckboxComponent.State.OFF, false, true);
        s.checkbox(d, p, 130, 32, 11, CheckboxComponent.State.ON, false, true);
        s.checkbox(d, p, 144, 32, 11, CheckboxComponent.State.ON, true, false);
        s.radio(d, p, 160, 32, 11, false, false, true);
        s.radio(d, p, 174, 32, 11, true, false, true);
        s.track(d, p, 192, 33, 18, 10, p.accent());
        s.toggleKnob(d, p, 201, 34, p.raised(), true, false);
        s.knob(d, p, 218, 33, false);
        s.scroller(d, p, 236, 8, 44, 14, 16, false);
        s.bar(d, p, 116, 52, 110, 8, 0.6F, p.accent());
        s.bar(d, p, 116, 64, 110, 8, 0.3F, p.good(), 0.55F, p.bad());
        s.hotbar(d, p, 232, 60);
        s.hotbarSelection(d, p, 232 + 2 + 2 * 20, 62);
        d.finish();
        return img;
    }

    // ---- greyscale art: 0 runs to the first map stop, 255 to the last ----

    private static int grey(int v, int a) {
        return a << 24 | v << 16 | v << 8 | v;
    }

    private static void bevel(Path file, int w, int h, int rim) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean outer = x == 0 || y == 0 || x == w - 1 || y == h - 1;
                boolean light = x < rim || y < rim;
                boolean dark = x >= w - rim || y >= h - rim;
                img.setRGB(x, y, grey(outer ? 0 : light ? 255 : dark ? 40 : 128, 255));
            }
        }
        ImageIO.write(img, "png", file.toFile());
    }

    private static void box(Path file, int side, boolean on) throws Exception {
        BufferedImage img = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < side; y++) {
            for (int x = 0; x < side; x++) {
                boolean rim = x == 0 || y == 0 || x == side - 1 || y == side - 1;
                boolean mark = on && x >= 3 && y >= 3 && x < side - 3 && y < side - 3;
                img.setRGB(x, y, grey(rim ? 0 : mark ? 255 : 128, 255));
            }
        }
        ImageIO.write(img, "png", file.toFile());
    }

    /** A wreath: a ring of leaves two pixels thick, every third pixel a light berry. */
    private static void ring(Path file, int w, int h) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int edge = Math.min(Math.min(x, y), Math.min(w - 1 - x, h - 1 - y));
                if (edge < 2) {
                    img.setRGB(x, y, grey((x + y) % 3 == 0 ? 255 : 30, 255));
                } else if (edge == 2) {
                    img.setRGB(x, y, grey(128, 160));
                }
            }
        }
        ImageIO.write(img, "png", file.toFile());
    }

    /** A 9 x 9 corner bracket, its long arms along the panel's edges. */
    private static void leaf(Path file, boolean flipX, boolean flipY) throws Exception {
        BufferedImage img = new BufferedImage(9, 9, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 9; y++) {
            for (int x = 0; x < 9; x++) {
                boolean arm = x < 2 || y < 2 || (x == y && x < 5);
                if (arm && x + y < 11) {
                    img.setRGB(flipX ? 8 - x : x, flipY ? 8 - y : y, grey(x + y < 3 ? 255 : 200, 255));
                }
            }
        }
        ImageIO.write(img, "png", file.toFile());
    }

    /** A 7 x 8 knob in four frames, its glow growing then the cycle restarting. */
    private static void pulse(Path file, int frames) throws Exception {
        BufferedImage img = new BufferedImage(7, 8 * frames, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < frames; f++) {
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 7; x++) {
                    int v = 120 + f * 40;
                    img.setRGB(x, f * 8 + y, grey(x == 0 || y == 0 || x == 6 || y == 7 ? 60 : v, 255));
                }
            }
        }
        ImageIO.write(img, "png", file.toFile());
    }

    private static void write(Path file, BufferedImage img, int scale) throws Exception {
        BufferedImage big = new BufferedImage(img.getWidth() * scale, img.getHeight() * scale, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = big.createGraphics();
        g.drawImage(img, 0, 0, big.getWidth(), big.getHeight(), null);
        g.dispose();
        ImageIO.write(big, "png", file.toFile());
    }
}
