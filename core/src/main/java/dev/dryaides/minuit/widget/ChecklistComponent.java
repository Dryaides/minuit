package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * A list of things to do, each with a tick box: the objectives of a quest, the steps of a tutorial, the parts of
 * a build. A row may carry a counter on the right ("5/12") and a hint; the current row sits in a well ringed in
 * the palette's mark colour, with its hint on a second line.
 *
 * <pre>{@code
 * ChecklistComponent goals = add(new ChecklistComponent(at(new Box("goals", 8, 60, 200, 0)),
 *         List.of("Talk to the smith", "Mine iron ore", "Smelt 12 iron ingots")));
 * goals.state(0, ChecklistComponent.State.DONE);
 * goals.progress(1, 5, 12).hint(1, words.get("mymod.hint.iron"));
 * goals.progress(2, 0, 12);
 * }</pre>
 *
 * <p>{@link #progress} writes the counter and ticks the row once {@code have} reaches {@code need}. Unless
 * {@link #current(int)} names one, the current row is the first that is neither done nor failed. Done rows turn
 * faint. The box's height is ignored: the list sets {@code h} to what its rows take. A label or hint too long for
 * the row is cut with dots and shown whole in the row's tooltip, with the hint of a row that is not current.
 *
 * <p>With {@link #onClick} the rows answer the mouse, and the arrows, Home, End, Enter and Space with focus;
 * {@link #disabled(int, boolean, String...)} takes one row out, its reason as the tip.
 */
@Incubating
public class ChecklistComponent extends BaseComponent {

    /** Where a row stands. */
    @Incubating
    public enum State {
        OPEN,
        DONE,
        /** A row that can no longer be done: a cross in the bad colour. */
        FAILED
    }

    /** A row's height without its hint. */
    public static final int ROW_H = 12;
    /** The extra height of the current row's hint line. */
    public static final int HINT_H = 9;
    /** No row named: the first open one is current. */
    public static final int AUTO = -2;

    private static final int GAP = 1;
    private static final int BOX_TEXT = 4;
    private static final int PAD = 2;
    private static final int COUNTER_GAP = 4;

    private static final class Entry {
        String label;
        State state = State.OPEN;
        boolean stateSet;
        String counter = "";
        String hint = "";
        List<String> tip = List.of();
        boolean off;
        List<String> reason = List.of();

        Entry(String label) {
            this.label = label == null ? "" : label;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private int current = AUTO;
    private int rowHeight = ROW_H;
    private IntConsumer onClick;
    private int cursor = -1;

    @Incubating
    public ChecklistComponent(Box box, List<String> labels) {
        super(box);
        setLabels(labels);
    }

    /** New rows, all open with no counter, hint or tip. */
    @Incubating
    public final ChecklistComponent setLabels(List<String> labels) {
        entries.clear();
        if (labels != null) {
            for (String label : labels) {
                entries.add(new Entry(label));
            }
        }
        cursor = Math.min(cursor, entries.size() - 1);
        layout();
        return this;
    }

    /** Adds a row at the end and returns its index. */
    @Incubating
    public int add(String label) {
        entries.add(new Entry(label));
        layout();
        return entries.size() - 1;
    }

    @Incubating
    public int size() {
        return entries.size();
    }

    @Incubating
    public String label(int row) {
        return valid(row) ? entries.get(row).label : "";
    }

    /** Sets a row's state; a later {@link #progress} no longer changes it. */
    @Incubating
    public ChecklistComponent state(int row, State state) {
        if (valid(row)) {
            Entry e = entries.get(row);
            e.state = state == null ? State.OPEN : state;
            e.stateSet = state != null;
        }
        return this;
    }

    @Incubating
    public State state(int row) {
        return valid(row) ? entries.get(row).state : State.OPEN;
    }

    /**
     * The counter "have/need" on the right of the row, each written short past 999 ("1.2k"). Unless {@link #state}
     * set the row, it is done once {@code have} reaches {@code need} and open below. A negative {@code need} removes
     * the counter.
     */
    @Incubating
    public ChecklistComponent progress(int row, long have, long need) {
        if (!valid(row)) {
            return this;
        }
        Entry e = entries.get(row);
        if (need < 0) {
            e.counter = "";
            return this;
        }
        long shown = Math.max(0, Math.min(have, need));
        e.counter = SlotComponent.shortCount(shown) + "/" + SlotComponent.shortCount(need);
        if (!e.stateSet) {
            e.state = have >= need ? State.DONE : State.OPEN;
        }
        return this;
    }

    /** The counter as shown, empty for none. */
    @Incubating
    public String counter(int row) {
        return valid(row) ? entries.get(row).counter : "";
    }

    /** A line under the row while it is current, in the quieter ink; in its tooltip otherwise. Null or empty for none. */
    @Incubating
    public ChecklistComponent hint(int row, String hint) {
        if (valid(row)) {
            entries.get(row).hint = hint == null ? "" : hint;
            layout();
        }
        return this;
    }

    /** Tooltip lines for one row, in place of its cut label and hint. */
    @Incubating
    public ChecklistComponent tooltip(int row, String... lines) {
        if (valid(row)) {
            entries.get(row).tip = lines == null ? List.of() : List.of(lines);
        }
        return this;
    }

    /** The row drawn as current; {@link #AUTO} for the first open one, -1 for none. */
    @Incubating
    public ChecklistComponent current(int row) {
        this.current = row == AUTO || valid(row) ? row : -1;
        layout();
        return this;
    }

    /** The current row's index, resolved; -1 for none. */
    @Incubating
    public int current() {
        if (current != AUTO) {
            return current;
        }
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).state == State.OPEN) {
                return i;
            }
        }
        return -1;
    }

    /** A row's height without its hint, {@link #ROW_H} by default; 10 at least. */
    @Incubating
    public ChecklistComponent rowHeight(int rowHeight) {
        this.rowHeight = Math.max(10, rowHeight);
        layout();
        return this;
    }

    /** Called with a row's index when the player clicks it or presses Enter or Space on it; null keeps rows still. */
    @Incubating
    public ChecklistComponent onClick(IntConsumer onClick) {
        this.onClick = onClick;
        return this;
    }

    /** Takes one row out of the clicks and keys, drawn faint; {@code reason} shows as its tip. */
    @Incubating
    public ChecklistComponent disabled(int row, boolean on, String... reason) {
        if (valid(row)) {
            Entry e = entries.get(row);
            e.off = on;
            e.reason = on && reason != null ? List.of(reason) : List.of();
        }
        return this;
    }

    public ChecklistComponent active(boolean active) {
        super.active(active);
        return this;
    }

    @Override
    public ChecklistComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    /** The row under the keyboard, -1 for none. */
    @Incubating
    public int cursor() {
        return cursor;
    }

    private boolean valid(int row) {
        return row >= 0 && row < entries.size();
    }

    private boolean showsHint(int row) {
        return row == current() && !entries.get(row).hint.isEmpty();
    }

    private int blockHeight(int row) {
        return rowHeight + (showsHint(row) ? HINT_H : 0);
    }

    int rowY(int row) {
        int top = y;
        for (int i = 0; i < row; i++) {
            top += blockHeight(i) + GAP;
        }
        return top;
    }

    int rowAt(double my) {
        int top = y;
        for (int i = 0; i < entries.size(); i++) {
            int bottom = top + blockHeight(i);
            if (my >= top && my < bottom) {
                return i;
            }
            top = bottom + GAP;
        }
        return -1;
    }

    private void layout() {
        int total = 0;
        for (int i = 0; i < entries.size(); i++) {
            total += blockHeight(i) + (i > 0 ? GAP : 0);
        }
        h = total;
    }

    private boolean clickable(int row) {
        return onClick != null && active() && valid(row) && !entries.get(row).off;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        layout();
        Palette p = theme.palette();
        FrameStyle frame = theme.frame();
        int now = current();
        int hoverRow = hovered && isOver(mx, my) ? rowAt(my) : -1;
        int side = FrameStyle.checkboxSide(rowHeight);
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            int ry = rowY(i);
            int bh = blockHeight(i);
            boolean isCurrent = i == now;
            boolean lit = clickable(i) && (i == hoverRow || keyboardOn() && i == cursor);
            boolean live = active() && !e.off;
            int ink;
            int faint;
            if (isCurrent) {
                frame.plate(d, p, x, ry, w, bh, p.well(), live ? p.markInk() : p.wellEdge());
                ink = RowLook.ink(p, 0, false, live);
                faint = RowLook.softInk(p, ink);
            } else {
                if (lit) {
                    frame.row(d, p, x, ry, w, rowHeight, RowLook.tint(p, 1F));
                }
                ink = live ? p.text() : p.textFaint();
                faint = p.textFaint();
            }
            boolean done = e.state == State.DONE;
            int bx = x + PAD;
            int by = ry + (rowHeight - side) / 2;
            if (done) {
                frame.checkbox(d, p, bx, by, side, CheckboxComponent.State.ON, false, live);
            } else {
                frame.checkbox(d, p, bx, by, side, CheckboxComponent.State.OFF, lit, live);
                if (e.state == State.FAILED) {
                    IconArt cross = theme.mark(Icon.CLOSE);
                    cross.draw(d, bx + (side - cross.width()) / 2, by + (side - cross.height()) / 2, live ? p.bad() : faint, 1F);
                }
            }
            int textInk = done || e.state == State.FAILED ? faint : ink;
            int tx = bx + side + BOX_TEXT;
            int right = x + w - PAD - 1;
            int textY = RowLook.textY(ry, rowHeight);
            if (!e.counter.isEmpty()) {
                int cw = d.width(e.counter);
                d.text(e.counter, right - cw + 1, textY, done ? faint : ink);
                right -= cw + COUNTER_GAP;
            }
            d.text(d.ellipsize(e.label, Math.max(0, right - tx)), tx, textY, textInk);
            if (showsHint(i)) {
                d.text(d.ellipsize(e.hint, Math.max(0, x + w - PAD - tx)), tx, ry + rowHeight - 1, faint);
            }
        }
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        if (!visible() || !isOver(mx, my)) {
            return null;
        }
        int row = rowAt(my);
        if (!valid(row)) {
            return super.tooltipAt(mx, my);
        }
        Entry e = entries.get(row);
        if (e.off && !e.reason.isEmpty()) {
            return e.reason;
        }
        if (!e.tip.isEmpty()) {
            return e.tip;
        }
        List<String> lines = new ArrayList<>();
        int side = FrameStyle.checkboxSide(rowHeight);
        int room = w - 2 * PAD - 1 - side - BOX_TEXT;
        if (!e.counter.isEmpty()) {
            room -= TextMeasure.width(e.counter) + COUNTER_GAP;
        }
        boolean hintShown = showsHint(row) && TextMeasure.width(e.hint) <= w - 2 * PAD - side - BOX_TEXT;
        if (TextMeasure.width(e.label) > room || !e.hint.isEmpty() && !hintShown) {
            lines.add(e.label);
            if (!e.hint.isEmpty() && !hintShown) {
                lines.add(e.hint);
            }
            return lines;
        }
        return super.tooltipAt(mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!visible() || button != 0 || !isOver(mx, my)) {
            return false;
        }
        int row = rowAt(my);
        if (!clickable(row)) {
            return false;
        }
        cursor = row;
        BaseComponent.click();
        onClick.accept(row);
        return true;
    }

    @Override
    protected boolean navigable() {
        return onClick != null && active();
    }

    @Override
    protected void enter(boolean forward) {
        if (!clickable(cursor)) {
            cursor = step(forward ? -1 : entries.size(), forward ? 1 : -1);
        }
    }

    int step(int from, int dir) {
        for (int i = from + dir; i >= 0 && i < entries.size(); i += dir) {
            if (clickable(i)) {
                return i;
            }
        }
        return valid(from) ? from : -1;
    }

    @Override
    protected boolean activate() {
        if (!clickable(cursor)) {
            return false;
        }
        BaseComponent.click();
        onClick.accept(cursor);
        return true;
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        if (onClick == null || !active() || entries.isEmpty()) {
            return false;
        }
        switch (key) {
            case UP -> {
                int next = step(cursor, -1);
                if (next == cursor) {
                    return false;
                }
                cursor = next;
            }
            case DOWN -> {
                int next = step(cursor, 1);
                if (next == cursor) {
                    return false;
                }
                cursor = next;
            }
            case HOME -> cursor = step(-1, 1);
            case END -> cursor = step(entries.size(), -1);
            case ENTER, SPACE -> {
                return activate();
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    protected Box focusBox() {
        if (valid(cursor)) {
            return new Box("row", x, rowY(cursor), w, blockHeight(cursor));
        }
        return super.focusBox();
    }
}
