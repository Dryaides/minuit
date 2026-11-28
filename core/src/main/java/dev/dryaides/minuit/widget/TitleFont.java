package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.FrameStyle;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The face of titles: section titles, a screen's name, a primary button's label. A theme names one through
 * {@link FrameStyle#titleFont()}; a theme that names none draws its titles with the body font, as before.
 *
 * <p>A title font is a named resource: {@code "mymod:big_title"} is the picture
 * {@code assets/mymod/textures/gui/big_title.png} (white glyphs on transparent, drawn through the texture calls of
 * {@link Draw} and tinted with the ink) plus its metrics {@code big_title.txt} beside it, both in the mod's jar. The
 * built-in one, {@link #builtIn()}, is "MC Ten Lowercase Alt" by Patred Lomsons, made by {@code tools/titlefont.py}.
 *
 * <p>Sizes are GUI units: {@code size} is the height of a capital. A pixel face ({@code pixel true} in its metrics)
 * draws at whole multiples of its sheet, the largest one that fits {@code size} (at least 1); another face scales
 * to {@code size} exactly. No kerning. A character the sheet lacks is drawn with the body font, scaled alike and
 * standing on the same baseline. Text is drawn as written: the built-in face has its own short lower case, so
 * "Style" and "STYLE" differ; upper-casing is the author's choice.
 *
 * <pre>{@code
 * Theme titled = theme.withTitleFont(TitleFont.builtIn());
 * TitleFont f = TitleFont.builtIn();
 * int w = f.width("STYLE");
 * f.draw(d, "STYLE", x, y, 0xFFFFFFFF);          // capital top at y, 10 px capitals
 * }</pre>
 */
@Incubating
public final class TitleFont {
    /** The id of the built-in title font. */
    public static final String BUILT_IN = "minuit:title_font";

    private static volatile TitleFont builtIn;

    private final String id;
    private final String texture;
    private final int sheetW;
    private final int sheetH;
    private final int cellH;
    private final int ascent;
    private final int capHeight;
    private final int lineHeight;
    private final int space;
    private final boolean pixel;
    private final Map<Integer, int[]> glyphs;

    private TitleFont(String id, String texture, int sheetW, int sheetH, int cellH, int ascent, int capHeight,
                      int lineHeight, int space, boolean pixel, Map<Integer, int[]> glyphs) {
        this.id = id;
        this.texture = texture;
        this.sheetW = sheetW;
        this.sheetH = sheetH;
        this.cellH = cellH;
        this.ascent = ascent;
        this.capHeight = capHeight;
        this.lineHeight = lineHeight;
        this.space = space;
        this.pixel = pixel;
        this.glyphs = glyphs;
    }

    /** The built-in title font, read once from minuit's jar. */
    public static TitleFont builtIn() {
        TitleFont f = builtIn;
        if (f == null) {
            f = load(BUILT_IN);
            builtIn = f;
        }
        return f;
    }

    /**
     * The title font {@code id} ({@code namespace:name}) from the classpath: its picture
     * {@code namespace:textures/gui/name.png} and its metrics {@code /assets/namespace/textures/gui/name.txt}.
     *
     * @throws IllegalArgumentException when the metrics are missing or malformed
     */
    public static TitleFont load(String id) {
        Objects.requireNonNull(id, "id");
        int colon = id.indexOf(':');
        if (colon <= 0 || colon == id.length() - 1) {
            throw new IllegalArgumentException("title font id is not namespace:name: " + id);
        }
        String ns = id.substring(0, colon);
        String name = id.substring(colon + 1);
        String metrics = "/assets/" + ns + "/textures/gui/" + name + ".txt";
        List<String> lines = new ArrayList<>();
        try (InputStream in = TitleFont.class.getResourceAsStream(metrics)) {
            if (in == null) {
                throw new IllegalArgumentException("no title font metrics at " + metrics);
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line = r.readLine(); line != null; line = r.readLine()) {
                lines.add(line);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("cannot read " + metrics, e);
        }
        return parse(id, ns + ":textures/gui/" + name + ".png", lines);
    }

    /** Reads metrics lines as {@code tools/titlefont.py} writes them. */
    static TitleFont parse(String id, String texture, List<String> lines) {
        int sheetW = 0;
        int sheetH = 0;
        int cellH = 0;
        int ascent = 0;
        int capHeight = 0;
        int lineHeight = 0;
        int space = 0;
        boolean pixel = false;
        Map<Integer, int[]> glyphs = new HashMap<>();
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] p = line.split("\\s+");
            try {
                switch (p[0]) {
                    case "sheet" -> {
                        sheetW = Integer.parseInt(p[1]);
                        sheetH = Integer.parseInt(p[2]);
                    }
                    case "cell" -> cellH = Integer.parseInt(p[2]);
                    case "ascent" -> ascent = Integer.parseInt(p[1]);
                    case "capHeight" -> capHeight = Integer.parseInt(p[1]);
                    case "lineHeight" -> lineHeight = Integer.parseInt(p[1]);
                    case "space" -> space = Integer.parseInt(p[1]);
                    case "pixel" -> pixel = Boolean.parseBoolean(p[1]);
                    case "g" -> glyphs.put(Integer.parseInt(p[1], 16), new int[] {Integer.parseInt(p[2]),
                            Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5]), Integer.parseInt(p[6])});
                    default -> {
                    }
                }
            } catch (RuntimeException e) {
                throw new IllegalArgumentException(id + ": bad metrics line \"" + line + "\"", e);
            }
        }
        if (sheetW <= 0 || sheetH <= 0 || cellH <= 0 || capHeight <= 0) {
            throw new IllegalArgumentException(id + ": metrics lack sheet, cell or capHeight");
        }
        return new TitleFont(id, texture, sheetW, sheetH, cellH, ascent, capHeight,
                lineHeight > 0 ? lineHeight : capHeight + 3, space, pixel, Map.copyOf(glyphs));
    }

    public String id() {
        return this.id;
    }

    /** The picture of the glyphs, {@code namespace:textures/gui/name.png}. */
    public String texture() {
        return this.texture;
    }

    /** The height of a capital at the font's own size, in GUI px: the default {@code size}. */
    public int capHeight() {
        return this.capHeight;
    }

    /** From one line's capital top to the next line's, at the font's own size. */
    public int lineHeight() {
        return this.lineHeight;
    }

    /** Whether the sheet is pixel art, drawn at whole multiples only. */
    public boolean pixel() {
        return this.pixel;
    }

    /** Whether the sheet has a glyph for {@code codepoint}; the others are drawn with the body font. */
    public boolean has(int codepoint) {
        return this.glyphs.containsKey(codepoint);
    }

    /** The factor the sheet is drawn at for capitals {@code size} GUI px tall. */
    public float scale(int size) {
        if (this.pixel) {
            return Math.max(1, size / this.capHeight);
        }
        return Math.max(1, size) / (float) this.capHeight;
    }

    /** The width of {@code text} at the font's own size. */
    public int width(String text) {
        return width(text, this.capHeight);
    }

    /** The width of {@code text} with capitals {@code size} GUI px tall: the sum of the advances, no kerning. */
    public int width(String text, int size) {
        float s = scale(size);
        float w = 0;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            int n = Character.charCount(cp);
            w += advance(cp, text.substring(i, i + n)) * s;
            i += n;
        }
        return Math.round(w);
    }

    private int advance(int cp, String ch) {
        int[] g = this.glyphs.get(cp);
        if (g != null) {
            return g[3];
        }
        return cp == ' ' ? this.space : TextMeasure.width(ch);
    }

    /** Draws {@code text} at the font's own size with the top of its capitals at {@code y}; returns its width. */
    public int draw(Draw d, String text, int x, int y, int argb) {
        return draw(d, text, x, y, argb, this.capHeight);
    }

    /**
     * Draws {@code text} with capitals {@code size} GUI px tall, their top at {@code y}, in {@code argb}; returns its
     * width. Accents rise above {@code y} and descenders go below the capitals, as in the body font.
     */
    public int draw(Draw d, String text, int x, int y, int argb, int size) {
        float s = scale(size);
        int ink = d.faded(argb);
        int top = y - Math.round((this.ascent - this.capHeight) * s);
        int cellH = Math.round(this.cellH * s);
        int[] boxes = new int[8 * text.length()];
        int count = 0;
        float pen = x;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            int n = Character.charCount(cp);
            String ch = text.substring(i, i + n);
            i += n;
            int[] g = this.glyphs.get(cp);
            if (g != null) {
                if (g[2] > 0) {
                    int at = 8 * count++;
                    boxes[at] = Math.round(pen + g[4] * s);
                    boxes[at + 1] = top;
                    boxes[at + 2] = Math.round(g[2] * s);
                    boxes[at + 3] = cellH;
                    boxes[at + 4] = g[0];
                    boxes[at + 5] = g[1];
                    boxes[at + 6] = g[2];
                    boxes[at + 7] = this.cellH;
                }
                pen += g[3] * s;
            } else if (cp == ' ') {
                pen += this.space * s;
            } else {
                d.push(pen, y + (this.capHeight - 7) * s, s);
                d.text(ch, 0, 0, argb);
                d.pop();
                pen += TextMeasure.width(ch) * s;
            }
        }
        if (count > 0 && ((ink >>> 24) & 0xFF) > 0) {
            d.blitTintedTiles(this.texture, boxes, count, this.sheetW, this.sheetH, ink);
        }
        return Math.round(pen - x);
    }
}
