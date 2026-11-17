package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.IntConsumer;

/**
 * A grid of slot wells, laid out by {@link SlotLayout#grid}. Over menu slots it draws the wells and the
 * hover under the game's items; in display mode ({@link #items} or a callback) it draws the items too
 * and a click only calls back. The keyboard sees one stop: the arrows move a cell cursor, Enter or Space
 * clicks the cell under it.
 *
 * <p>{@link #paged} turns it into a window of {@code rows * cols} cells over a longer run of slots (a 189-slot
 * stash at 27 a page): the cell indices the callbacks, {@link #item}, {@link #marked} and {@link #dragged} take
 * are then slot numbers, and {@link #pager} makes the "&lt; n/m &gt;" buttons.
 */
public class SlotGridComponent extends BaseComponent implements ItemSource, ItemDropTarget {

    public final int rows;
    public final int cols;
    private ItemView[] items;
    private long[] counts;
    private boolean[] marks;
    private boolean[] dragged;
    private Rarity[] rarities;
    private int[] rarityArgb;
    private int page;
    private boolean paged;
    private IntConsumer onPage;
    private BiConsumer<Integer, Integer> onClick;
    private BiConsumer<Integer, Integer> onPress;
    private BiPredicate<Integer, ItemView> onDrop;
    private boolean keys;
    private BiPredicate<Integer, Boolean> menuKey;
    private BiFunction<Integer, ItemView, List<String>> tipLines;
    private int cursor;
    private String emptyText;
    private final int pitch;
    private final int inset;
    private final boolean wells;

    /** @param grid from {@link SlotLayout#grid}, {@code cols * 18} by {@code rows * 18} */
    public SlotGridComponent(Box grid, int rows, int cols) {
        this(grid, rows, cols, SlotLayout.PITCH, 0, true);
    }

    /**
     * A grid of cells {@code pitch} apart, the first {@code inset} px in from the box, drawn as slot wells or,
     * with {@code wells} false, as bare 16 px items centred in the cell (the subclass draws what lies under).
     */
    protected SlotGridComponent(Box grid, int rows, int cols, int pitch, int inset, boolean wells) {
        super(grid);
        if (grid.w() != 2 * inset + cols * pitch || grid.h() != 2 * inset + rows * pitch) {
            throw new IllegalArgumentException(grid + " is not " + rows + " by " + cols + " cells of " + pitch);
        }
        this.pitch = pitch;
        this.inset = inset;
        this.wells = wells;
        this.rows = rows;
        this.cols = cols;
        this.items = new ItemView[rows * cols];
        this.counts = new long[rows * cols];
        this.marks = new boolean[rows * cols];
        this.dragged = new boolean[rows * cols];
        this.rarities = new Rarity[rows * cols];
        this.rarityArgb = new int[rows * cols];
    }

    /**
     * Makes the grid a window over {@code total} slots, {@code rows * cols} of them at a time, page 0 first.
     * Every page's slots share the grid's place: over menu slots the host asks {@link #shows} from its
     * {@code showsSlot} and the wells follow the page. Call it before filling the grid; it empties the cells.
     */
    @Incubating
    public SlotGridComponent paged(int total) {
        int size = Math.max(0, total);
        this.items = new ItemView[size];
        this.counts = new long[size];
        this.marks = new boolean[size];
        this.dragged = new boolean[size];
        this.rarities = new Rarity[size];
        this.rarityArgb = new int[size];
        this.paged = true;
        this.page = Math.min(this.page, pages() - 1);
        this.cursor = 0;
        return this;
    }

    /** Pages of a paged grid, at least 1; 1 for a grid that is not paged. */
    @Incubating
    public int pages() {
        return Math.max(1, (this.items.length + cells() - 1) / cells());
    }

    /** The page shown, from 0. */
    @Incubating
    public int page() {
        return this.page;
    }

    /** Shows page {@code n}, kept inside 0 and the last page; calls {@link #onPage} when it changed. */
    @Incubating
    public SlotGridComponent page(int n) {
        int next = Math.max(0, Math.min(n, pages() - 1));
        if (next != this.page) {
            this.page = next;
            this.cursor = Math.max(0, Math.min(this.cursor, shownCells() - 1));
            if (this.onPage != null) {
                this.onPage.accept(next);
            }
        }
        return this;
    }

    /** Runs after the page changed, from a button, the wheel or {@link #page(int)}: a host that asks the server for it. */
    @Incubating
    public SlotGridComponent onPage(IntConsumer page) {
        this.onPage = page;
        return this;
    }

    /** True when slot {@code slot} (0 up to the paged total) is on the page shown: the host's {@code showsSlot}. */
    @Incubating
    public boolean shows(int slot) {
        return slot >= this.page * cells() && slot < this.page * cells() + shownCells();
    }

    /** The "&lt; n/m &gt;" buttons for this grid, hidden while there is one page. Place and add it yourself. */
    @Incubating
    public PagerComponent pager(Box box) {
        return new PagerComponent(box, this::page, this::pages, this::page);
    }

    private int cells() {
        return this.rows * this.cols;
    }

    /** Cells holding a slot on this page: fewer than {@code rows * cols} on a last page that is not full. */
    private int shownCells() {
        return this.paged ? Math.min(cells(), this.items.length - this.page * cells()) : cells();
    }

    /** The slot number of a cell on this page. */
    private int slot(int cell) {
        return this.page * cells() + cell;
    }

    /** Display mode: the items in reading order, null for an empty cell; cells past the list empty. */
    public SlotGridComponent items(List<ItemView> shown) {
        for (int i = 0; i < this.items.length; i++) {
            ItemView view = i < shown.size() ? shown.get(i) : null;
            item(i, view, view == null ? 0 : view.count());
        }
        return this;
    }

    /** Display mode: one cell, with a count past what a stack holds. */
    public SlotGridComponent item(int index, ItemView shown, long count) {
        this.items[index] = shown;
        this.counts[index] = count;
        return this;
    }

    public ItemView item(int index) {
        return this.items[index];
    }

    /** Display mode: the cell index and the mouse button of a click. */
    public SlotGridComponent onClick(BiConsumer<Integer, Integer> indexAndButton) {
        this.onClick = indexAndButton;
        return this;
    }

    /**
     * Display mode: a mouse press on a cell goes here instead of {@link #onClick}, for a host that plays the
     * whole gesture (press, drag, release); Enter on the cursor still clicks.
     */
    public SlotGridComponent onPress(BiConsumer<Integer, Integer> indexAndButton) {
        this.onPress = indexAndButton;
        return this;
    }

    /**
     * Lines added under a cell's item tooltip, the game's own lines kept above: a price, in red with
     * {@code "&c"} when the player cannot pay. Gets the item index and the item; null or empty adds nothing.
     */
    @Incubating
    public SlotGridComponent tipLines(BiFunction<Integer, ItemView, List<String>> indexAndItem) {
        this.tipLines = indexAndItem;
        return this;
    }

    /** Display mode: takes an item handed in from outside the kit on a cell; the test says whether it took it. */
    public SlotGridComponent onDrop(BiPredicate<Integer, ItemView> indexAndItem) {
        this.onDrop = indexAndItem;
        return this;
    }

    /**
     * Over menu slots: the grid becomes a keyboard and controller stop. The arrows move the cell cursor,
     * Enter or Space is a left click on the menu slot under it and Shift+Enter a quick move, sent by the
     * container screen as the mouse would. Off by default.
     */
    public SlotGridComponent keys(boolean on) {
        this.keys = on;
        return this;
    }

    /**
     * Set by the container screen: what Enter ({@code false}) or Shift+Enter ({@code true}) does on a cell
     * while the grid holds the menu; true when the screen sent a click.
     */
    @Incubating
    public void menuKey(BiPredicate<Integer, Boolean> cellAndQuick) {
        this.menuKey = cellAndQuick;
    }

    private boolean menuKeys() {
        return this.keys && this.menuKey != null && holdsMenu();
    }

    /** Lights a cell like the hover while a carried stack is dragged over it, as the game lights the drag. */
    public SlotGridComponent dragged(int index, boolean on) {
        this.dragged[index] = on;
        return this;
    }

    public SlotGridComponent marked(int index, boolean on) {
        this.marks[index] = on;
        return this;
    }

    /** Frames slot {@code index} in {@code rarity}, as {@link SlotComponent#rarity(Rarity)}; null clears it. */
    @Incubating
    public SlotGridComponent rarity(int index, Rarity rarity) {
        return rarity(index, rarity, 0);
    }

    /** As {@link #rarity(int, Rarity)} in {@code argb}; 0 takes the theme's colour. */
    @Incubating
    public SlotGridComponent rarity(int index, Rarity rarity, int argb) {
        this.rarities[index] = rarity;
        this.rarityArgb[index] = argb;
        return this;
    }

    @Incubating
    public Rarity rarity(int index) {
        return this.rarities[index];
    }

    /**
     * Text drawn centred over the grid, in the faint ink, while it holds no item on any page, as
     * {@link TableComponent#emptyText} does for rows. Only a grid the mod fills (a click, press or drop callback
     * set): one over menu slots has its items in the game's slots and shows none. Null, the default, draws nothing.
     */
    @Incubating
    public SlotGridComponent emptyText(String text) {
        this.emptyText = text;
        return this;
    }

    private boolean hasItems() {
        for (ItemView view : this.items) {
            if (view != null) {
                return true;
            }
        }
        return false;
    }

    /** True over menu slots: nothing shown and nothing to call, so the container screen gives the click to the game. */
    public boolean holdsMenu() {
        if (this.onClick != null || this.onPress != null || this.onDrop != null) {
            return false;
        }
        for (ItemView view : this.items) {
            if (view != null) {
                return false;
            }
        }
        return true;
    }

    /** The cell under the mouse, or -1 outside. */
    public int cellAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return -1;
        }
        double lx = mx - this.x - this.inset;
        double ly = my - this.y - this.inset;
        if (lx < 0 || ly < 0 || lx >= this.cols * this.pitch || ly >= this.rows * this.pitch) {
            return -1;
        }
        int cell = (int) (ly / this.pitch) * this.cols + (int) (lx / this.pitch);
        return cell < shownCells() ? cell : -1;
    }

    /** Screen x of the cell's 16 px item: 1 px into an 18 px well, 2 px into a 20 px HUD cell. */
    public int itemX(int index) {
        return cellBox(index).x() + (this.wells ? 1 : (this.pitch - 16) / 2);
    }

    /** Screen y of the cell's 16 px item. */
    public int itemY(int index) {
        return cellBox(index).y() + (this.wells ? 1 : (this.pitch - 16) / 2);
    }

    /** The cell's well, screen coordinates. */
    public Box cellBox(int index) {
        return new Box("slot" + index, this.x + this.inset + index % this.cols * this.pitch,
                this.y + this.inset + index / this.cols * this.pitch, this.pitch, this.pitch);
    }

    /** One well per cell while it holds the menu: an 18 px well, or a 20 px cell on a standalone HUD bar. */
    @Override
    protected List<SlotLayout.Well> menuWells() {
        if (!holdsMenu()) {
            return List.of();
        }
        List<SlotLayout.Well> out = new ArrayList<>(shownCells());
        for (int i = 0; i < shownCells(); i++) {
            out.add(new SlotLayout.Well(cellBox(i), 0, 0));
        }
        return out;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        int over = hovered ? cellAt(mx, my) : -1;
        renderUnder(d, theme);
        for (int i = 0; i < shownCells(); i++) {
            Box cell = cellBox(i);
            int s = slot(i);
            if (this.wells) {
                SlotComponent.cell(d, theme, cell.x(), cell.y(), this.items[s], this.counts[s], null,
                        i == over || this.dragged[s], this.marks[s], this.rarities[s], this.rarityArgb[s], this.active);
            } else {
                SlotComponent.rarityFrame(d, theme, cell.x(), cell.y(), this.pitch, this.pitch, this.rarities[s],
                        this.rarityArgb[s], this.active);
                SlotComponent.items(d, theme, cell.x(), cell.y(), (this.pitch - 16) / 2, this.items[s],
                        this.counts[s], null, i == over || this.dragged[s]);
            }
        }
        if (this.emptyText != null && !this.emptyText.isEmpty() && !holdsMenu() && !hasItems()) {
            RowLook.drawEmpty(d, theme.palette(), this.emptyText, this.active, this.x, this.y, this.w, this.h);
        }
        renderOver(d, theme);
    }

    /** Before the cells: what a subclass draws under them. */
    protected void renderUnder(Draw d, Theme theme) {
    }

    /** After the cells: what a subclass draws over them. */
    protected void renderOver(Draw d, Theme theme) {
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        int cell = cellAt(mx, my);
        if (cell < 0) {
            return null;
        }
        int index = slot(cell);
        ItemView item = this.items[index];
        List<String> extra = item == null || this.tipLines == null ? null : this.tipLines.apply(index, item);
        if (extra != null && !extra.isEmpty()) {
            Tip.Builder card = Tip.card().item(item);
            for (String line : extra) {
                card.line(line == null ? "" : line);
            }
            return TipLines.of(card.build());
        }
        List<String> name = SlotComponent.nameTip(item);
        return name != null ? name : super.tooltipAt(mx, my);
    }

    @Override
    public ItemView itemAt(double mx, double my) {
        int cell = cellAt(mx, my);
        return cell < 0 ? null : this.items[slot(cell)];
    }

    @Override
    public List<Drop> dropTargets() {
        if (this.onDrop == null || !this.active) {
            return List.of();
        }
        List<Drop> out = new ArrayList<>(shownCells());
        for (int i = 0; i < shownCells(); i++) {
            int index = slot(i);
            out.add(new Drop(cellBox(i), item -> this.onDrop.test(index, item)));
        }
        return out;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int cell = cellAt(mx, my);
        if (this.onClick == null && this.onPress == null || !this.active || cell < 0) {
            return false;
        }
        this.cursor = cell;
        (this.onPress != null ? this.onPress : this.onClick).accept(slot(cell), button);
        return true;
    }

    @Override
    protected boolean navigable() {
        return this.onClick != null || menuKeys();
    }

    @Override
    protected void enter(boolean forward) {
        this.cursor = forward ? 0 : Math.max(0, shownCells() - 1);
    }

    /**
     * Down or Up enters on the top or bottom row, in the column under {@code from}'s centre; Right or Left
     * enters on the first or last column, in the row beside it. A chest grid's bottom row then goes down
     * to the inventory cell below it, as a pad player expects.
     */
    @Override
    protected void enterFrom(InputKey key, Box from) {
        int cx = from.x() + from.w() / 2;
        int cy = from.y() + from.h() / 2;
        int r;
        int c;
        if (key == InputKey.DOWN || key == InputKey.UP) {
            r = key == InputKey.DOWN ? 0 : this.rows - 1;
            c = nearest(this.cols, i -> cellBox(i).x() + cellBox(i).w() / 2, cx);
        } else {
            c = key == InputKey.RIGHT ? 0 : this.cols - 1;
            r = nearest(this.rows, i -> cellBox(i * this.cols).y() + cellBox(i * this.cols).h() / 2, cy);
        }
        this.cursor = Math.max(0, Math.min(r * this.cols + c, shownCells() - 1));
    }

    private static int nearest(int count, java.util.function.IntUnaryOperator pos, int target) {
        int best = 0;
        for (int i = 1; i < count; i++) {
            if (Math.abs(pos.applyAsInt(i) - target) < Math.abs(pos.applyAsInt(best) - target)) {
                best = i;
            }
        }
        return best;
    }

    /** The arrows move the cursor inside the grid; at an edge the key goes on to the next stop. */
    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        int r = this.cursor / this.cols;
        int c = this.cursor % this.cols;
        switch (key) {
            case LEFT -> c--;
            case RIGHT -> c++;
            case UP -> r--;
            case DOWN -> r++;
            case ENTER, SPACE -> {
                if (!shift || !menuKeys() || !this.active || this.cursor >= shownCells()) {
                    return false;
                }
                // Shift+Enter where the menu has no quick move must not fall through to activate()'s PICKUP.
                this.menuKey.test(slot(this.cursor), true);
                return true;
            }
            default -> {
                return false;
            }
        }
        if (r < 0 || r >= this.rows || c < 0 || c >= this.cols || r * this.cols + c >= shownCells()) {
            return false;
        }
        this.cursor = r * this.cols + c;
        return true;
    }

    @Override
    protected boolean activate() {
        if (this.cursor >= shownCells()) {
            return false;
        }
        if (menuKeys() && this.active) {
            return this.menuKey.test(slot(this.cursor), false);
        }
        if (this.onClick == null || !this.active) {
            return false;
        }
        this.onClick.accept(slot(this.cursor), 0);
        return true;
    }

    /** The wheel turns the pages of a paged grid with more than one page; up goes back. */
    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (!this.paged || !this.visible || !this.active || pages() <= 1 || !isOver(mx, my)) {
            return false;
        }
        int before = this.page;
        page(this.page + (amount > 0D ? -1 : 1));
        return this.page != before;
    }

    /** The cell under the keyboard cursor. */
    public int cursor() {
        return this.cursor;
    }

    @Override
    protected Box focusBox() {
        return cellBox(this.cursor);
    }

    @Override
    protected int focusCorner() {
        return 0;
    }
}
