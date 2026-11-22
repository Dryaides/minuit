package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Accent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

/**
 * A row of joined toggle buttons that share their edges, like shadcn's Toggle Group: one plate cut
 * into equal items, rounded only at the two ends. An item that is on holds its hover face. In
 * {@link Mode#SINGLE} at most one item is on, in {@link Mode#MULTIPLE} any number. The arrows move
 * between items, Space or Enter toggles the one under the keyboard, and disabled items are skipped.
 */
public class ToggleGroupComponent extends BaseComponent {

    public enum Mode {
        SINGLE,
        MULTIPLE
    }

    /** How {@link #marked} shows its item. */
    @Incubating
    public enum MarkStyle {
        /** The default: a 1 px accent line under the label. */
        UNDERLINE,
        /** The idle face tinted a quarter of the way to the accent; on the chosen item, or a game sprite, the line. */
        FILL
    }

    private static final float MARK_FILL = 0.25F;

    private final Mode mode;
    private final List<Item> items = new ArrayList<>();
    private final Consumer<Set<Integer>> onChange;
    /** In {@link Mode#SINGLE}: a click on the item that is on keeps it on instead of clearing the group. */
    public boolean required;
    /** How the pushed segment shows; {@link PressStyle#OVERLAP} by default. */
    private PressStyle press = PressStyle.OVERLAP;
    private final List<IconArt> icons = new ArrayList<>();
    private final List<Icon> themeIcons = new ArrayList<>();
    /** The face an item wears while on, 0 for the theme's selection face. */
    private final List<Integer> tints = new ArrayList<>();
    /** Per item, how far its label moves down this frame, set by the row drawn under the labels. */
    private int[] shift = new int[0];
    private int placedX;
    private int placedW;
    private int placedY;
    private IntSupplier marked;
    private MarkStyle markStyle = MarkStyle.UNDERLINE;

    /** @param onChange the indexes that are on, after each change made by the player */
    public ToggleGroupComponent(Box box, List<String> labels, Mode mode, Set<Integer> on, Consumer<Set<Integer>> onChange) {
        super(box);
        this.mode = mode;
        this.onChange = onChange;
        Box[] cells = box.columns(labels.size(), 0);
        for (int i = 0; i < labels.size(); i++) {
            this.items.add(new Item(cells[i], labels.get(i), i));
            this.icons.add(null);
            this.themeIcons.add(null);
            this.tints.add(0);
        }
        this.placedX = this.x;
        this.placedY = this.y;
        this.placedW = this.w;
        layoutCells();
        set(on);
    }

    @Incubating
    public boolean required() {
        return this.required;
    }

    /**
     * A scroll or a layout moves this group's x and y, a row may narrow its w; the items follow here before any use
     * of theirs, cut again into equal cells when the width changed.
     */
    private void place() {
        if (this.w != this.placedW) {
            this.placedW = this.w;
            layoutCells();
        }
        int dx = this.x - this.placedX;
        int dy = this.y - this.placedY;
        if (dx == 0 && dy == 0) {
            return;
        }
        for (Item item : this.items) {
            item.x += dx;
            item.y += dy;
        }
        this.placedX = this.x;
        this.placedY = this.y;
    }

    /**
     * Cuts the group into cells starting at placedX: equal, unless a label would be cut in its equal cell. Then each
     * such cell gets the width its label needs, taken evenly from the cells with room to spare, none below its own need.
     * When the needs do not all fit in the width, the cells stay equal.
     */
    private void layoutCells() {
        int n = this.items.size();
        Box[] cells = new Box("group", this.placedX, this.placedY, this.w, this.h).columns(n, 0);
        int[] widths = new int[n];
        for (int i = 0; i < n; i++) {
            widths[i] = cells[i].w();
        }
        int[] need = new int[n];
        int[] full = new int[n];
        boolean cutSomewhere = false;
        long needSum = 0;
        long fullSum = 0;
        for (int i = 0; i < n; i++) {
            need[i] = cellNeed(i, widths[i], 0.75F);
            full[i] = Math.max(need[i], cellNeed(i, widths[i], 1F));
            cutSomewhere |= need[i] > widths[i];
            needSum += need[i];
            fullSum += full[i];
        }
        if (cutSomewhere && fullSum <= this.w) {
            need = full;
            needSum = fullSum;
        }
        if (cutSomewhere && needSum <= this.w) {
            boolean[] fixed = new boolean[n];
            int free = this.w;
            int open = n;
            for (int i = 0; i < n; i++) {
                if (need[i] > widths[i]) {
                    fixed[i] = true;
                    widths[i] = need[i];
                    free -= need[i];
                    open--;
                }
            }
            boolean again = open > 0;
            while (again) {
                again = false;
                int share = free / open;
                for (int i = 0; i < n; i++) {
                    if (!fixed[i] && need[i] > share) {
                        fixed[i] = true;
                        widths[i] = need[i];
                        free -= need[i];
                        open--;
                        again = open > 0;
                    }
                }
            }
            if (open > 0) {
                int share = free / open;
                int extra = free - share * open;
                for (int i = 0; i < n; i++) {
                    if (!fixed[i]) {
                        widths[i] = share + (extra-- > 0 ? 1 : 0);
                    }
                }
            } else {
                widths[n - 1] += free;
            }
        }
        int left = this.placedX;
        for (int i = 0; i < n; i++) {
            this.items.get(i).x = left;
            this.items.get(i).w = widths[i];
            left += widths[i];
        }
    }

    /**
     * The width item {@code i} needs to show its label uncut at {@code scale} of its size (the face keeps 6 px of
     * padding and shrinks a label down to 0.75 before cutting it); a themed icon's size is unknown here, so that
     * cell keeps {@code equal}.
     */
    private int cellNeed(int i, int equal, float scale) {
        String label = this.items.get(i).label;
        if (label.isEmpty() || this.themeIcons.get(i) != null) {
            return equal;
        }
        IconArt icon = this.icons.get(i);
        int iconW = icon == null ? 0 : icon.width() + 3;
        return (int) Math.ceil(TextMeasure.width(label) * scale) + 6 + iconW;
    }

    /** Draws {@code icon} on item {@code index}, left of its label, or alone when the label is empty. */
    @Incubating
    public ToggleGroupComponent icon(int index, IconArt icon) {
        this.icons.set(index, icon);
        this.placedW = -1;
        return this;
    }

    /** As {@link #icon(int, IconArt)}, looked up in the theme at draw time so the theme's own art wins. */
    @Incubating
    public ToggleGroupComponent icon(int index, Icon icon) {
        this.themeIcons.set(index, icon);
        return this;
    }

    /**
     * The face item {@code index} wears while it is on, instead of the theme's selection face (an era's colour);
     * 0 goes back to the theme's. {@link #selectedTint()} reads it back so the owning panel can take it as its accent.
     */
    @Incubating
    public ToggleGroupComponent tint(int index, int color) {
        this.tints.set(index, color);
        return this;
    }

    /** The {@link #tint} of the item that is on, or 0 when none is on or it has no tint; in {@link Mode#MULTIPLE} the lowest one on. */
    @Incubating
    public int selectedTint() {
        for (Item item : this.items) {
            if (item.on) {
                return this.tints.get(item.index);
            }
        }
        return 0;
    }

    /**
     * A 1 px line in the theme's accent under item {@code index}'s label, across its face, read on every frame;
     * -1 or out of range for none. For the value an automatic choice resolves to, beside the one chosen.
     */
    @Incubating
    public ToggleGroupComponent marked(IntSupplier index) {
        this.marked = index;
        return this;
    }

    /** The item {@link #marked} names now, or -1. */
    @Incubating
    public int markedIndex() {
        int at = this.marked == null ? -1 : this.marked.getAsInt();
        return at >= 0 && at < this.items.size() ? at : -1;
    }

    /** Sets how {@link #marked} shows its item; {@link MarkStyle#UNDERLINE} by default. */
    @Incubating
    public ToggleGroupComponent markStyle(MarkStyle style) {
        this.markStyle = style == null ? MarkStyle.UNDERLINE : style;
        return this;
    }

    @Incubating
    public MarkStyle markStyle() {
        return this.markStyle;
    }

    /** True when item {@code index} wears the {@link MarkStyle#FILL} face this frame. */
    private boolean filled(int index, FrameStyle style) {
        Item item = this.items.get(index);
        return this.markStyle == MarkStyle.FILL && markedIndex() == index && this.active && item.active && !item.on
                && !style.gameWidgets();
    }

    private static int markFill(Palette p, int idle) {
        return Shapes.mix(idle, p.accent() | 0xFF000000, MARK_FILL);
    }

    /** Under the label's 8 px cell, 4 px in from each side so it stays off every family's rim; the label's ink on a coloured face. */
    private void drawMark(Draw d, Theme theme) {
        int at = markedIndex();
        if (at < 0 || filled(at, theme.frame())) {
            return;
        }
        Item item = this.items.get(at);
        Palette p = theme.palette();
        boolean usable = this.active && item.active;
        boolean on = usable && item.on;
        int tint = this.tints.get(at);
        int ink = !usable ? p.disabledText() : on && tint != 0 ? Shapes.textOn(p, tint)
                : on ? p.primaryText() : p.accent();
        if (item.underY >= 0) {
            d.fill(item.x + 4, item.underY, item.x + item.w - 4, item.underY + 1, ink);
        }
    }

    public ToggleGroupComponent required(boolean value) {
        this.required = value;
        return this;
    }

    /** Sets how the pushed segment shows; {@link PressStyle#RAISED_SELECTED} is an option only, never a default. */
    public ToggleGroupComponent style(PressStyle press) {
        this.press = press;
        return this;
    }

    public PressStyle style() {
        return this.press;
    }

    public int count() {
        return this.items.size();
    }

    public boolean isOn(int index) {
        return this.items.get(index).on;
    }

    /** The indexes that are on, in order. */
    public Set<Integer> on() {
        Set<Integer> on = new TreeSet<>();
        for (Item item : this.items) {
            if (item.on) {
                on.add(item.index);
            }
        }
        return on;
    }

    /** Sets which items are on without telling the listener; in {@link Mode#SINGLE} only the lowest index is kept. */
    public void set(Set<Integer> on) {
        boolean taken = false;
        for (Item item : this.items) {
            item.on = on.contains(item.index) && !(this.mode == Mode.SINGLE && taken);
            taken |= item.on;
        }
    }

    /** Greys out item {@code index}: drawn disabled, skipped by clicks and by the keyboard; {@code tip} says why. */
    public ToggleGroupComponent disabled(int index, boolean disabled, String... tip) {
        Item item = this.items.get(index);
        item.active = !disabled;
        item.tooltip(tip);
        return this;
    }

    /** What a click or Space on item {@code index} does, under the selection rules of the mode. */
    public void toggle(int index) {
        Item hit = this.items.get(index);
        if (!this.active || !hit.active) {
            return;
        }
        if (this.mode == Mode.MULTIPLE) {
            hit.on = !hit.on;
        } else if (hit.on) {
            if (this.required) {
                return;
            }
            hit.on = false;
        } else {
            this.items.forEach(item -> item.on = item == hit);
        }
        this.onChange.accept(on());
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        place();
        for (Item item : this.items) {
            if (item.tooltip != null && item.isOver(mx, my)) {
                return item.tooltip;
            }
            if (item.cut && item.isOver(mx, my)) {
                return List.of(item.label);
            }
        }
        return super.tooltipAt(mx, my);
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        place();
        if (this.press != PressStyle.SEPARATE) {
            joined(d, theme);
            for (Item item : this.items) {
                item.draw(d, theme, mx, my, this.delta);
            }
            drawMark(d, theme);
            return;
        }
        for (Item item : this.items) {
            item.draw(d, theme, mx, my, this.delta);
        }
        drawMark(d, theme);
        Palette p = theme.palette();
        if (theme.frame().gameWidgets()) {
            return;
        }
        for (int i = 1; i < this.items.size(); i++) {
            int x = this.items.get(i).x;
            d.fill(x, this.y + 1, x + 1, this.y + this.h - 1, p.wellEdge());
        }
    }

    /** The plates of a joined row in {@link #press}; the items then draw only their labels on top. */
    private void joined(Draw d, Theme theme) {
        Palette p = theme.palette();
        int n = this.items.size();
        int[] xs = new int[n + 1];
        int[] faces = new int[n];
        boolean[] on = new boolean[n];
        for (int i = 0; i < n; i++) {
            Item item = this.items.get(i);
            boolean usable = item.active && this.active;
            xs[i] = item.x;
            on[i] = usable && item.on;
            int tint = this.tints.get(i);
            faces[i] = !usable ? p.disabled() : on[i] && tint != 0 ? Shapes.mix(tint, 0xFFFFFFFF, 0.10F * item.hoverAnim)
                    : on[i] ? Shapes.mix(p.primary(), p.primaryHover(), item.hoverAnim)
                    : Shapes.mix(p.raised(), p.raisedHover(), item.hoverAnim);
            if (filled(i, theme.frame())) {
                faces[i] = markFill(p, faces[i]);
            }
        }
        xs[n] = this.x + this.w;
        this.shift = this.press.row(d, p, theme.frame(), xs, this.y, this.h, faces, on);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active || button != 0) {
            return false;
        }
        place();
        for (Item item : this.items) {
            if (item.active && item.isOver(mx, my)) {
                item.click();
                toggle(item.index);
                return true;
            }
        }
        return false;
    }

    @Override
    public List<BaseComponent> stops() {
        place();
        return this.active ? this.items.stream().filter(item -> item.active).map(item -> (BaseComponent) item).toList()
                : List.of();
    }

    /**
     * One segment of a joined row or column: the plate runs past the inner edges and is cut there, so only the
     * ends get the frame's corners and a sunk segment shows its neighbours' edges beside it. Shared by the side rail.
     */
    static void segment(Draw d, Theme theme, int x, int y, int w, int h, boolean first, boolean last, boolean vertical,
                        int face, Shapes.Relief relief) {
        int reach = 8;
        int x0 = x;
        int y0 = y;
        int x1 = x + w;
        int y1 = y + h;
        if (vertical) {
            y0 = first ? y : y - reach;
            y1 = last ? y + h : y + h + reach;
        } else {
            x0 = first ? x : x - reach;
            x1 = last ? x + w : x + w + reach;
        }
        d.scissor(x, y, x + w, y + h);
        theme.frame().button(d, theme.palette(), x0, y0, x1 - x0, y1 - y0, null, face, relief);
        d.endScissor();
    }

    private final class Item extends BaseComponent {
        final String label;
        final int index;
        boolean on;
        /** True while the label shows cut with "...", from the last frame. */
        boolean cut;
        /** The row under the label's cell, from the last frame; -1 before one. */
        int underY = -1;

        Item(Box box, String label, int index) {
            super(box);
            this.label = label;
            this.index = index;
        }

        boolean first() {
            return this.index == 0;
        }

        boolean last() {
            return this.index == ToggleGroupComponent.this.items.size() - 1;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            Palette p = theme.palette();
            boolean usable = this.active && ToggleGroupComponent.this.active;
            FrameStyle style = theme.frame();
            ToggleGroupComponent group = ToggleGroupComponent.this;
            if (group.press != PressStyle.SEPARATE) {
                boolean on = usable && this.on;
                int tint = group.tints.get(this.index);
                int ink = !usable ? p.disabledText() : on && tint != 0 ? Shapes.textOn(p, tint)
                        : on ? p.primaryText() : p.raisedText();
                int sink = this.index < group.shift.length ? group.shift[this.index] : 0;
                face(d, theme, ink, sink, PressStyle.faceHeight(style, this.h), usable);
                return;
            }
            if (style.gameWidgets()) {
                boolean shown = usable && this.on;
                style.tab(d, p, this.x, this.y, this.w, this.h, shown, usable && (hovered || this.focused));
                int top = this.y + style.tabInset(this.h, shown) + (shown ? 2 : 1);
                int bottom = this.y + this.h - (shown ? 2 : 3);
                face(d, theme, style.tabText(p, shown, usable), top - this.y, bottom - top, usable);
                return;
            }
            int face;
            int text;
            if (!usable) {
                // never heavier than the idle segments: on a light chroma it stays as light as they are
                face = Shapes.luminance(p.disabled()) < Shapes.luminance(p.raised()) && !Accent.dark(p)
                        ? p.raised() : p.disabled();
                text = p.disabledText();
            } else if (this.on) {
                int tint = group.tints.get(this.index);
                face = tint != 0 ? Shapes.mix(tint, 0xFFFFFFFF, 0.10F * this.hoverAnim)
                        : theme.frame().selectedFace(p, this.hoverAnim);
                text = Shapes.textOn(p, face);
            } else {
                face = Shapes.mix(p.raised(), p.raisedHover(), this.hoverAnim);
                if (group.filled(this.index, style)) {
                    face = markFill(p, face);
                }
                text = p.raisedText();
            }
            segment(d, theme, this.x, this.y, this.w, this.h, first(), last(), false, face,
                    usable && this.on ? theme.frame().selectedRelief() : Shapes.Relief.RAISED);
            int sink = usable && this.on ? style.selectedTravel() : 0;
            face(d, theme, text, sink, this.h - style.buttonLip(this.h), usable);
        }

        /** The icon (if any) and label centred as one run in a face {@code height} tall whose top is {@code sink} below the item's. */
        private void face(Draw d, Theme theme, int ink, int sink, int height, boolean usable) {
            ToggleGroupComponent group = ToggleGroupComponent.this;
            IconArt icon = group.themeIcons.get(this.index) != null ? theme.icon(group.themeIcons.get(this.index))
                    : group.icons.get(this.index);
            boolean hasText = !this.label.isEmpty();
            int iconW = icon == null ? 0 : icon.width();
            int gap = icon != null && hasText ? 3 : 0;
            int room = this.w - 6 - iconW - gap;
            int fit = hasText ? d.shrunkWidth(this.label, Math.max(1, room), 0.75F) : 0;
            this.cut = hasText && d.width(this.label) * 0.75F > Math.max(1, room);
            this.underY = this.y + sink + (height - 8) / 2 + 8;
            int left = this.x + (this.w - iconW - gap - fit) / 2;
            if (icon != null) {
                icon.draw(d, left, this.y + sink + Math.max(0, (height - icon.height()) / 2), ink, usable ? 1F : 0.55F);
            }
            if (hasText) {
                d.textShrink(this.label, left + iconW + gap, this.y + sink, Math.max(1, room), height, 0.75F, ink);
            }
        }

        @Override
        protected boolean navigable() {
            return true;
        }

        @Override
        protected boolean activate() {
            if (!this.active) {
                return false;
            }
            click();
            toggle(this.index);
            return true;
        }

        @Override
        protected int focusCorner() {
            return first() || last() ? 3 : 0;
        }
    }
}
