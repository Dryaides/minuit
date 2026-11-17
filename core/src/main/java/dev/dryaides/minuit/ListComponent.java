package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Redraw;
import dev.dryaides.minuit.internal.Lists;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

/**
 * A scrolling list of rows drawn by a callback, with a thin scrollbar. A row may hold widgets
 * ({@link #rowWidgets}): they take the clicks, the keyboard and Tab before the row does. Hovered rows
 * glow in and out as a button does.
 */
public class ListComponent<T> extends BaseComponent implements Deselectable {

    /** Draws one row inside the box it is given. */
    public interface RowRenderer<T> {
        void draw(Draw d, Theme theme, T item, Box row, boolean hovered, boolean selected);
    }

    /** A click on a row outside its widgets: the item, its index, the mouse inside the row box. */
    public interface RowClick<T> {
        void clicked(T item, int index, int mouseX, int mouseY);
    }

    /** The widgets one row holds, placed inside {@code row}, the row's box with the list scrolled to the top. */
    public interface RowWidgets<T> {
        List<BaseComponent> build(T item, int index, Box row);
    }

    /** Room kept on the right for the scrollbar. */
    public static final int BAR = 6;

    private final int rowHeight;
    private final RowRenderer<T> renderer;
    private final RowClick<T> onClick;
    private List<T> items = new ArrayList<>();
    private List<String> emptyText = List.of();
    private RowWidgets<T> rowWidgets;
    /** Each row's widgets, moved up by the scroll as {@link ScrollComponent} moves its children. */
    private final List<List<BaseComponent>> widgets = new ArrayList<>();
    /** Rows of unequal height ({@link #rowHeights}); null keeps the fixed {@code rowHeight}. */
    private ToIntFunction<T> rowHeights;
    /** Top of each row in the content, one entry more than rows: the last is the content height. */
    private int[] tops;
    private final HoverGlows<T> glows = new HoverGlows<>();
    private CellEffects<T> cellFx;
    private final ScrollBar bar = new ScrollBar();
    private FrameStyle frame = FrameStyles.VANILLA;
    public T selected;
    /** False keeps the box at its declared height and scrolls on any overflow (see {@link ScrollComponent}). */
    public boolean fit = true;
    /** The declared height: the most the box takes. */
    public int max;
    private final Deselectable.State deselection = new Deselectable.State();

    public ListComponent(Box box, int rowHeight, RowRenderer<T> renderer, Consumer<T> onClick) {
        this(box, rowHeight, renderer, (item, index, mouseX, mouseY) -> onClick.accept(item));
    }

    public ListComponent(Box box, int rowHeight, RowRenderer<T> renderer, RowClick<T> onClick) {
        super(box);
        this.rowHeight = Math.max(1, rowHeight);
        this.renderer = renderer;
        this.onClick = onClick;
        this.max = this.h;
    }

    @Override
    void heightGiven(int h) {
        this.max = h;
        fitHeight();
    }

    /** Sizes the box by the scroll rule, never under one row so an empty list keeps a visible well. */
    private void fitHeight() {
        int content = contentHeight();
        if (this.items.isEmpty()) {
            // the well's 1 px edge on each side, as render draws the text inside it
            content = Math.max(content, RowLook.emptyHeight(this.emptyText, this.w - 2) + 2);
        }
        this.h = ScrollComponent.fitted(Math.max(this.rowHeight, content), this.max, this.fit);
    }

    /**
     * Gives each row its own height, in px, from its item (a sub-label row, a divider under 24 px); under 1 counts
     * as 1. The fixed height given to the constructor still sizes an empty list and one scroll step of the wheel.
     * Call it before {@link #setItems} or after: the rows lay out again either way.
     */
    @Incubating
    public ListComponent<T> rowHeights(ToIntFunction<T> heights) {
        this.rowHeights = heights;
        layoutRows();
        fitHeight();
        this.bar.content(contentHeight(), this.h);
        buildWidgets();
        return this;
    }

    private void layoutRows() {
        if (this.rowHeights == null) {
            this.tops = null;
            return;
        }
        this.tops = new int[this.items.size() + 1];
        for (int i = 0; i < this.items.size(); i++) {
            this.tops[i + 1] = this.tops[i] + Math.max(1, this.rowHeights.applyAsInt(this.items.get(i)));
        }
    }

    private int contentHeight() {
        return this.tops != null ? this.tops[this.items.size()] : this.items.size() * this.rowHeight;
    }

    private int top(int index) {
        return this.tops != null ? this.tops[index] : index * this.rowHeight;
    }

    private int heightOf(int index) {
        return this.tops != null ? this.tops[index + 1] - this.tops[index] : this.rowHeight;
    }

    /** The row holding content offset {@code offset}; equals the row count past the last row. */
    private int rowIndexAt(int offset) {
        if (this.tops == null) {
            return offset / this.rowHeight;
        }
        int found = Arrays.binarySearch(this.tops, 0, this.items.size() + 1, offset);
        return found >= 0 ? found : -found - 2;
    }

    /** Gives every row the widgets {@code build} makes, built again on each {@link #setItems}. */
    public ListComponent<T> rowWidgets(RowWidgets<T> build) {
        this.rowWidgets = build;
        buildWidgets();
        return this;
    }

    /**
     * Incubating. Runs {@code effects} on each row while it is in state {@code on}: {@link On#HOVER} under the
     * pointer, {@link On#SELECTED} for the selected item. The rows' boxes never move; the list's own edge clips them.
     * None (or null) removes them. Example: {@code list.cellEffect(On.HOVER, Effects.tint(0.5F))}.
     */
    @Incubating
    public ListComponent<T> cellEffect(On on, Effect... effects) {
        if (this.cellFx == null) {
            this.cellFx = new CellEffects<>();
        }
        this.cellFx.set(on, effects);
        if (this.cellFx.empty()) {
            this.cellFx = null;
        }
        return this;
    }

    public void setItems(List<T> items) {
        this.items = new ArrayList<>(Lists.withoutNulls(items));
        if (this.cellFx != null) {
            this.cellFx.clear();
        }
        layoutRows();
        fitHeight();
        this.bar.content(contentHeight(), this.h);
        buildWidgets();
    }

    private void buildWidgets() {
        this.widgets.clear();
        if (this.rowWidgets == null) {
            return;
        }
        for (int i = 0; i < this.items.size(); i++) {
            List<BaseComponent> row = new ArrayList<>(this.rowWidgets.build(this.items.get(i), i, rowBox(i, 0)));
            row.forEach(w -> w.y -= this.bar.offset());
            this.widgets.add(row);
        }
    }

    /** The widgets of the row at {@code index}, in screen coordinates as drawn now. */
    public List<BaseComponent> widgetsOf(int index) {
        return index >= 0 && index < this.widgets.size() ? List.copyOf(this.widgets.get(index)) : List.of();
    }

    public List<T> items() {
        return List.copyOf(this.items);
    }

    public double scroll() {
        return this.bar.offset();
    }

    public void setScroll(double scroll) {
        int before = this.bar.offset();
        this.bar.content(contentHeight(), this.h);
        this.bar.offset((int) scroll);
        follow(before);
    }

    /** Moves the row widgets by what the bar moved since {@code before}. */
    private void follow(int before) {
        int shift = this.bar.offset() - before;
        this.widgets.forEach(row -> row.forEach(w -> w.y -= shift));
    }

    /** Scrolls just enough for this row to be fully inside the list. */
    public void reveal(T item) {
        int index = this.items.indexOf(item);
        if (index < 0) {
            return;
        }
        int rowTop = top(index);
        int rowBottom = rowTop + heightOf(index);
        if (rowTop < this.bar.offset()) {
            setScroll(rowTop);
        } else if (rowBottom > this.bar.offset() + this.h) {
            setScroll(rowBottom - this.h);
        }
    }

    /** Scrolls the row holding {@code stop} into view; the panel calls it when the keyboard lands there. */
    void revealStop(BaseComponent stop) {
        for (int i = 0; i < this.widgets.size(); i++) {
            for (BaseComponent w : this.widgets.get(i)) {
                if (w == stop || w.stops().contains(stop)) {
                    reveal(this.items.get(i));
                    return;
                }
            }
        }
    }

    private int barX() {
        return ScrollBar.wellX(this.frame, this.x, this.w);
    }

    private Box rowBox(int index, int scrolled) {
        return new Box("row", this.x + 4, this.y + top(index) - scrolled, this.w - 8 - ScrollBar.room(this.frame), heightOf(index));
    }

    private List<BaseComponent> allWidgets() {
        List<BaseComponent> all = new ArrayList<>();
        this.widgets.forEach(all::addAll);
        return all;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        this.frame = theme.frame();
        fitHeight();
        this.bar.content(contentHeight(), this.h);
        this.frame.well(d, p, this.x, this.y, this.w, this.h, false);
        if (!this.focused) {
            allWidgets().forEach(w -> w.focused = false);
        }
        boolean in = hovered && mx < barX();
        int cx = in ? mx : Integer.MIN_VALUE;
        int cy = in ? my : Integer.MIN_VALUE;
        this.glows.frame(Redraw.quietClock());
        CellEffects<T> fx = this.cellFx;
        boolean jump = false;
        if (fx != null) {
            fx.frame();
            jump = motion() == MotionStyle.NONE;
        }
        d.scissor(this.x + 1, this.y + 1, this.x + this.w - 1, this.y + this.h - 1);
        int scroll = this.bar.offset();
        int first = rowIndexAt(scroll);
        for (int i = first; i < this.items.size(); i++) {
            int ry = this.y + top(i) - scroll;
            if (ry > this.y + this.h) {
                break;
            }
            T item = this.items.get(i);
            boolean rowHover = in && my >= ry && my < ry + heightOf(i);
            boolean isSelected = java.util.Objects.equals(item, this.selected);
            float glow = this.glows.of(item, rowHover);
            EffectSet cellNow = null;
            Box cell = null;
            if (fx != null && this.active) {
                cell = rowBox(i, scroll);
                int held = (rowHover ? 1 << On.HOVER.ordinal() : 0) | (isSelected ? 1 << On.SELECTED.ordinal() : 0);
                cellNow = fx.step(item, cell, held, theme.frame(), jump, Redraw.quietClock());
                CellEffects.begin(d, theme, cellNow, cell);
            }
            if (isSelected || glow > 0F) {
                theme.frame().row(d, p, this.x + 2, ry + 1, this.w - 4 - ScrollBar.room(this.frame), heightOf(i) - 2,
                        isSelected ? p.primary() : Shapes.mix(Shapes.alpha(p.raised(), 0), p.raised(), glow));
            }
            this.renderer.draw(d, theme, item, rowBox(i, scroll), rowHover, isSelected);
            for (BaseComponent w : widgetsOf(i)) {
                w.draw(d, theme, cx, cy, this.delta);
            }
            if (cellNow != null) {
                CellEffects.end(d, theme, cellNow, cell);
            }
        }
        if (this.items.isEmpty()) {
            RowLook.drawEmpty(d, p, this.emptyText, this.active, this.x + 1, this.y + 1, this.w - 2, this.h - 2);
        }
        d.endScissor();
        this.bar.content(contentHeight(), this.h);
        int barX = barX();
        this.bar.draw(d, theme, barX, this.y + 2, this.h - 4, hovered && this.bar.overThumb(mx, my, barX, this.y + 2, this.h - 4));
    }

    /** The row under the mouse, or null. Used for the row tooltips. */
    public T rowAt(double mx, double my) {
        int index = indexAt(mx, my);
        return index < 0 ? null : this.items.get(index);
    }

    /** The index of the row under the mouse, or -1. */
    public int indexAt(double mx, double my) {
        if (!isOver(mx, my) || mx >= barX()) {
            return -1;
        }
        int index = rowIndexAt((int) (my - this.y + this.bar.offset()));
        return index >= 0 && index < this.items.size() ? index : -1;
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        BaseComponent w = tipWidget(mx, my);
        return w != null ? w.tooltipAt(mx, my) : super.tooltipAt(mx, my);
    }

    @Override
    public Box tooltipAvoids(double mx, double my) {
        return tipBox(mx, my, false);
    }

    @Override
    public Box tooltipRoom(double mx, double my) {
        return tipBox(mx, my, true);
    }

    private Box tipBox(double mx, double my, boolean room) {
        BaseComponent w = tipWidget(mx, my);
        return w != null ? w.tooltipBox(mx, my, room) : null;
    }

    private BaseComponent tipWidget(double mx, double my) {
        for (BaseComponent w : widgetsOf(indexAt(mx, my))) {
            if (w.visible && w.tooltipAt(mx, my) != null) {
                return w;
            }
        }
        return null;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (!isOver(mx, my)) {
            return false;
        }
        setScroll(this.bar.offset() - Math.round(amount * this.rowHeight));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (this.active && button == 0 && isOver(mx, my) && mx >= barX()) {
            int before = this.bar.offset();
            this.bar.content(contentHeight(), this.h);
            boolean held = this.bar.press(mx, my, barX(), this.y + 2, this.h - 4);
            follow(before);
            return held;
        }
        int index = this.active ? indexAt(mx, my) : -1;
        if (index < 0) {
            return this.active && button == 0 && isOver(mx, my) && deselect();
        }
        for (BaseComponent w : allWidgets()) {
            w.focused = this.focused && w.visible && w.active && w.takesFocus() && w.isOver(mx, my);
        }
        for (BaseComponent w : widgetsOf(index)) {
            if (w.visible && w.mouseClicked(mx, my, button)) {
                return true;
            }
        }
        T row = this.items.get(index);
        Box box = rowBox(index, this.bar.offset());
        this.selected = row;
        click();
        this.onClick.clicked(row, index, (int) mx - box.x(), (int) my - box.y());
        return true;
    }

    /** Sets {@link #selected} from code: no callback runs, the list does not scroll to it. */
    @Incubating
    public ListComponent<T> selected(T selected) {
        this.selected = selected;
        return this;
    }

    @Incubating
    public T selected() {
        return this.selected;
    }

    /** Sets {@link #fit}. */
    @Incubating
    public ListComponent<T> fit(boolean fit) {
        this.fit = fit;
        return this;
    }

    @Incubating
    public boolean fit() {
        return this.fit;
    }

    /** Sets {@link #max}. */
    @Incubating
    public ListComponent<T> max(int max) {
        this.max = max;
        return this;
    }

    @Incubating
    public int max() {
        return this.max;
    }

    /**
     * Text shown centred in the box, in the faint ink, while there are no rows: one paragraph per argument, none
     * by default. For an icon, a title or an action button, put an {@link EmptyStateComponent} over the list instead.
     */
    @Incubating
    public ListComponent<T> emptyText(String... lines) {
        this.emptyText = lines == null ? List.of() : java.util.Arrays.asList(lines.clone());
        fitHeight();
        return this;
    }

    /** False keeps the selection when the player clicks the list's empty space or the panel clears ({@link Deselectable}). */
    @Incubating
    public ListComponent<T> deselectOnEmpty(boolean on) {
        this.deselection.on = on;
        return this;
    }

    /** Runs when the player clears the selection ({@link Deselectable}); the row click callback does not run. */
    @Incubating
    public ListComponent<T> onDeselect(Runnable callback) {
        this.deselection.onDeselect = callback;
        return this;
    }

    @Override
    @Incubating
    public boolean deselect() {
        return this.deselection.clear(this.selected != null, () -> this.selected = null);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean any = this.bar.dragging();
        this.bar.release();
        for (BaseComponent w : allWidgets()) {
            any |= w.mouseReleased(mx, my, button);
        }
        return any;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (this.bar.dragging()) {
            int before = this.bar.offset();
            this.bar.drag(my);
            follow(before);
            return true;
        }
        for (BaseComponent w : allWidgets()) {
            if (w.visible && w.mouseDragged(mx, my, button, dx, dy)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<BaseComponent> stops() {
        List<BaseComponent> stops = new ArrayList<>();
        for (BaseComponent w : allWidgets()) {
            if (w.visible && w.active) {
                stops.addAll(w.stops());
            }
        }
        return stops;
    }

    @Override
    protected boolean takesFocus() {
        return allWidgets().stream().anyMatch(BaseComponent::takesFocus);
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        for (BaseComponent w : allWidgets()) {
            if (w.focused && w.keyPressed(key, shift)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean charTyped(int codepoint) {
        for (BaseComponent w : allWidgets()) {
            if (w.focused && w.charTyped(codepoint)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick() {
        allWidgets().forEach(BaseComponent::tick);
    }
}
