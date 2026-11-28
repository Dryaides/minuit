package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;

/**
 * How a block of text is laid out by {@link TextLayout}: alignment, spacing, indents, the last-line rule and a
 * line limit. Every length is in whole GUI pixels; a negative value counts as 0.
 *
 * <pre>{@code
 * TextStyle.DEFAULT.withAlign(TextStyle.Align.JUSTIFY).withParagraphSpacing(4)
 * }</pre>
 */
public final class TextStyle {

    /** JUSTIFY leaves a paragraph's last line, and a line it would stretch by more than a space per gap, left. */
    @Incubating
    public enum Align { LEFT, CENTER, RIGHT, JUSTIFY }

    /** Left, no extra spacing, no indent, at least 2 words on a paragraph's last line, no line limit. */
    public static final TextStyle DEFAULT = new TextStyle(Align.LEFT, 0, 0, 0, 0, 2, 0, true);

    private final Align align;
    private final int lineSpacing;
    private final int paragraphSpacing;
    private final int firstIndent;
    private final int hangingIndent;
    private final int minLastWords;
    private final int maxLines;
    private final boolean breakLongWords;

    private TextStyle(Align align, int lineSpacing, int paragraphSpacing, int firstIndent, int hangingIndent,
                      int minLastWords, int maxLines, boolean breakLongWords) {
        this.align = align == null ? Align.LEFT : align;
        this.lineSpacing = Math.max(0, lineSpacing);
        this.paragraphSpacing = Math.max(0, paragraphSpacing);
        this.firstIndent = Math.max(0, firstIndent);
        this.hangingIndent = Math.max(0, hangingIndent);
        this.minLastWords = Math.max(0, minLastWords);
        this.maxLines = Math.max(0, maxLines);
        this.breakLongWords = breakLongWords;
    }

    @Incubating
    public Align align() {
        return this.align;
    }

    /** Pixels added to the caller's line pitch. */
    @Incubating
    public int lineSpacing() {
        return this.lineSpacing;
    }

    /** Pixels added after each paragraph, a paragraph ending at a line break ({@code \n}). */
    @Incubating
    public int paragraphSpacing() {
        return this.paragraphSpacing;
    }

    /** Indent of each paragraph's first line. */
    @Incubating
    public int firstIndent() {
        return this.firstIndent;
    }

    /** Indent of every line of a paragraph but its first. */
    @Incubating
    public int hangingIndent() {
        return this.hangingIndent;
    }

    /**
     * The fewest words a paragraph's last line keeps: words move down from the line above until it has them, as
     * long as that line keeps as many and the last line still fits. 0 or 1 turns the rule off.
     */
    @Incubating
    public int minLastWords() {
        return this.minLastWords;
    }

    /** The most lines shown, the last one ending in "..." when text was left out; 0 for no limit. */
    @Incubating
    public int maxLines() {
        return this.maxLines;
    }

    /** Whether a word wider than a line is broken across lines (true) or cut to the line with "..." (false). */
    @Incubating
    public boolean breakLongWords() {
        return this.breakLongWords;
    }

    @Incubating
    public TextStyle withAlign(Align align) {
        return new TextStyle(align, this.lineSpacing, this.paragraphSpacing, this.firstIndent, this.hangingIndent,
                this.minLastWords, this.maxLines, this.breakLongWords);
    }

    @Incubating
    public TextStyle withLineSpacing(int px) {
        return new TextStyle(this.align, px, this.paragraphSpacing, this.firstIndent, this.hangingIndent,
                this.minLastWords, this.maxLines, this.breakLongWords);
    }

    @Incubating
    public TextStyle withParagraphSpacing(int px) {
        return new TextStyle(this.align, this.lineSpacing, px, this.firstIndent, this.hangingIndent,
                this.minLastWords, this.maxLines, this.breakLongWords);
    }

    @Incubating
    public TextStyle withFirstIndent(int px) {
        return new TextStyle(this.align, this.lineSpacing, this.paragraphSpacing, px, this.hangingIndent,
                this.minLastWords, this.maxLines, this.breakLongWords);
    }

    @Incubating
    public TextStyle withHangingIndent(int px) {
        return new TextStyle(this.align, this.lineSpacing, this.paragraphSpacing, this.firstIndent, px,
                this.minLastWords, this.maxLines, this.breakLongWords);
    }

    @Incubating
    public TextStyle withMinLastWords(int words) {
        return new TextStyle(this.align, this.lineSpacing, this.paragraphSpacing, this.firstIndent, this.hangingIndent,
                words, this.maxLines, this.breakLongWords);
    }

    @Incubating
    public TextStyle withMaxLines(int lines) {
        return new TextStyle(this.align, this.lineSpacing, this.paragraphSpacing, this.firstIndent, this.hangingIndent,
                this.minLastWords, lines, this.breakLongWords);
    }

    @Incubating
    public TextStyle withBreakLongWords(boolean on) {
        return new TextStyle(this.align, this.lineSpacing, this.paragraphSpacing, this.firstIndent, this.hangingIndent,
                this.minLastWords, this.maxLines, on);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof TextStyle s && s.align == this.align && s.lineSpacing == this.lineSpacing
                && s.paragraphSpacing == this.paragraphSpacing && s.firstIndent == this.firstIndent
                && s.hangingIndent == this.hangingIndent && s.minLastWords == this.minLastWords
                && s.maxLines == this.maxLines && s.breakLongWords == this.breakLongWords;
    }

    @Override
    public int hashCode() {
        int h = this.align.hashCode();
        h = 31 * h + this.lineSpacing;
        h = 31 * h + this.paragraphSpacing;
        h = 31 * h + this.firstIndent;
        h = 31 * h + this.hangingIndent;
        h = 31 * h + this.minLastWords;
        h = 31 * h + this.maxLines;
        return 31 * h + (this.breakLongWords ? 1 : 0);
    }

    @Override
    public String toString() {
        return "TextStyle[" + this.align + ", line +" + this.lineSpacing + ", paragraph +" + this.paragraphSpacing
                + ", indent " + this.firstIndent + "/" + this.hangingIndent + ", last words " + this.minLastWords
                + ", max lines " + this.maxLines + (this.breakLongWords ? "" : ", long words cut") + "]";
    }
}
