package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A row of key caps and their verbs, {@code [Esc] Close  [Tab] Next}, as a full-screen screen's bottom bar shows
 * them; usable on any panel. Its box sets its width: hints run from the left and stop at the right edge. A hint
 * given an action is also a click target, and its key runs it when the panel passes the key on
 * ({@link #press}, {@link #typed}).
 */
@Incubating
public class HintBarComponent extends BaseComponent {

    private static final int PAD = 6;
    private static final int SPACING = 10;

    private record Hint(InputLine line, String key, Runnable run) {
    }

    private final List<Hint> hints = new ArrayList<>();

    public HintBarComponent(Box box) {
        super(box);
    }

    /**
     * Adds a hint: {@code keys} in {@link InputLine} syntax ({@code "{Esc}"}, {@code "{mouse:left}"}), then the verb.
     * A bare key with no braces ({@code "Esc"}, {@code "Ctrl+Z"}) reads as one key cap.
     * A non-null {@code run} also runs on a click on the hint and on its first key.
     */
    public HintBarComponent hint(String keys, String verb, Runnable run) {
        if (keys != null && !keys.isBlank() && keys.indexOf('{') < 0) {
            keys = "{" + keys.trim() + "}";
        }
        InputLine line = InputLine.parse(keys).words(" " + verb);
        this.hints.add(new Hint(line, firstKey(keys), run));
        return this;
    }

    private static String firstKey(String keys) {
        int open = keys == null ? -1 : keys.indexOf('{');
        int close = open < 0 ? -1 : keys.indexOf('}', open);
        if (close < 0) {
            return null;
        }
        String combo = keys.substring(open + 1, close).trim();
        return combo.contains("+") || combo.startsWith("mouse:") ? null : combo;
    }

    /** The key a hint names as the kit receives it, or null when it arrives as a typed character. */
    private static InputKey inputKey(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "esc", "escape" -> InputKey.ESCAPE;
            case "enter", "return" -> InputKey.ENTER;
            case "tab" -> InputKey.TAB;
            case "space" -> InputKey.SPACE;
            case "up" -> InputKey.UP;
            case "down" -> InputKey.DOWN;
            case "left" -> InputKey.LEFT;
            case "right" -> InputKey.RIGHT;
            default -> null;
        };
    }

    /** Runs the hint whose key is {@code key}; true when one did. */
    public boolean press(InputKey key) {
        for (Hint hint : this.hints) {
            if (hint.run != null && hint.key != null && inputKey(hint.key) == key) {
                hint.run.run();
                return true;
            }
        }
        return false;
    }

    /** Runs the hint whose key is the one-letter key {@code codepoint} types, any case; true when one did. */
    public boolean typed(int codepoint) {
        String typed = new String(Character.toChars(codepoint));
        for (Hint hint : this.hints) {
            if (hint.run != null && hint.key != null && hint.key.length() == 1 && hint.key.equalsIgnoreCase(typed)) {
                hint.run.run();
                return true;
            }
        }
        return false;
    }

    private int lineY() {
        return this.y + (this.h - KbdComponent.HEIGHT) / 2;
    }

    /** The hint under (mx, my), or -1; only hints that fit the box count. */
    private int hintAt(double mx, double my) {
        if (my < lineY() || my >= lineY() + KbdComponent.HEIGHT) {
            return -1;
        }
        int left = this.x + PAD;
        for (int i = 0; i < this.hints.size(); i++) {
            int w = this.hints.get(i).line.width();
            if (left + w > right()) {
                return -1;
            }
            if (mx >= left && mx < left + w) {
                return i;
            }
            left += w + SPACING;
        }
        return -1;
    }

    private int right() {
        return this.x + this.w - PAD;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        int over = hovered ? hintAt(mx, my) : -1;
        int left = this.x + PAD;
        for (int i = 0; i < this.hints.size(); i++) {
            Hint hint = this.hints.get(i);
            if (left + hint.line.width() > right()) {
                break;
            }
            int ink = i == over && hint.run != null ? p.text() : p.textSoft();
            left += hint.line.draw(d, theme, left, lineY(), ink) + SPACING;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 || !this.visible || !this.active) {
            return false;
        }
        int at = hintAt(mx, my);
        if (at < 0 || this.hints.get(at).run == null) {
            return false;
        }
        sound().click();
        this.hints.get(at).run.run();
        return true;
    }
}
