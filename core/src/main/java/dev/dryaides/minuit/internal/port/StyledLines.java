package dev.dryaides.minuit.internal.port;

import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.draw.RichText;
import dev.dryaides.minuit.widget.Span;

import java.util.ArrayList;
import java.util.List;

public final class StyledLines {

    private final List<List<Span>> lines = new ArrayList<>();
    private List<Span> line = new ArrayList<>();

    public StyledLines() {
        this.lines.add(this.line);
    }

    public StyledLines add(String text, int rgb, int style) {
        String[] parts = text.split("\n", -1);
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                this.line = new ArrayList<>();
                this.lines.add(this.line);
            }
            if (!parts[i].isEmpty()) {
                this.line.add(rgb < 0
                        ? new Span(parts[i], Palette.Role.TEXT, 0, style, null, null)
                        : new Span(parts[i], null, rgb & 0xFFFFFF, style, null, null));
            }
        }
        return this;
    }

    public List<List<Span>> lines() {
        List<List<Span>> out = new ArrayList<>(this.lines.size());
        for (List<Span> l : this.lines) {
            out.add(l.isEmpty() ? List.of(Span.of("", Palette.Role.TEXT)) : List.copyOf(l));
        }
        return out;
    }

    /** Text with the game's section-sign codes, as 1.12.2's formatted strings carry it; an ampersand stays as written. */
    public static List<List<Span>> ofCodes(String formatted) {
        StringBuilder escaped = new StringBuilder(formatted.length());
        for (int i = 0; i < formatted.length(); i++) {
            char c = formatted.charAt(i);
            if (c == '&' || c == '[' || c == '\\') {
                escaped.append('\\');
            }
            escaped.append(c);
        }
        StyledLines out = new StyledLines();
        for (RichText.Run run : RichText.parse(escaped.toString(), false).runs()) {
            out.add(run.text(), run.color() == 0 ? -1 : run.color() & 0xFFFFFF, run.style());
        }
        return out.lines();
    }
}
