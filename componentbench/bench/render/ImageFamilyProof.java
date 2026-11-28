package bench.render;

import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.FrameStyles;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.ThemeFamily;
import dev.dryaides.minuit.internal.FamilySeed;
import dev.dryaides.minuit.internal.FamilySeed.Part;
import dev.dryaides.minuit.internal.ImageFamily;
import dev.dryaides.minuit.internal.ImageSource;
import dev.dryaides.minuit.internal.ThemeFiles;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Exports a code family's parts to nine-slice PNGs and a family.json, loads them back through ThemeFiles as a family
 * drawn from images, and counts the pixels where the two draw differently.
 * Args: family chroma light|dark outDir.
 */
public final class ImageFamilyProof {
    private static final String NS = "imgproof";

    /** Paints with the bench's own Draw, which has the game's textures, so a family that borrows them cuts too. */
    static final FamilySeed.Canvas BENCH = (w, h, painter) -> {
        BufferedImage canvas = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        BenchDraw d = new BenchDraw(canvas, 1, null, null);
        painter.accept(d);
        d.finish();
        return canvas.getRGB(0, 0, w, h, null, 0, w);
    };

    public static void main(String[] args) throws Exception {
        String family = args[0];
        String chroma = args[1];
        ThemeChoice.Variant variant = "dark".equals(args[2]) ? ThemeChoice.Variant.DARK : ThemeChoice.Variant.LIGHT;
        Path out = Path.of(args[3]);
        FrameStyle code = FrameStyles.byName(family);
        Palette p = ThemeFiles.builtIn(chroma, variant);
        Path assets = Path.of(System.getProperty("bench.assets"));
        String mcJar = System.getProperty("bench.mcjar", "");
        BenchFont font = new BenchFont(mcJar);
        Textures textures = new Textures(out.resolve("pack/assets"), mcJar);
        ImageFamily.install(new BenchImages(textures));

        List<Part> parts = FamilySeed.parts(p);
        String imgFamily = family + "_img";
        Path dir = out.resolve("pack/assets/" + NS + "/minuit/themes/" + imgFamily);
        Files.createDirectories(dir.resolve("sprites"));
        StringBuilder json = new StringBuilder();
        json.append("{\"style\": \"").append(family).append("\", \"order\": 900, \"chromas\": [\"").append(chroma)
                .append("\"],\n \"sprites\": {\"folder\": \"sprites\", \"parts\": {");
        boolean first = true;
        for (Part part : parts) {
            String entry = export(code, p, part, dir.resolve("sprites/" + part.name() + ".png"));
            json.append(first ? "\n" : ",\n").append("   \"").append(part.name()).append("\": ").append(entry);
            first = false;
        }
        json.append("}}}\n");
        Files.writeString(dir.resolve("family.json"), json, StandardCharsets.UTF_8);

        // load back the way a resource reload does: the family file and the chroma it names
        List<ThemeFiles.Entry> entries = new ArrayList<>(ThemeFiles.fromDirectory(dir.getParent().getParent(), NS));
        String chromaText = Files.readString(assets.resolve("minuit/minuit/chromas/" + chroma + ".json"), StandardCharsets.UTF_8);
        entries.add(new ThemeFiles.Entry("minuit:minuit/chromas/" + chroma + ".json", "minuit", "chromas/" + chroma + ".json", chromaText));
        List<ThemeFamily> loaded = ThemeFiles.assemble(entries, m -> System.err.println("theme file: " + m));
        FrameStyle image = loaded.stream().filter(f -> f.id().equals(imgFamily)).findFirst().orElseThrow().frame();
        if (!(image instanceof ImageFamily)) {
            throw new IllegalStateException("family.json did not load as a family from images");
        }

        // every part at sizes other than the exported one, then the button calls with their bleed
        List<FamilySeed.Painter> cases = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int[][] sizes = {{40, 40}, {23, 17}, {61, 30}, {12, 9}, {97, 22}};
        for (Part part : parts) {
            int[][] these = part.fixed() ? new int[][]{{part.w(), part.h()}} : sizes;
            for (int[] s : these) {
                cases.add((st, d, pp, x, y, w, h) -> part.painter().paint(st, d, pp, x, y, s[0], s[1]));
                labels.add(part.name() + " " + s[0] + "x" + s[1]);
            }
        }
        for (int[] s : new int[][]{{50, 20}, {80, 16}, {31, 14}}) {
            cases.add((st, d, pp, x, y, w, h) -> st.button(d, pp, x, y, s[0], s[1], null, pp.raised(), Shapes.Relief.RAISED));
            labels.add("button() raised " + s[0] + "x" + s[1]);
            cases.add((st, d, pp, x, y, w, h) -> st.button(d, pp, x, y, s[0], s[1], null, pp.primary(), Shapes.Relief.PRESSED));
            labels.add("button() primary pressed " + s[0] + "x" + s[1]);
            cases.add((st, d, pp, x, y, w, h) -> st.button(d, pp, x, y, s[0], s[1], null,
                    Shapes.mix(pp.raised(), pp.raisedHover(), 0.5F), Shapes.Relief.RAISED));
            labels.add("button() mid-hover " + s[0] + "x" + s[1]);
        }
        int cell = 120;
        int cols = 8;
        int rows = (cases.size() + cols - 1) / cols;
        BufferedImage a = sheet(cols * cell, rows * 60, cases, code, p, font, textures, cell, cols);
        int before = textures.gets;
        BufferedImage b = sheet(cols * cell, rows * 60, cases, image, p, font, textures, cell, cols);
        int spriteBlits = textures.gets - before;
        BufferedImage diff = new BufferedImage(a.getWidth(), a.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Map<String, Integer> perCase = new LinkedHashMap<>();
        int total = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                int ca = a.getRGB(x, y);
                int cb = b.getRGB(x, y);
                boolean same = ca == cb;
                diff.setRGB(x, y, same ? (0x40000000 | (ca & 0xFFFFFF)) : 0xFFFF0000);
                if (!same) {
                    total++;
                    int i = (y / 60) * cols + x / cell;
                    perCase.merge(labels.get(i), 1, Integer::sum);
                }
            }
        }
        write(out.resolve("code_" + family + "_" + chroma + "_" + args[2] + ".png"), a, 3);
        write(out.resolve("image_" + family + "_" + chroma + "_" + args[2] + ".png"), b, 3);
        write(out.resolve("diff_" + family + "_" + chroma + "_" + args[2] + ".png"), diff, 3);
        StringBuilder report = new StringBuilder();
        report.append(family).append(' ').append(chroma).append(' ').append(args[2]).append(": ").append(parts.size())
                .append(" sprites, ").append(cases.size()).append(" cases, ").append(spriteBlits).append(" sprite blits, ").append(total).append(" px differ\n");
        perCase.forEach((k, v) -> report.append("  ").append(k).append(": ").append(v).append(" px\n"));
        Files.writeString(out.resolve("diff_" + family + "_" + chroma + "_" + args[2] + ".txt"), report, StandardCharsets.UTF_8);
        System.out.print(report);
        tinted(family, dir, textures, font, out, assets);
        if (!textures.missing.isEmpty()) {
            System.out.println("missing textures: " + textures.missing);
        }
    }

    /**
     * The tint path for the eye: the exported idle button and panel turned grey, mapped through
     * {@code frame_dark, face, frame_light} and {@code frame_dark, surface, frame_light}, worn by three chromas.
     */
    private static void tinted(String family, Path exported, Textures textures, BenchFont font, Path out, Path assets)
            throws Exception {
        String id = family + "_grey";
        Path dir = exported.resolveSibling(id);
        Files.createDirectories(dir.resolve("sprites"));
        for (String[] pair : new String[][]{{"button.raised", "button"}, {"panel", "panel"}}) {
            BufferedImage src = ImageIO.read(exported.resolve("sprites/" + pair[0] + ".png").toFile());
            int w = src.getWidth();
            int h = src.getHeight();
            ImageSource.Pixels grey = FamilySeed.grey(new ImageSource.Pixels(w, h, src.getRGB(0, 0, w, h, null, 0, w)));
            ImageIO.write(image(grey), "png", dir.resolve("sprites/" + pair[1] + ".png").toFile());
        }
        String exportedJson = Files.readString(exported.resolve("family.json"), StandardCharsets.UTF_8);
        String buttonInset = entry(exportedJson, "button.raised");
        String panelInset = entry(exportedJson, "panel");
        Files.writeString(dir.resolve("family.json"), "{\"style\": \"" + family + "\", \"order\": 901,\n \"sprites\": {\"parts\": {\n"
                + "   \"button\": " + withTint(buttonInset, "[\"frame_dark\", \"face\", \"frame_light\"]") + ",\n"
                + "   \"panel\": " + withTint(panelInset, "[\"frame_dark\", \"surface\", \"frame_light\"]")
                + "}}}\n", StandardCharsets.UTF_8);
        List<ThemeFiles.Entry> entries = new ArrayList<>(ThemeFiles.fromDirectory(dir.getParent().getParent(), NS));
        String[] chromas = {"bedrock", "teal", "lilac"};
        for (String c : chromas) {
            entries.add(new ThemeFiles.Entry(c, "minuit", "chromas/" + c + ".json",
                    Files.readString(assets.resolve("minuit/minuit/chromas/" + c + ".json"), StandardCharsets.UTF_8)));
        }
        FrameStyle grey = ThemeFiles.assemble(entries, m -> System.err.println("theme file: " + m)).stream()
                .filter(f -> f.id().equals(id)).findFirst().orElseThrow().frame();
        BufferedImage img = new BufferedImage(3 * 200, 70, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x808080));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.dispose();
        BenchDraw d = new BenchDraw(img, 1, font, textures);
        for (int i = 0; i < chromas.length; i++) {
            Palette p = ThemeFiles.builtIn(chromas[i], ThemeChoice.Variant.LIGHT);
            int x = i * 200 + 6;
            grey.panel(d, p, x, 6, 188, 58);
            int[] faces = {p.raised(), p.primary(), p.destructive(), p.disabled()};
            for (int k = 0; k < faces.length; k++) {
                grey.button(d, p, x + 6 + k * 45, 20, 40, 16, null, faces[k], Shapes.Relief.RAISED);
            }
        }
        d.finish();
        write(out.resolve("tinted_" + family + ".png"), img, 3);
    }

    private static String withTint(String entry, String stops) {
        return entry.substring(0, entry.length() - 1) + ", \"tint\": {\"map\": " + stops + "}}";
    }

    /** The json object written for {@code name} in an exported family.json. */
    private static String entry(String json, String name) {
        int at = json.indexOf("\"" + name + "\": ") + name.length() + 4;
        int depth = 0;
        for (int i = at; i < json.length(); i++) {
            char c = json.charAt(i);
            depth += c == '{' ? 1 : c == '}' ? -1 : 0;
            if (depth == 0) {
                return json.substring(at, i + 1);
            }
        }
        throw new IllegalStateException(name + " not in " + json);
    }

    private static String export(FrameStyle code, Palette p, Part part, Path png) throws Exception {
        FamilySeed.Cut c = FamilySeed.cut(code, p, part, BENCH);
        ImageIO.write(image(c.sprite()), "png", png.toFile());
        Insets o = c.outset();
        return "{\"inset\": " + sides(c.inset())
                + (o.top() + o.left() + o.right() + o.bottom() > 0 ? ", \"outset\": " + sides(o) : "") + "}";
    }

    static BufferedImage image(ImageSource.Pixels px) {
        BufferedImage img = new BufferedImage(px.w(), px.h(), BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, px.w(), px.h(), px.argb(), 0, px.w());
        return img;
    }

    private static String sides(Insets in) {
        return "{\"top\": " + in.top() + ", \"left\": " + in.left() + ", \"right\": " + in.right() + ", \"bottom\": " + in.bottom() + "}";
    }

    private static BufferedImage sheet(int w, int h, List<FamilySeed.Painter> cases, FrameStyle style, Palette p, BenchFont font,
                                       Textures textures, int cell, int cols) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x808080));
        g.fillRect(0, 0, w, h);
        g.dispose();
        BenchDraw d = new BenchDraw(img, 1, font, textures);
        for (int i = 0; i < cases.size(); i++) {
            int x = (i % cols) * cell + 8;
            int y = (i / cols) * 60 + 8;
            d.scissor(x - 8, y - 8, x - 8 + cell, y - 8 + 60);
            cases.get(i).paint(style, d, p, x, y, 0, 0);
            d.endScissor();
        }
        d.finish();
        return img;
    }

    private static void write(Path file, BufferedImage img, int scale) throws Exception {
        BufferedImage big = new BufferedImage(img.getWidth() * scale, img.getHeight() * scale, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = big.createGraphics();
        g.drawImage(img, 0, 0, big.getWidth(), big.getHeight(), null);
        g.dispose();
        ImageIO.write(big, "png", file.toFile());
    }
}
