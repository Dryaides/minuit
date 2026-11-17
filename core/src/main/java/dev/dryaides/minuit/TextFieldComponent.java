package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Texts;

import dev.dryaides.minuit.internal.Maths;
import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.function.Supplier;

/**
 * A single line of text the player types: a cursor, a selection by mouse or by Shift and the
 * arrows, a placeholder while it is empty, a length limit. It takes the keyboard when clicked and
 * gives it back on a click elsewhere or on Escape ({@link PanelComponent} routes the keys).
 */
public class TextFieldComponent extends BaseComponent {

    /** The system clipboard as the kit sees it; the host plugs in the game's. */
    public interface Clipboard {
        String get();

        void set(String text);
    }

    /** Set by the screen host; until then copy and paste stay inside the game session. */
    public static volatile Clipboard clipboard = new Clipboard() {
        private String text = "";

        @Override
        public String get() {
            return this.text;
        }

        @Override
        public void set(String text) {
            this.text = text;
        }
    };

    private static final int PAD = 4;
    private static final int ICON = 9;
    private static final int ICON_GAP = 3;

    private final Consumer<String> onChange;
    private String text;
    private String placeholder = "";
    /** Half a blink period of the cursor. */
    public static final long BLINK_MS = 500;

    private int maxLength = 256;
    private IntPredicate filter = c -> c >= 32 && c != 127;
    private Consumer<String> onSubmit = text -> {
    };
    private int cursor;
    /** The other end of the selection; equal to {@link #cursor} when nothing is selected. */
    private int anchor;
    /** Width in pixels of the text scrolled out on the left, so the cursor stays in view. */
    private int shift;
    private boolean selecting;
    /** Pixel width of each prefix of the text, measured at the last draw, to place the cursor under the mouse. */
    private int[] prefixWidths = {0};
    /** When the cursor last moved or the field took the keyboard: the blink starts lit from there. */
    private Icon leading;
    private IconArt leadingArt;
    private int iconSize = ICON;
    private boolean clearButton;
    private boolean masked;
    private long blinkFrom;
    private Function<String, String> completer;
    private int blinkCursor = -1;

    public TextFieldComponent(Box box, String initial, Consumer<String> onChange) {
        super(box);
        this.text = Texts.clip(initial, this.maxLength);
        this.onChange = onChange;
        this.cursor = this.text.length();
        this.anchor = this.cursor;
    }

    public TextFieldComponent placeholder(String value) {
        this.placeholder = value == null ? "" : value;
        return this;
    }

    public TextFieldComponent maxLength(int value) {
        this.maxLength = Math.max(0, value);
        if (this.text.length() > this.maxLength) {
            set(Texts.clip(this.text, this.maxLength));
        }
        return this;
    }

    /** Which characters may be typed or pasted, as code points. */
    public TextFieldComponent filter(IntPredicate value) {
        this.filter = value;
        return this;
    }

    /** Called with the text on Enter. */
    public TextFieldComponent onSubmit(Consumer<String> value) {
        this.onSubmit = value;
        return this;
    }

    /** A glyph at the start of the field, such as {@link Icon#SEARCH}; null removes it. */
    @Incubating
    public TextFieldComponent leadingIcon(Icon icon) {
        this.leading = icon;
        this.leadingArt = null;
        return this;
    }

    /** Any art at the start of the field, an item or a 16x16 glyph; null removes it. Fitted by {@link #iconSize}. */
    @Incubating
    public TextFieldComponent leadingIcon(IconArt art) {
        this.leadingArt = art;
        this.leading = null;
        return this;
    }

    /**
     * The leading icon's slot in GUI px, 9 by default. Above 9 the slot takes up to the field's height less 2, so a
     * field 18 tall holds a 16 px icon; taller art shrinks to the slot on whole screen pixels.
     */
    @Incubating
    public TextFieldComponent iconSize(int size) {
        this.iconSize = Math.max(1, size);
        return this;
    }

    private int iconSlot() {
        return this.iconSize <= ICON ? this.iconSize : Math.max(ICON, Math.min(this.iconSize, this.h - 2));
    }

    /** An X at the end of the field while it holds text; a click empties it and calls the change listener. */
    @Incubating
    public TextFieldComponent clearButton(boolean value) {
        this.clearButton = value;
        return this;
    }

    private int leftRoom() {
        return this.leading != null || this.leadingArt != null ? iconSlot() + ICON_GAP : 0;
    }

    private boolean showsClear() {
        return this.clearButton && !this.text.isEmpty() && this.active;
    }

    private int rightRoom() {
        return showsClear() ? ICON + ICON_GAP : 0;
    }

    private boolean overClear(double mx, double my) {
        return showsClear() && isOver(mx, my) && mx >= this.x + this.w - PAD - ICON - 1;
    }

    public String text() {
        return this.text;
    }

    /**
     * Offers an inline completion: {@code complete} takes the text typed and returns the whole text it suggests, or
     * null. While the field holds the keyboard, the caret sits at the end and the suggestion starts with the text
     * (any case), the rest of it is drawn after the caret in the hint ink; Tab, or Right at the end, takes it. Null,
     * the default, offers none.
     */
    @Incubating
    public TextFieldComponent completion(Function<String, String> complete) {
        this.completer = complete;
        return this;
    }

    /** {@link #completion(Function)} from a list read at each key: the first candidate longer than the text that starts with it. */
    @Incubating
    public TextFieldComponent completions(Supplier<? extends Collection<String>> candidates) {
        if (candidates == null) {
            this.completer = null;
            return this;
        }
        this.completer = typed -> {
            for (String candidate : candidates.get()) {
                if (candidate != null && candidate.length() > typed.length() && candidate.regionMatches(true, 0, typed, 0, typed.length())) {
                    return candidate;
                }
            }
            return null;
        };
        return this;
    }

    /** The part a Tab would add now, empty when no completion is offered. */
    @Incubating
    public String completionRest() {
        String full = suggestion();
        return full == null ? "" : full.substring(this.text.length());
    }

    private String suggestion() {
        if (this.completer == null || this.masked || this.text.isEmpty() || this.cursor != this.text.length()
                || this.anchor != this.cursor) {
            return null;
        }
        String full = this.completer.apply(this.text);
        if (full == null || full.length() <= this.text.length() || !full.regionMatches(true, 0, this.text, 0, this.text.length())
                || Texts.clip(full, this.maxLength).length() != full.length()) {
            return null;
        }
        return full;
    }

    /** Replaces the text without calling the change listener, the cursor at its end. */
    public void setText(String value) {
        this.text = Texts.clip(value, this.maxLength);
        this.cursor = this.text.length();
        this.anchor = this.cursor;
    }

    /** The selection as [start, end), empty when start equals end. */
    public int[] selection() {
        return new int[]{Math.min(this.cursor, this.anchor), Math.max(this.cursor, this.anchor)};
    }

    public int cursor() {
        return this.cursor;
    }

    /** Moves the cursor; {@code select} keeps the other end of the selection where it was. */
    public void moveCursor(int to, boolean select) {
        this.cursor = Maths.clamp(to, 0, this.text.length());
        if (!select) {
            this.anchor = this.cursor;
        }
    }

    @Override
    protected boolean takesFocus() {
        return true;
    }

    public TextFieldComponent active(boolean value) {
        this.active = value;
        return this;
    }

    @Override
    public TextFieldComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    /**
     * Draws each character as the family's {@link FrameStyle#maskGlyph mask glyph}, as a password field: the
     * caret and selection still work on the real text, copy and cut do nothing, and no cut-text tip shows it.
     */
    @Incubating
    public TextFieldComponent masked(boolean on) {
        this.masked = on;
        cutTip(!on);
        return this;
    }

    @Incubating
    public boolean masked() {
        return this.masked;
    }

    @Override
    @Incubating
    public TextFieldComponent disabled(boolean on, String... reason) {
        super.disabled(on, reason);
        return this;
    }

    /**
     * Draws the field in the error look, with {@code message} as its tip; {@code invalid()} with no message makes
     * it valid again. Any value is still accepted: checking is the mod's, or a {@link FormFieldComponent}'s.
     */
    @Incubating
    public TextFieldComponent invalid(String... message) {
        markInvalid(message);
        return this;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        theme.frame().field(d, p, this.x, this.y, this.w, this.h, this.focused);
        int ink = theme.frame().fieldText(p);
        String shown = this.masked ? theme.frame().maskGlyph().repeat(this.text.length()) : this.text;
        int glyph = this.masked ? theme.frame().maskGlyph().length() : 1;
        int[] widths = new int[this.text.length() + 1];
        for (int i = 1; i <= this.text.length(); i++) {
            widths[i] = d.width(shown.substring(0, i * glyph));
        }
        this.prefixWidths = widths;
        int left = this.x + PAD + leftRoom();
        int room = this.w - 2 * PAD - leftRoom() - rightRoom();
        int ty = this.y + (this.h - 8) / 2;
        int iy = this.y + (this.h - ICON) / 2;
        if (this.leading != null && this.leadingArt == null && this.iconSize == ICON) {
            theme.icon(this.leading).draw(d, this.x + PAD, iy, theme.frame().fieldHint(p), 1F);
        } else if (this.leading != null || this.leadingArt != null) {
            IconArt art = this.leadingArt != null ? this.leadingArt : theme.icon(this.leading);
            int slot = iconSlot();
            ItemArt.fit(d, p, art, this.x + PAD, this.y + (this.h - slot) / 2, slot, theme.frame().fieldHint(p), true);
        }
        if (showsClear()) {
            int cx = this.x + this.w - PAD - ICON;
            theme.icon(Icon.CLOSE).draw(d, cx, iy, overClear(mx, my) ? ink : theme.frame().fieldHint(p), 1F);
        }
        if (this.text.isEmpty() && !this.focused) {
            d.textFit(this.placeholder, left, ty, room, theme.frame().fieldHint(p));
            return;
        }
        int cursorX = widths[this.cursor];
        if (cursorX - this.shift > room - 1) {
            this.shift = cursorX - room + 1;
        } else if (cursorX < this.shift) {
            this.shift = cursorX;
        }
        this.shift = Maths.clamp(this.shift, 0, Math.max(0, widths[this.text.length()] - room + 1));
        int origin = left - this.shift;
        d.scissor(left, this.y + 1, left + room, this.y + this.h - 1);
        int[] sel = selection();
        if (this.focused && sel[0] < sel[1]) {
            d.fill(Math.max(left, origin + widths[sel[0]]), ty - 1, Math.min(left + room, origin + widths[sel[1]]), ty + 9,
                    p.primary());
            d.text(shown.substring(0, sel[0] * glyph), origin, ty, ink);
            d.text(shown.substring(sel[0] * glyph, sel[1] * glyph), origin + widths[sel[0]], ty, p.primaryText());
            d.text(shown.substring(sel[1] * glyph), origin + widths[sel[1]], ty, ink);
        } else {
            d.text(shown, origin, ty, ink);
            if (this.focused) {
                String rest = completionRest();
                if (!rest.isEmpty()) {
                    d.text(rest, origin + widths[this.text.length()], ty, theme.frame().fieldHint(p));
                }
            }
        }
        if (this.focused && cursorLit()) {
            d.fill(origin + cursorX, ty - 1, origin + cursorX + 1, ty + 9, ink);
        }
        if (!this.focused) {
            this.blinkCursor = -1;
        }
        d.endScissor();
    }

    /** The character boundary nearest to a mouse x. */
    private int indexAt(double mx) {
        double local = mx - (this.x + PAD + leftRoom()) + this.shift;
        int[] widths = this.prefixWidths;
        int best = 0;
        for (int i = 1; i < widths.length && i <= this.text.length(); i++) {
            if (Math.abs(widths[i] - local) < Math.abs(widths[best] - local)) {
                best = i;
            }
        }
        return best;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active || button != 0 || !isOver(mx, my)) {
            return false;
        }
        if (overClear(mx, my)) {
            BaseComponent.click();
            this.cursor = 0;
            this.anchor = 0;
            this.shift = 0;
            set("");
            return true;
        }
        moveCursor(indexAt(mx), false);
        this.selecting = true;
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!this.selecting) {
            return false;
        }
        moveCursor(indexAt(mx), true);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        this.selecting = false;
        return false;
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        int[] sel = selection();
        if (key == InputKey.TAB || key == InputKey.RIGHT && !shift) {
            String full = suggestion();
            if (full != null) {
                replace(0, this.text.length(), full);
                return true;
            }
        }
        switch (key) {
            case LEFT -> moveCursor(this.cursor - 1, shift);
            case RIGHT -> moveCursor(this.cursor + 1, shift);
            case HOME -> moveCursor(0, shift);
            case END -> moveCursor(this.text.length(), shift);
            case SELECT_ALL -> {
                this.anchor = 0;
                this.cursor = this.text.length();
            }
            case BACKSPACE -> replace(sel[0] < sel[1] ? sel[0] : Math.max(0, this.cursor - 1), sel[1], "");
            case DELETE -> replace(sel[0], sel[0] < sel[1] ? sel[1] : Math.min(this.text.length(), this.cursor + 1), "");
            case COPY -> {
                if (sel[0] < sel[1] && !this.masked) {
                    clipboard.set(this.text.substring(sel[0], sel[1]));
                }
            }
            case CUT -> {
                if (sel[0] < sel[1] && !this.masked) {
                    clipboard.set(this.text.substring(sel[0], sel[1]));
                    replace(sel[0], sel[1], "");
                }
            }
            case PASTE -> insert(Texts.clip(clipboard.get(), Integer.MAX_VALUE));
            case ENTER -> this.onSubmit.accept(this.text);
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(int codepoint) {
        if (!this.filter.test(codepoint)) {
            return false;
        }
        insert(new String(Character.toChars(codepoint)));
        return true;
    }

    /** Types {@code typed} over the selection, keeping only allowed characters, up to the length limit. */
    private void insert(String typed) {
        StringBuilder kept = new StringBuilder();
        typed.codePoints().filter(this.filter).forEach(kept::appendCodePoint);
        int[] sel = selection();
        int room = this.maxLength - (this.text.length() - (sel[1] - sel[0]));
        String added = kept.length() > room ? kept.substring(0, Math.max(0, room)) : kept.toString();
        replace(sel[0], sel[1], added);
    }

    private boolean cursorLit() {
        long now = BaseComponent.clock().getAsLong();
        if (this.blinkCursor != this.cursor) {
            this.blinkCursor = this.cursor;
            this.blinkFrom = now;
        }
        return BaseComponent.reducedMotion() || (now - this.blinkFrom) / BLINK_MS % 2 == 0;
    }

    private void replace(int start, int end, String with) {
        if (start == end && with.isEmpty()) {
            return;
        }
        this.text = this.text.substring(0, start) + with + this.text.substring(end);
        this.cursor = start + with.length();
        this.anchor = this.cursor;
        this.onChange.accept(this.text);
    }

    private void set(String value) {
        this.text = value;
        this.cursor = Math.min(this.cursor, value.length());
        this.anchor = this.cursor;
        this.onChange.accept(value);
    }

    /** An Escape the field leaves unused closes the screen at once, as in a vanilla text box, not a second press. */
    @Override
    protected boolean passesKeys() {
        return true;
    }
}
