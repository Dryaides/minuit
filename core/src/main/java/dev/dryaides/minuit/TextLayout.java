package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Text wrapped to a width and placed in whole GUI pixels by a {@link TextStyle}: paragraphs at {@code \n}, words
 * broken at spaces, a word wider than the line broken where it overflows, the last-line rule, a line limit ending
 * in "...", then alignment. Lay once and keep the result while the text, width, style and font stay the same;
 * {@link Draw#laid} draws it.
 */
@Incubating
public final class TextLayout {

    /** A run at {@code x} pixels from the box's left edge. */
    @Incubating
    public record Placed(RichText.Run run, int x) {
    }

    /**
     * One line: its runs, its top {@code y} from the box's top, its width from the first run's left to the last
     * run's right, and whether it ends a paragraph.
     */
    @Incubating
    public record Line(List<Placed> runs, int y, int width, boolean paragraphEnd) {

        /** The first run's x, or 0 for an empty line. */
        @Incubating
        public int left() {
            return this.runs.isEmpty() ? 0 : this.runs.get(0).x();
        }

        @Incubating
        public int right() {
            return left() + this.width;
        }

        /** The line's characters, without colour or style. */
        @Incubating
        public String plain() {
            StringBuilder out = new StringBuilder();
            for (Placed p : this.runs) {
                out.append(p.run().text());
            }
            return out.toString();
        }
    }

    private final List<Line> lines;
    private final int height;
    private final int widest;
    private final boolean cut;

    private TextLayout(List<Line> lines, int height, int widest, boolean cut) {
        this.lines = List.copyOf(lines);
        this.height = height;
        this.widest = widest;
        this.cut = cut;
    }

    /**
     * @param measure the Draw whose font measures the text
     * @param pitch   pixels from one line's top to the next before {@link TextStyle#lineSpacing}
     */
    @Incubating
    public static TextLayout lay(Draw measure, RichText text, int width, int pitch, TextStyle style) {
        return layRuns(measure, text.runs(), width, pitch, style == null ? TextStyle.DEFAULT : style);
    }

    /** Plain text, every character in {@code runStyle} ({@link RichText#BOLD} for a bold heading, 0 for none). */
    @Incubating
    public static TextLayout lay(Draw measure, String plain, int runStyle, int width, int pitch, TextStyle style) {
        List<RichText.Run> runs = List.of(new RichText.Run(plain == null ? "" : plain, 0, runStyle, null));
        return layRuns(measure, runs, width, pitch, style == null ? TextStyle.DEFAULT : style);
    }

    @Incubating
    public List<Line> lines() {
        return this.lines;
    }

    /** The last line's top plus 8, the font's height. */
    @Incubating
    public int height() {
        return this.height;
    }

    /** The widest line before alignment stretched or moved it, indent included: what a box that hugs the text needs. */
    @Incubating
    public int widest() {
        return this.widest;
    }

    /** Whether {@link TextStyle#maxLines} left text out. */
    @Incubating
    public boolean cut() {
        return this.cut;
    }

    // ---- tokens ----

    /** A word or a run of spaces, across style runs; a fragment is a piece of a word broken across lines. */
    private static final class Tok {
        final boolean space;
        final List<RichText.Run> pieces = new ArrayList<>(2);
        int w;
        boolean fragment;
        int from;
        int to;

        Tok(boolean space) {
            this.space = space;
        }

        void add(RichText.Run piece, int pw) {
            this.pieces.add(piece);
            this.w += pw;
        }
    }

    /** A line of a paragraph: tokens {@code s} to {@code e}, trailing spaces left out, {@code w} pixels wide. */
    private static final class Brk {
        int s;
        int e;
        int w;

        Brk(int s, int e, int w) {
            this.s = s;
            this.e = e;
            this.w = w;
        }
    }

    private static List<List<Tok>> paragraphs(Draw m, List<RichText.Run> runs) {
        List<List<Tok>> paras = new ArrayList<>();
        List<Tok> cur = new ArrayList<>();
        Tok tok = null;
        for (RichText.Run run : runs) {
            String s = run.text();
            int i = 0;
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == '\n') {
                    if (tok != null) {
                        cur.add(tok);
                        tok = null;
                    }
                    paras.add(cur);
                    cur = new ArrayList<>();
                    i++;
                    continue;
                }
                boolean sp = c == ' ';
                int j = i;
                while (j < s.length() && s.charAt(j) != '\n' && (s.charAt(j) == ' ') == sp) {
                    j++;
                }
                String seg = s.substring(i, j);
                if (tok == null || tok.space != sp) {
                    if (tok != null) {
                        cur.add(tok);
                    }
                    tok = new Tok(sp);
                }
                tok.add(new RichText.Run(seg, run.color(), run.style(), run.link()), m.styledWidth(seg, run.style()));
                i = j;
            }
        }
        if (tok != null) {
            cur.add(tok);
        }
        paras.add(cur);
        return paras;
    }

    /** {@code t} cut after the most characters that fit {@code room}, at least one: head and rest, rest null when none. */
    private static Tok[] split(Draw m, Tok t, int room) {
        Tok head = new Tok(false);
        Tok rest = new Tok(false);
        head.fragment = true;
        rest.fragment = true;
        int used = 0;
        boolean full = false;
        for (RichText.Run piece : t.pieces) {
            String s = piece.text();
            int i = 0;
            if (!full) {
                while (i < s.length()) {
                    int n = Character.charCount(s.codePointAt(i));
                    int cw = m.styledWidth(s.substring(i, i + n), piece.style());
                    if (used + cw > room && (used > 0 || i > 0 || !head.pieces.isEmpty())) {
                        full = true;
                        break;
                    }
                    used += cw;
                    i += n;
                }
                if (i > 0) {
                    String part = s.substring(0, i);
                    head.add(new RichText.Run(part, piece.color(), piece.style(), piece.link()), m.styledWidth(part, piece.style()));
                }
            }
            if (i < s.length()) {
                String part = s.substring(i);
                rest.add(new RichText.Run(part, piece.color(), piece.style(), piece.link()), m.styledWidth(part, piece.style()));
            }
        }
        return new Tok[] {head, rest.pieces.isEmpty() ? null : rest};
    }

    /** {@code t} as one run in its first piece's colour and style, cut to {@code room} with "..." by {@link Draw#ellipsize}. */
    private static Tok cutWithDots(Draw m, Tok t, int room) {
        StringBuilder text = new StringBuilder();
        for (RichText.Run piece : t.pieces) {
            text.append(piece.text());
        }
        RichText.Run first = t.pieces.get(0);
        String shown = m.ellipsize(text.toString(), room);
        Tok out = new Tok(false);
        out.fragment = true;
        out.add(new RichText.Run(shown, first.color(), first.style(), first.link()), m.styledWidth(shown, first.style()));
        return out;
    }

    /** Greedy breaking of one paragraph; splits words wider than a line in place. */
    private static List<Brk> breakLines(Draw m, List<Tok> toks, int width, TextStyle style) {
        List<Brk> out = new ArrayList<>();
        int i = 0;
        boolean first = true;
        while (true) {
            int room = Math.max(1, width - (first ? style.firstIndent() : style.hangingIndent()));
            if (!first) {
                while (i < toks.size() && toks.get(i).space) {
                    i++;
                }
            }
            int s = i;
            int e = i;
            int w = 0;
            int run = 0;
            boolean word = false;
            while (i < toks.size()) {
                Tok t = toks.get(i);
                if (t.space) {
                    run += t.w;
                    i++;
                    continue;
                }
                if (run + t.w <= room) {
                    run += t.w;
                    w = run;
                    e = ++i;
                    word = true;
                    continue;
                }
                if (word || (run > 0 && t.w <= room)) {
                    break;
                }
                if (t.pieces.isEmpty()) {
                    run += t.w;
                    w = run;
                    e = ++i;
                    word = true;
                    break;
                }
                if (!style.breakLongWords()) {
                    toks.set(i, cutWithDots(m, t, Math.max(1, room - run)));
                    run += toks.get(i).w;
                    w = run;
                    e = ++i;
                    word = true;
                    break;
                }
                Tok[] parts = split(m, t, Math.max(0, room - run));
                toks.set(i, parts[0]);
                if (parts[1] != null) {
                    toks.add(i + 1, parts[1]);
                }
                run += parts[0].w;
                w = run;
                e = ++i;
                word = true;
                break;
            }
            if (!word && first) {
                e = i;
                w = run;
            }
            out.add(new Brk(s, e, w));
            first = false;
            int next = i;
            while (next < toks.size() && toks.get(next).space) {
                next++;
            }
            if (next >= toks.size()) {
                return out;
            }
        }
    }

    private static int words(List<Tok> toks, Brk line) {
        int n = 0;
        for (int i = line.s; i < line.e; i++) {
            n += toks.get(i).space ? 0 : 1;
        }
        return n;
    }

    private static int widthOf(List<Tok> toks, int s, int e) {
        int w = 0;
        for (int i = s; i < e; i++) {
            w += toks.get(i).w;
        }
        return w;
    }

    /**
     * Moves words from the line above down to the paragraph's last line until it has {@code minLastWords}; undone
     * when a move would overflow the last line, take the line above under the same count, or move a broken word.
     */
    private static void lastLineRule(List<Tok> toks, List<Brk> lines, int width, TextStyle style) {
        int min = style.minLastWords();
        if (min < 2 || lines.size() < 2) {
            return;
        }
        Brk last = lines.get(lines.size() - 1);
        Brk above = lines.get(lines.size() - 2);
        for (int i = last.s; i < last.e; i++) {
            if (toks.get(i).fragment) {
                return;
            }
        }
        int room = Math.max(1, width - style.hangingIndent());
        int s0 = last.s;
        int lw0 = last.w;
        int e0 = above.e;
        int aw0 = above.w;
        while (words(toks, last) < min) {
            int k = above.e - 1;
            boolean ok = k >= above.s && !toks.get(k).space && !toks.get(k).fragment && words(toks, above) - 1 >= min;
            int newW = ok ? widthOf(toks, k, last.e) : 0;
            if (!ok || newW > room) {
                last.s = s0;
                last.w = lw0;
                above.e = e0;
                above.w = aw0;
                return;
            }
            last.s = k;
            last.w = newW;
            int e = k;
            while (e > above.s && toks.get(e - 1).space) {
                e--;
            }
            above.e = e;
            above.w = widthOf(toks, above.s, e);
        }
    }

    /** Kinds for {@link #breakItems}. */
    static final int ITEM_WORD = 0;
    static final int ITEM_SPACE = 1;
    static final int ITEM_FRAGMENT = 2;

    /**
     * Rows for one paragraph of pieces the caller measured itself (icons, chips, words): the same breaking and
     * last-line rule as text, never splitting a piece. Pieces with no space between them stay on one row; a word the
     * caller already cut to fit is a run of {@link #ITEM_FRAGMENT} pieces with zero-width spaces between.
     *
     * @return each row as {from, to} indices into the pieces; rows after the first start after their spaces
     */
    static List<int[]> breakItems(int[] widths, int[] kinds, int width, TextStyle style) {
        List<Tok> toks = new ArrayList<>();
        Tok tok = null;
        for (int i = 0; i < widths.length; i++) {
            boolean sp = kinds[i] == ITEM_SPACE;
            if (tok == null || tok.space != sp) {
                tok = new Tok(sp);
                tok.from = i;
                toks.add(tok);
            }
            tok.w += widths[i];
            tok.fragment |= kinds[i] == ITEM_FRAGMENT;
            tok.to = i + 1;
        }
        List<int[]> rows = new ArrayList<>();
        if (toks.isEmpty()) {
            rows.add(new int[] {0, 0});
            return rows;
        }
        List<Brk> lines = breakLines(null, toks, width, style);
        lastLineRule(toks, lines, width, style);
        for (Brk b : lines) {
            int from = b.s < toks.size() ? toks.get(b.s).from : widths.length;
            rows.add(new int[] {from, b.e > b.s ? toks.get(b.e - 1).to : from});
        }
        return rows;
    }

    // ---- layout ----

    private static TextLayout layRuns(Draw m, List<RichText.Run> runs, int width, int pitch, TextStyle style) {
        List<List<Tok>> paras = paragraphs(m, runs);
        List<List<Brk>> broken = new ArrayList<>(paras.size());
        int total = 0;
        for (List<Tok> toks : paras) {
            List<Brk> lines = breakLines(m, toks, width, style);
            broken.add(lines);
            total += lines.size();
        }
        int max = style.maxLines() > 0 ? style.maxLines() : Integer.MAX_VALUE;
        boolean cut = total > max;
        int seen = 0;
        for (int p = 0; p < paras.size(); p++) {
            seen += broken.get(p).size();
            if (seen <= max) {
                lastLineRule(paras.get(p), broken.get(p), width, style);
            }
        }
        String full = cut ? plainOf(runs) : null;
        int space = m.width(" ");
        List<Line> out = new ArrayList<>();
        int widest = 0;
        int y = 0;
        int index = 0;
        for (int p = 0; p < paras.size() && index < max; p++) {
            List<Tok> toks = paras.get(p);
            List<Brk> lines = broken.get(p);
            for (int l = 0; l < lines.size() && index < max; l++, index++) {
                Brk span = lines.get(l);
                int indent = l == 0 ? style.firstIndent() : style.hangingIndent();
                boolean end = l == lines.size() - 1;
                List<RichText.Run> pieces = new ArrayList<>();
                List<Boolean> gapAfter = new ArrayList<>();
                boolean seenWord = false;
                for (int i = span.s; i < span.e; i++) {
                    Tok t = toks.get(i);
                    for (int k = 0; k < t.pieces.size(); k++) {
                        pieces.add(t.pieces.get(k));
                        gapAfter.add(t.space && seenWord && k == t.pieces.size() - 1);
                    }
                    seenWord |= !t.space;
                }
                int natural = span.w;
                boolean ellipsis = cut && index == max - 1;
                if (ellipsis) {
                    natural = ellipsize(m, pieces, gapAfter, Math.max(1, width - indent), full);
                }
                out.add(place(m, pieces, gapAfter, natural, indent, width, y, style.align(), end || ellipsis, end, space));
                widest = Math.max(widest, indent + natural);
                y += pitch + style.lineSpacing();
            }
            y += style.paragraphSpacing();
        }
        Line lastLine = out.get(out.size() - 1);
        return new TextLayout(out, lastLine.y() + 8, widest, cut);
    }

    private static String plainOf(List<RichText.Run> runs) {
        StringBuilder out = new StringBuilder();
        for (RichText.Run run : runs) {
            out.append(run.text());
        }
        return out.toString();
    }

    /**
     * Cuts {@code pieces} to what {@link Draw#ellipsize} keeps of the line plus "...", the "..." in the last kept
     * run's colour and style; returns the new width.
     */
    private static int ellipsize(Draw m, List<RichText.Run> pieces, List<Boolean> gapAfter, int room, String full) {
        StringBuilder plain = new StringBuilder();
        for (RichText.Run r : pieces) {
            plain.append(r.text());
        }
        String shown = m.ellipsize(plain + Draw.ELLIPSIS, room, full);
        int keep = Math.min(plain.length(), shown.endsWith(Draw.ELLIPSIS) ? shown.length() - Draw.ELLIPSIS.length() : shown.length());
        if (shown.isEmpty()) {
            pieces.clear();
            gapAfter.clear();
            return 0;
        }
        RichText.Run tail = pieces.isEmpty() ? new RichText.Run("", 0, 0, null) : pieces.get(0);
        while (true) {
            List<RichText.Run> kept = new ArrayList<>();
            int left = keep;
            for (RichText.Run r : pieces) {
                if (left <= 0) {
                    break;
                }
                String t = r.text().substring(0, Math.min(left, r.text().length()));
                left -= t.length();
                kept.add(new RichText.Run(t, r.color(), r.style(), r.link()));
                tail = r;
            }
            stripTrailingSpaces(kept);
            kept.add(new RichText.Run(Draw.ELLIPSIS, tail.color(), tail.style(), null));
            int w = 0;
            for (RichText.Run r : kept) {
                w += m.styledWidth(r.text(), r.style());
            }
            if (w <= room || keep == 0) {
                StringBuilder drawn = new StringBuilder();
                for (RichText.Run r : kept) {
                    drawn.append(r.text());
                }
                Draw.cutOf(drawn.toString(), full);
                pieces.clear();
                pieces.addAll(kept);
                gapAfter.clear();
                for (int i = 0; i < kept.size(); i++) {
                    gapAfter.add(false);
                }
                return w;
            }
            keep--;
        }
    }

    private static void stripTrailingSpaces(List<RichText.Run> runs) {
        while (!runs.isEmpty()) {
            RichText.Run r = runs.get(runs.size() - 1);
            String t = r.text().stripTrailing();
            if (!t.isEmpty()) {
                runs.set(runs.size() - 1, new RichText.Run(t, r.color(), r.style(), r.link()));
                return;
            }
            runs.remove(runs.size() - 1);
        }
    }

    private static Line place(Draw m, List<RichText.Run> pieces, List<Boolean> gapAfter, int natural, int indent,
                              int width, int y, TextStyle.Align align, boolean keepLeft, boolean paragraphEnd, int space) {
        int room = width - indent;
        int gaps = 0;
        for (boolean g : gapAfter) {
            gaps += g ? 1 : 0;
        }
        int extra = room - natural;
        boolean justify = align == TextStyle.Align.JUSTIFY && !keepLeft && gaps > 0 && extra > 0
                && (extra + gaps - 1) / gaps <= space;
        int x0 = switch (align) {
            case CENTER -> indent + Math.max(0, room - natural) / 2;
            case RIGHT -> indent + Math.max(0, room - natural);
            default -> indent;
        };
        List<Placed> placed = new ArrayList<>(pieces.size());
        int pen = x0;
        int gap = 0;
        int lastEnd = Integer.MIN_VALUE;
        for (int i = 0; i < pieces.size(); i++) {
            RichText.Run r = pieces.get(i);
            int rw = m.styledWidth(r.text(), r.style());
            Placed prev = placed.isEmpty() ? null : placed.get(placed.size() - 1);
            boolean stretched = justify && gapAfter.get(i);
            if (prev != null && !stretched && lastEnd == pen && prev.run().color() == r.color() && prev.run().style() == r.style()
                    && Objects.equals(prev.run().link(), r.link())) {
                RichText.Run merged = new RichText.Run(prev.run().text() + r.text(), r.color(), r.style(), r.link());
                placed.set(placed.size() - 1, new Placed(merged, prev.x()));
            } else {
                placed.add(new Placed(r, pen));
            }
            pen += rw;
            if (stretched) {
                pen += extra / gaps + (gap < extra % gaps ? 1 : 0);
                gap++;
            }
            lastEnd = pen;
            if (stretched) {
                lastEnd = Integer.MIN_VALUE;
            }
        }
        return new Line(placed, y, pen - x0, paragraphEnd);
    }
}
