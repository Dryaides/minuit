package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.RoundShapes;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Redraw;
import dev.dryaides.minuit.internal.FitCache;
import dev.dryaides.minuit.internal.Lists;

import dev.dryaides.minuit.internal.Maths;
import java.util.List;
import java.util.function.Consumer;

/**
 * Cards in rows of {@code columns}, each drawn by a callback: theme cards, thumbnails, player heads.
 * The cells share the width as {@link Box#columns} does; the grid is as tall as its rows, so a grid
 * taller than its place goes in a {@link ScrollComponent}. A renderer may draw up to {@code gapX / 2} and
 * {@code gapY / 2} pixels outside its cell, for a selection ring or a shadow.
 */
public class GridComponent<T> extends BaseComponent implements Deselectable {

    /** Draws one card inside the cell it is given. */
    public interface CellRenderer<T> {
        void draw(Draw d, Theme theme, T item, Box cell, boolean hovered, boolean selected);

        /**
         * The draw the grid calls, with the card's hover glow: 0 to 1, eased on {@link BaseComponent#clock}
         * as a button's. A renderer made by {@link #glowing} fades its hover with it; a plain one sees the
         * card hovered while the mouse is on it.
         */
        default void draw(Draw d, Theme theme, T item, Box cell, boolean hovered, float glow, boolean selected) {
            draw(d, theme, item, cell, hovered, selected);
        }
    }

    /** Draws one card with its hover glow, 0 at rest and 1 under the mouse. */
    public interface GlowingCell<T> {
        void draw(Draw d, Theme theme, T item, Box cell, float glow, boolean selected);
    }

    /** A renderer that fades its hover look in and out with the glow. */
    public static <T> CellRenderer<T> glowing(GlowingCell<T> cell) {
        return new CellRenderer<>() {
            @Override
            public void draw(Draw d, Theme theme, T item, Box box, boolean hovered, boolean selected) {
                cell.draw(d, theme, item, box, hovered ? 1F : 0F, selected);
            }

            @Override
            public void draw(Draw d, Theme theme, T item, Box box, boolean hovered, float glow, boolean selected) {
                cell.draw(d, theme, item, box, glow, selected);
            }
        };
    }

    /**
     * A card with a 16:9 picture above its label, the picture a placeholder until its {@link AsyncImage}
     * is ready: a map catalogue, a gallery. Hover fades a ring in, the selected one wears the accent ring.
     */
    public static <T> CellRenderer<T> thumbnails(java.util.function.Function<T, AsyncImage> image,
                                                 java.util.function.Function<T, String> label) {
        return thumbnails(image, label, null, null);
    }

    /**
     * {@link #thumbnails(java.util.function.Function, java.util.function.Function)} with two overlays on the
     * picture: a badge at its top right ("Installed", "NEW") and a strip along its bottom (an author, a size).
     * The card lifts a pixel under the pointer as {@link CardComponent} does, and the selected one wears a 2 px
     * accent ring. Either function may be null or give null for nothing.
     */
    @Incubating
    public static <T> CellRenderer<T> thumbnails(java.util.function.Function<T, AsyncImage> image,
                                                 java.util.function.Function<T, String> label,
                                                 java.util.function.Function<T, String> badge,
                                                 java.util.function.Function<T, String> strip) {
        FitCache labels = new FitCache();
        FitCache strips = new FitCache();
        boolean rich = badge != null || strip != null;
        return glowing((d, theme, item, cell, glow, selected) -> {
            Palette p = theme.palette();
            FrameStyle f = theme.frame();
            int lift = rich && glow >= 0.5F ? 1 : 0;
            int cx = cell.x();
            int cy = cell.y() - lift;
            int cw = cell.w();
            int ch = cell.h();
            f.section(d, p, cx, cy, cw, ch);
            if (selected && rich) {
                RoundShapes.ringFor(f, d, cx - 1, cy - 1, cw + 2, ch + 2, f.corner() + 1, p.accent());
                RoundShapes.ringFor(f, d, cx - 2, cy - 2, cw + 4, ch + 4, f.corner() + 2, p.accent());
            } else if (selected || glow > 0F) {
                RoundShapes.ringFor(f, d, cx - 1, cy - 1, cw + 2, ch + 2, f.corner() + 1,
                        selected ? p.accent() : Shapes.mix(Shapes.alpha(p.wellEdge(), 0), p.wellEdge(), glow));
            }
            int thumbW = Math.min(cw - 8, (ch - 18) * 16 / 9);
            int thumbH = thumbW * 9 / 16;
            int tx = cx + (cw - thumbW) / 2;
            int ty = cy + 4;
            AsyncImage.draw(d, p, image.apply(item), tx, ty, thumbW, thumbH);
            String under = strip == null ? null : strip.apply(item);
            if (under != null && !under.isEmpty() && thumbH >= 12) {
                d.fill(tx, ty + thumbH - 10, tx + thumbW, ty + thumbH, Shapes.alpha(0xFF000000, 0xA0));
                d.text(strips.fit(d, item, under, thumbW - 4).cut(), tx + 2, ty + thumbH - 9, 0xFFFFFFFF);
            }
            String mark = badge == null ? null : badge.apply(item);
            if (mark != null && !mark.isEmpty()) {
                int bw = TextMeasure.width(mark) + 3;
                if (bw <= thumbW - 4) {
                    f.plate(d, p, tx + thumbW - bw - 2, ty + 2, bw, BadgeComponent.HEIGHT, p.primary(), 0);
                    d.text(mark, tx + thumbW - bw, ty + 4, p.primaryText());
                }
            }
            d.centered(labels.fit(d, item, label.apply(item), cw - 6).cut(), cx + cw / 2,
                    cy + ch - 12, selected ? p.text() : p.textSoft());
        });
    }

    private final int columns;
    private int minCell;
    private final int cellHeight;
    private final int gapX;
    private final int gapY;
    private final CellRenderer<T> renderer;
    private final Consumer<T> onClick;
    private List<T> items = List.of();
    private List<String> emptyText = List.of();
    private final int declaredH;
    private int cursor;
    private final HoverGlows<T> glows = new HoverGlows<>();
    private CellEffects<T> cellFx;
    private T selected;
    private final Deselectable.State deselection = new Deselectable.State();

    /** @param box its x, y and width; the height follows the items */
    public GridComponent(Box box, int columns, int cellHeight, int gapX, int gapY, List<T> items, CellRenderer<T> renderer,
                 Consumer<T> onClick) {
        super(box);
        this.declaredH = Math.max(0, box.h());
        this.columns = Math.max(1, columns);
        this.cellHeight = cellHeight;
        this.gapX = gapX;
        this.gapY = gapY;
        this.renderer = renderer;
        this.onClick = onClick;
        setItems(items);
    }

    public T selected() {
        return this.selected;
    }

    public void setItems(List<T> items) {
        this.items = Lists.withoutNulls(items);
        if (this.cellFx != null) {
            this.cellFx.clear();
        }
        fitHeight();
    }

    /**
     * Incubating. Runs {@code effects} on each cell while it is in state {@code on}: {@link On#HOVER} under the
     * pointer, {@link On#SELECTED} for the selected item, {@link On#FOCUS} under the keyboard cursor. A lifted cell
     * is drawn over its neighbours with the family's shadow at its resting cell; no cell box moves, and a
     * {@link ScrollComponent} lets the lift of a cell in its top row show past its edge. None (or null) removes them.
     * Example: {@code grid.cellEffect(On.HOVER, Effects.lift(1))}.
     */
    @Incubating
    public GridComponent<T> cellEffect(On on, Effect... effects) {
        if (this.cellFx == null) {
            this.cellFx = new CellEffects<>();
        }
        this.cellFx.set(on, effects);
        if (this.cellFx.empty()) {
            this.cellFx = null;
        }
        return this;
    }

    @Override
    int bleedTop() {
        return this.cellFx == null ? super.bleedTop() : Math.max(super.bleedTop(), this.cellFx.bleedTop());
    }

    @Override
    int bleedBottom() {
        return this.cellFx == null ? super.bleedBottom() : Math.max(super.bleedBottom(), this.cellFx.bleedBottom());
    }

    @Override
    int bleedLeft() {
        return this.cellFx == null ? super.bleedLeft() : Math.max(super.bleedLeft(), this.cellFx.bleed().left());
    }

    @Override
    int bleedRight() {
        return this.cellFx == null ? super.bleedRight() : Math.max(super.bleedRight(), this.cellFx.bleed().right());
    }

    @Override
    boolean bleedShowing() {
        return super.bleedShowing() || this.cellFx != null && this.cellFx.outward;
    }

    @Override
    int bleedFromY() {
        return this.cellFx != null && this.cellFx.maxLift > 0 ? this.cellFx.liftedTop : super.bleedFromY();
    }

    @Override
    int bleedToY() {
        return this.cellFx != null && this.cellFx.maxLift > 0 ? this.cellFx.liftedBottom : super.bleedToY();
    }

    @Override
    int liftNow() {
        return this.cellFx == null ? super.liftNow() : Math.max(super.liftNow(), this.cellFx.maxLift);
    }

    /**
     * Lets the columns follow the width: as many as fit cells at least {@code width} wide, up to the columns given
     * at construction, at least one. A grid pushed narrower by a {@link DrawerComponent#push} sheet goes from three
     * columns to two. 0, the default, keeps the columns fixed.
     */
    @Incubating
    public GridComponent<T> minCellWidth(int width) {
        this.minCell = Math.max(0, width);
        fitHeight();
        return this;
    }

    /** The columns at the current width. */
    @Incubating
    public int columns() {
        if (this.minCell <= 0) {
            return this.columns;
        }
        return Math.max(1, Math.min(this.columns, (this.w + this.gapX) / (this.minCell + this.gapX)));
    }

    @Override
    void widthGiven(int w) {
        this.w = w;
        fitHeight();
    }

    private void fitHeight() {
        int columns = columns();
        int rows = (this.items.size() + columns - 1) / columns;
        this.h = Math.max(0, rows * (this.cellHeight + this.gapY) - this.gapY);
        if (this.items.isEmpty()) {
            int empty = RowLook.emptyHeight(this.emptyText, this.w);
            this.h = this.declaredH > 0 ? Math.min(empty, this.declaredH) : empty;
        }
    }

    public List<T> items() {
        return this.items;
    }

    public GridComponent<T> selected(T item) {
        this.selected = item;
        return this;
    }

    /** The cell of the item at {@code index}, in screen coordinates. */
    public Box cell(int index) {
        int columns = columns();
        Box row = new Box("cell", this.x, this.y + index / columns * (this.cellHeight + this.gapY), this.w,
                this.cellHeight);
        return row.columns(columns, this.gapX)[index % columns];
    }

    /** The item under the mouse, or null; the gaps hold none. */
    public T itemAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        int pitch = this.cellHeight + this.gapY;
        int from = 0;
        int to = this.items.size();
        if (this.gapY >= 0 && pitch > 0) {
            int row = (int) Math.floor((my - this.y) / pitch);
            from = Math.max(0, (row - 1) * columns());
            to = (int) Math.min(to, (long) (row + 2) * columns());
        }
        for (int i = from; i < to; i++) {
            if (cell(i).contains(mx, my)) {
                return this.items.get(i);
            }
        }
        return null;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (this.minCell > 0) {
            fitHeight();
        }
        T over = this.active() && hovered ? itemAt(mx, my) : null;
        this.glows.frame(Redraw.quietClock());
        if (this.items.isEmpty()) {
            RowLook.drawEmpty(d, theme.palette(), this.emptyText, this.active(), this.x, this.y, this.w, this.h);
        }
        if (this.cellFx != null) {
            renderWithEffects(d, theme, over, this.cellFx);
            return;
        }
        for (int i = 0; i < this.items.size(); i++) {
            T item = this.items.get(i);
            boolean on = item.equals(over);
            this.renderer.draw(d, theme, item, cell(i), on, this.glows.of(item, on), item.equals(this.selected));
        }
    }

    private void renderWithEffects(Draw d, Theme theme, T over, CellEffects<T> fx) {
        fx.frame();
        boolean jump = motion() == MotionStyle.NONE;
        boolean bouncy = motion() == MotionStyle.BOUNCY;
        long now = Redraw.quietClock();
        int cursorAt = keyboardOn() ? this.cursor : -1;
        boolean lifted = false;
        for (int i = 0; i < this.items.size(); i++) {
            T item = this.items.get(i);
            boolean on = item.equals(over);
            boolean chosen = item.equals(this.selected);
            Box cell = cell(i);
            int held = (on ? 1 << On.HOVER.ordinal() : 0) | (chosen ? 1 << On.SELECTED.ordinal() : 0)
                    | (i == cursorAt ? 1 << On.FOCUS.ordinal() : 0);
            EffectSet s = this.active() ? fx.step(item, cell, held, theme.frame(), jump, bouncy, now) : null;
            float glow = this.glows.of(item, on);
            if (s != null && (s.lift > 0 || s.outward() > 0)) {
                lifted = true;
                continue;
            }
            CellEffects.begin(d, theme, s, cell);
            this.renderer.draw(d, theme, item, cell, on, glow, chosen);
            CellEffects.end(d, theme, s, cell);
        }
        if (!lifted) {
            return;
        }
        for (int i = 0; i < this.items.size(); i++) {
            T item = this.items.get(i);
            EffectSet s = fx.of(item);
            if (s == null || s.lift == 0 && s.outward() == 0) {
                continue;
            }
            Box cell = cell(i);
            CellEffects.begin(d, theme, s, cell);
            this.renderer.draw(d, theme, item, cell, item.equals(over), this.glows.peek(item), item.equals(this.selected));
            CellEffects.end(d, theme, s, cell);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        T item = this.active() && button == 0 ? itemAt(mx, my) : null;
        if (item == null) {
            return this.active() && button == 0 && isOver(mx, my) && deselect();
        }
        this.cursor = this.items.indexOf(item);
        this.selected = item;
        click();
        this.onClick.accept(item);
        return true;
    }

    /**
     * Text shown centred in the box, in the faint ink, while there are no cells: one paragraph per argument, none
     * by default. For an icon, a title or an action button, put an {@link EmptyStateComponent} over the grid instead.
     */
    @Incubating
    public GridComponent<T> emptyText(String... lines) {
        this.emptyText = lines == null ? List.of() : java.util.Arrays.asList(lines.clone());
        fitHeight();
        return this;
    }

    /** False keeps the selection when the player clicks the grid's empty space or the panel clears ({@link Deselectable}). */
    @Incubating
    public GridComponent<T> deselectOnEmpty(boolean on) {
        this.deselection.on = on;
        return this;
    }

    /** Runs when the player clears the selection ({@link Deselectable}); the card click callback does not run. */
    @Incubating
    public GridComponent<T> onDeselect(Runnable callback) {
        this.deselection.onDeselect = callback;
        return this;
    }

    @Override
    @Incubating
    public boolean deselect() {
        return this.deselection.clear(this.selected != null, () -> this.selected = null);
    }

    @Override
    protected boolean navigable() {
        return !this.items.isEmpty();
    }

    /** The keyboard lands on the selected card, else on the first card forward and the last one back. */
    @Override
    protected void enter(boolean forward) {
        int chosen = this.selected == null ? -1 : this.items.indexOf(this.selected);
        this.cursor = chosen >= 0 ? chosen : forward ? 0 : this.items.size() - 1;
    }

    /** The arrows move between cards; past the first or the last one they leave the grid. */
    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        int at = Maths.clamp(this.cursor, 0, Math.max(0, this.items.size() - 1));
        int target = switch (key) {
            case LEFT -> at % columns() == 0 ? -1 : at - 1;
            case RIGHT -> at % columns() == columns() - 1 ? -1 : at + 1;
            case UP -> at - columns();
            case DOWN -> at + columns();
            default -> -1;
        };
        if (target < 0 || target >= this.items.size()) {
            return false;
        }
        this.cursor = target;
        return true;
    }

    @Override
    protected boolean activate() {
        if (this.items.isEmpty()) {
            return false;
        }
        this.selected = this.items.get(Maths.clamp(this.cursor, 0, this.items.size() - 1));
        click();
        this.onClick.accept(this.selected);
        return true;
    }

    @Override
    protected Box focusBox() {
        return this.items.isEmpty() ? box() : cell(Maths.clamp(this.cursor, 0, this.items.size() - 1));
    }
}
