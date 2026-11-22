package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.RichText;
import dev.dryaides.minuit.Span;

import java.util.ArrayList;
import java.util.List;

/**
 * The game's item tooltip turned into {@link dev.dryaides.minuit.Draw#itemTip} lines. A renderer opens a {@link #line}
 * per game line and hands each styled run to {@link #run}; a run with no colour of its own takes the name's ink on the
 * first line and the soft ink below it, as the game greys the lines under the name.
 */
@Internal
public final class ItemTipLines {

    /** The colour of a run the game leaves uncoloured. */
    public static final int NO_COLOR = -1;

    private final List<List<Span>> lines = new ArrayList<>();
    private List<Span> line;
    private boolean blank = true;

    public void line() {
        this.line = new ArrayList<>();
        this.lines.add(this.line);
    }

    /** @param rgb 0xRRGGBB, or {@link #NO_COLOR} */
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

    /** The lines given; null when there were none or every one is blank. */
    public List<List<Span>> lines() {
        return this.blank ? null : this.lines;
    }

    /** Lines that carry their colours and formats as section codes, as 1.12.2 gives them. */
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
