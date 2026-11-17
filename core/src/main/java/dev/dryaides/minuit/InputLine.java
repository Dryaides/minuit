package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;

/**
 * A help line that mixes key caps, mouse glyphs and words: {@code "{E} open  {Ctrl+F} find  {mouse:left} place"}.
 * Text between braces is a key or a combination joined by "+", drawn as {@link KbdComponent} draws it; a key
 * written {@code "mouse:left"} (see {@link MouseGlyph#token()}) is a mouse glyph. Everything else is words.
 * Write {@code "{{"} for a literal brace.
 *
 * <p>It is built once and drawn every frame; it holds no theme, so one line serves every screen. It is
 * {@link KbdComponent#HEIGHT} tall.
 */
@Incubating
public final class InputLine {

    private final List<Object> parts = new ArrayList<>();

    public static InputLine parse(String template) {
        InputLine line = new InputLine();
        if (template == null) {
            return line;
        }
        StringBuilder words = new StringBuilder();
        int i = 0;
        while (i < template.length()) {
            char c = template.charAt(i);
            if (c == '{' && i + 1 < template.length() && template.charAt(i + 1) == '{') {
                words.append('{');
                i += 2;
                continue;
            }
            int close = c == '{' ? template.indexOf('}', i) : -1;
            if (close < 0) {
                words.append(c);
                i++;
                continue;
            }
            if (words.length() > 0) {
                line.words(words.toString());
                words.setLength(0);
            }
            line.keys(split(template.substring(i + 1, close)));
            i = close + 1;
        }
        if (words.length() > 0) {
            line.words(words.toString());
        }
        return line;
    }

    /** Splits on "+"; a "+" that starts a key is that key, so "Ctrl++" is Ctrl and the plus key. */
    private static String[] split(String combo) {
        List<String> keys = new ArrayList<>();
        StringBuilder key = new StringBuilder();
        for (int i = 0; i < combo.length(); i++) {
            char c = combo.charAt(i);
            if (c == '+' && key.toString().isBlank()) {
                key.setLength(0);
                key.append('+');
            } else if (c == '+') {
                keys.add(key.toString().trim());
                key.setLength(0);
            } else {
                key.append(c);
            }
        }
        if (!key.toString().isBlank() || keys.isEmpty()) {
            keys.add(key.toString().trim());
        }
        return keys.toArray(new String[0]);
    }

    public InputLine words(String text) {
        if (text != null && !text.isEmpty()) {
            this.parts.add(text);
        }
        return this;
    }

    /** A cap, or caps joined by "+" when several are given. */
    public InputLine keys(String... keys) {
        this.parts.add(List.of(keys));
        return this;
    }

    public InputLine mouse(MouseGlyph glyph) {
        this.parts.add(List.of(glyph.token()));
        return this;
    }

    public int width() {
        int total = 0;
        for (Object part : this.parts) {
            total += part instanceof String s ? TextMeasure.width(s) : KbdComponent.keysWidth(keysOf(part), KbdComponent.HEIGHT);
        }
        return total;
    }

    public int height() {
        return KbdComponent.HEIGHT;
    }

    /** Draws the line with its top left at ({@code x}, {@code y}); words take {@code ink}. Returns the width drawn. */
    public int draw(Draw d, Theme t, int x, int y, int ink) {
        return draw(d, t.palette(), t.frame(), x, y, ink);
    }

    /** As {@link #draw(Draw, Theme, int, int, int)}, with caps in {@code p} and {@code frame}: a tooltip's box. */
    int draw(Draw d, Palette p, FrameStyle frame, int x, int y, int ink) {
        int faceH = KbdComponent.HEIGHT - 2;
        int left = x;
        for (Object part : this.parts) {
            if (part instanceof String s) {
                d.text(s, left, RowLook.textY(y, faceH) + faceH % 2, ink);
                left += TextMeasure.width(s);
            } else {
                left += KbdComponent.drawKeys(d, p, frame, left, y, KbdComponent.HEIGHT, keysOf(part), true, false);
            }
        }
        return left - x;
    }

    @Override
    public boolean equals(Object o) {
        return o == this || o instanceof InputLine l && this.parts.equals(l.parts);
    }

    @Override
    public int hashCode() {
        return this.parts.hashCode();
    }

    @SuppressWarnings("unchecked")
    private static List<String> keysOf(Object part) {
        return (List<String>) part;
    }
}
