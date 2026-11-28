package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.draw.RichText;
import dev.dryaides.minuit.widget.Span;

import java.util.ArrayList;
import java.util.List;

@Internal
public final class ItemTipLines {

    public static final int NO_COLOR = -1;

    private final List<List<Span>> lines = new ArrayList<>();
    private List<Span> line;
    private boolean blank = true;

    public void line() {
        this.line = new ArrayList<>();
        this.lines.add(this.line);
    }

    public void run(String text, int rgb, boolean bold, boolean italic, boolean underline, boolean strike,
            boolean obfuscated) {
        int style = (bold ? RichText.BOLD : 0) | (italic ? RichText.ITALIC : 0) | (underline ? RichText.UNDERLINE : 0)
                | (strike ? RichText.STRIKE : 0) | (obfuscated ? RichText.OBFUSCATED : 0);
        run(text, rgb, style);
    }

    private void run(String text, int rgb, int style) {
        if (text == null || text.isEmpty()) {
            return;
        }
        if (this.line == null) {
            line();
        }
        Palette.Role role = rgb != NO_COLOR ? null
                : this.lines.size() == 1 ? Palette.Role.TEXT : Palette.Role.TEXT_SOFT;
        this.line.add(new Span(text, role, rgb & 0xFFFFFF, style, null, null));
        this.blank &= text.trim().isEmpty();
    }

    public List<List<Span>> lines() {
        return this.blank ? null : this.lines;
    }

    public static <T> List<List<Span>> of(Iterable<T> game, java.util.function.BiConsumer<T, ItemTipLines> visit) {
        ItemTipLines out = new ItemTipLines();
        for (T line : game) {
            out.line();
            visit.accept(line, out);
        }
        return out.lines();
    }

    public static List<List<Span>> coded(List<String> coded) {
        ItemTipLines out = new ItemTipLines();
        for (String text : coded) {
            out.line();
            for (RichText.Run r : RichText.parse(text, false).runs()) {
                out.run(r.text(), r.color() == 0 ? NO_COLOR : r.color() & 0xFFFFFF, r.style());
            }
        }
        return out.lines();
    }
}
