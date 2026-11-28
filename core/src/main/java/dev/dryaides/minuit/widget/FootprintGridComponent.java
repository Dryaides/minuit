package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.footprint.FootprintGrid;
import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.footprint.Outcome;
import dev.dryaides.minuit.footprint.Piece;
import dev.dryaides.minuit.footprint.Size;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/**
 * A grid of cells holding items that take several of them, a sword 2 by 3, a pickaxe 1 by 2. A piece is one
 * merged well with its rarity frame over the whole footprint and its icon centred, scaled by whole steps.
 * A press on a piece picks it up; while it is carried a preview of its footprint shows under the pointer
 * ({@link FootprintState}); a press on the grid drops it: onto free cells, onto the one piece it replaces (swap),
 * or onto a stack of the same item (merge). The host turns the carried piece with {@link #turnCarried} (the wheel
 * does it too), puts it back with Escape.
 *
 * <p>This is the display mode: the grid and the carried piece live in the component and {@link #onMove} may veto a
 * move. The rules come from {@link FootprintGrid}, the pure model in the protocol module.
 *
 * <p>Menu mode ({@link #menu}): one menu slot per cell, the server owns the stacks ({@code server.FootprintMenus}).
 * The component reads the slots each frame, draws the pieces in place of the game's items, and sends a press as a
 * click on the cell the server reads: the piece's cell to pick, the anchor of the drop to place.
 */
@Incubating
public class FootprintGridComponent extends BaseComponent implements ItemSource {

    /** The menu as a footprint grid in menu mode reads and clicks it; the kit screen gives it. */
    public interface MenuLink {
        ItemView slotItem(int slot);

        ItemView carried();

        void click(int slot, int button);

        void button(int id);
    }

    /** The container button that turns the carried piece, as {@code internal.FootprintMenuLogic.TURN}. */
    public static final int TURN = 0x7f00;

    private static IntPredicate turnKey = code -> false;

    /** Set once by the client: true for the key code bound to the turn mapping (R by default, rebindable). */
    public static void turnKey(IntPredicate matches) {
        turnKey = matches;
    }

    public static boolean isTurnKey(int code) {
        return turnKey.test(code);
    }

    /** A drop the component is about to apply: {@code from} is the piece's old place, null for one from outside. */
    public record Move(ItemView item, Piece<ItemView> from, Outcome outcome, boolean turned) {
    }

    private static final int PITCH = SlotLayout.PITCH;
    private static final int DISABLED_VEIL = 0x90;

    public final int cols;
    public final int rows;
    private FootprintRules<ItemView> rules = new FootprintRules<>() {
    };
    private FootprintGrid<ItemView> grid;
    private Function<ItemView, Rarity> rarity = item -> null;
    private Function<ItemView, IconArt> art = item -> null;
    private Predicate<Move> onMove;
    private Function<ItemView, List<String>> tips = item -> null;
    private boolean exchanges;

    private ItemView carried;
    private boolean carriedTurned;
    private int grabX;
    private int grabY;
    private Piece<ItemView> origin;
    private boolean picking;
    private int pressCol = -1;
    private int pressRow = -1;
    private int curCol;
    private int curRow;
    private boolean keyed;
    private int ptrCol = -1;
    private int ptrRow = -1;
    private int firstSlot = -1;
    private IntPredicate turnedAt = cell -> false;
    private BooleanSupplier carriedTurnedNow = () -> false;
    private MenuLink link;

    /** @param box {@code cols * 18} by {@code rows * 18}, as {@link SlotLayout#grid} gives */
    public FootprintGridComponent(Box box, int cols, int rows) {
        super(box);
        if (box.w() != cols * PITCH || box.h() != rows * PITCH) {
            throw new IllegalArgumentException(box + " is not " + cols + " by " + rows + " cells of " + PITCH);
        }
        this.cols = cols;
        this.rows = rows;
        this.grid = new FootprintGrid<>(cols, rows, this.rules);
    }

    /** The sizes and stacking of items; empties the grid, so call it before {@link #place}. */
    public FootprintGridComponent rules(FootprintRules<ItemView> rules) {
        this.rules = rules;
        this.grid = new FootprintGrid<>(this.cols, this.rows, rules);
        return this;
    }

    /** The rarity frame of each piece; null or common draws none. */
    public FootprintGridComponent rarity(Function<ItemView, Rarity> rarity) {
        this.rarity = rarity;
        return this;
    }

    /** Own art for a piece in place of its item, or null for the item. */
    public FootprintGridComponent art(Function<ItemView, IconArt> art) {
        this.art = art;
        return this;
    }

    /** Called before a drop is applied; false vetoes it. */
    public FootprintGridComponent onMove(Predicate<Move> onMove) {
        this.onMove = onMove;
        return this;
    }

    /** The tooltip lines of a piece in place of its item's name; null for the item's. */
    public FootprintGridComponent tips(Function<ItemView, List<String>> tips) {
        this.tips = tips;
        return this;
    }

    /**
     * Form mode: a drop on exactly one other piece trades their places, done only when that piece fits where the
     * carried one came from (turned as it was); nothing is left in hand, as on the wire where no cursor holds it.
     */
    public FootprintGridComponent exchanges(boolean on) {
        this.exchanges = on;
        return this;
    }

    /** Whether the carried piece may be turned; on by default. */
    public FootprintGridComponent turning(boolean on) {
        this.grid.turning(on);
        return this;
    }

    /**
     * Menu mode: cell {@code row * cols + col} shows menu slot {@code firstSlot} plus that index, laid out with
     * {@code SlotLayout.cells} over this box. {@code turned} and {@code carriedTurned} read the turn bits the menu
     * syncs ({@code server.FootprintMenus.turned}, {@code carriedTurned}). Sizes come from {@link #rules}, which
     * must read only what the client has: item tags or the stack's components.
     */
    public FootprintGridComponent menu(int firstSlot, IntPredicate turned, BooleanSupplier carriedTurned) {
        this.firstSlot = firstSlot;
        this.turnedAt = turned;
        this.carriedTurnedNow = carriedTurned;
        return this;
    }

    private long contentStamp;
    private boolean stamped;

    public boolean holdsMenu() {
        return this.firstSlot >= 0;
    }

    /** Screen glue: the kit screen's menu, set on init. */
    public void link(MenuLink link) {
        this.link = link;
    }

    /** Screen glue: reads the menu's slots and cursor into the grid, once a frame before drawing. */
    public void syncMenu() {
        if (this.link == null || !holdsMenu()) {
            return;
        }
        long stamp = 1;
        for (int i = 0; i < this.cols * this.rows; i++) {
            ItemView v = this.link.slotItem(this.firstSlot + i);
            int h = v == null ? 0 : 31 * System.identityHashCode(v.stack()) + v.count();
            stamp = stamp * 1_000_003L + h * 2L + (this.turnedAt.test(i) ? 1 : 0);
        }
        if (stamp != this.contentStamp || !this.stamped) {
            this.contentStamp = stamp;
            this.stamped = true;
            rebuildFromMenu();
        }
        syncCarried();
    }

    private void rebuildFromMenu() {
        FootprintGrid<ItemView> g = new FootprintGrid<>(this.cols, this.rows, this.rules).turning(this.grid.turning());
        for (int i = 0; i < this.cols * this.rows; i++) {
            if (this.grid.ownerAt(i % this.cols, i / this.cols) == FootprintGrid.BLOCKED) {
                g.block(i % this.cols, i / this.cols, true);
            }
        }
        java.util.BitSet turned = new java.util.BitSet();
        for (int i = 0; i < this.cols * this.rows; i++) {
            if (this.turnedAt.test(i)) {
                turned.set(i);
            }
        }
        this.grid = FootprintGrid.rebuild(g, i -> this.link.slotItem(this.firstSlot + i), turned.toLongArray(), item -> { });
    }

    private void syncCarried() {
        ItemView was = this.carried;
        this.carried = this.link.carried();
        this.carriedTurned = this.carried != null && this.carriedTurnedNow.getAsBoolean();
        if (this.carried == null || was == null && !this.picking) {
            this.grabX = 0;
            this.grabY = 0;
        }
        this.picking = false;
        if (this.carried != null) {
            Size s = placedSize();
            this.grabX = Math.min(this.grabX, s.w() - 1);
            this.grabY = Math.min(this.grabY, s.h() - 1);
        }
    }

    private boolean menuPress(int col, int row, int button) {
        this.ptrCol = col;
        this.ptrRow = row;
        if (this.carried == null) {
            Piece<ItemView> p = this.grid.pieceAt(col, row);
            if (p == null) {
                return false;
            }
            this.grabX = col - p.col();
            this.grabY = row - p.row();
            this.picking = true;
            this.link.click(this.firstSlot + row * this.cols + col, button);
            return true;
        }
        int[] a = anchor(col, row);
        if (this.grid.evaluate(this.carried, this.carriedTurned, a[0], a[1]).kind() == Outcome.Kind.BLOCKED) {
            return true;
        }
        this.link.click(this.firstSlot + a[1] * this.cols + a[0], button);
        return true;
    }

    @Override
    protected List<SlotLayout.Well> menuWells() {
        if (!holdsMenu()) {
            return List.of();
        }
        List<SlotLayout.Well> out = new ArrayList<>();
        for (int i = 0; i < this.cols * this.rows; i++) {
            Box cell = new Box("cell" + i, this.x + i % this.cols * PITCH, this.y + i / this.cols * PITCH, PITCH, PITCH);
            out.add(new SlotLayout.Well(cell, 0, 0, true, true));
        }
        return out;
    }

    /** The model, for a host that reads or fills it directly. */
    public FootprintGrid<ItemView> model() {
        return this.grid;
    }

    /** Places an item at (col, row); throws when it does not fit. */
    public FootprintGridComponent place(ItemView item, int col, int row, boolean turned) {
        this.grid.place(item, col, row, turned);
        return this;
    }

    public boolean carrying() {
        return this.carried != null;
    }

    /** Picks up the piece covering (col, row), the grab cell being that cell; false when none. */
    public boolean pick(int col, int row) {
        Piece<ItemView> p = this.carried == null ? this.grid.pieceAt(col, row) : null;
        if (p == null) {
            return false;
        }
        this.origin = this.grid.remove(p.row() * this.cols + p.col());
        this.carried = p.item();
        this.carriedTurned = p.turned();
        this.grabX = col - p.col();
        this.grabY = row - p.row();
        this.ptrCol = col;
        this.ptrRow = row;
        return true;
    }

    /** Turns the carried piece a quarter clockwise around the grab cell; false when it cannot turn. */
    public boolean turnCarried() {
        if (this.carried == null || !this.grid.turning() || !this.rules.turns(this.carried)) {
            return false;
        }
        int[] g = placedSize().turnGrab(this.grabX, this.grabY);
        this.carriedTurned = !this.carriedTurned;
        Size s = placedSize();
        this.grabX = this.ptrCol < 0 ? g[0] : grabInside(this.ptrCol, g[0], s.w(), this.cols);
        this.grabY = this.ptrRow < 0 ? g[1] : grabInside(this.ptrRow, g[1], s.h(), this.rows);
        if (this.link != null) {
            this.link.button(TURN);
        }
        return true;
    }

    static int grabInside(int at, int grab, int size, int cells) {
        int anchor = Math.max(0, Math.min(at - grab, cells - size));
        return anchor <= at && at < anchor + size ? at - anchor : grab;
    }

    /** What dropping the carried piece with the pointer on cell (col, row) would do; null when nothing is carried. */
    public Outcome preview(int col, int row) {
        if (this.carried == null) {
            return null;
        }
        int[] a = anchor(col, row);
        return this.grid.evaluate(this.carried, this.carriedTurned, a[0], a[1]);
    }

    /** Drops the carried piece with the pointer on cell (col, row); true when something was placed. */
    public boolean drop(int col, int row) {
        Outcome o = preview(col, row);
        if (o == null || o.kind() == Outcome.Kind.BLOCKED) {
            return false;
        }
        boolean exchange = this.exchanges && o.kind() == Outcome.Kind.SWAP;
        if (exchange && !exchangeFits(o)) {
            return false;
        }
        if (this.onMove != null && !this.onMove.test(new Move(this.carried, this.origin, o, this.carriedTurned))) {
            return false;
        }
        if (exchange) {
            Piece<ItemView> t = this.grid.remove(o.other());
            this.grid.place(this.carried, o.col(), o.row(), this.carriedTurned);
            this.grid.place(t.item(), this.origin.col(), this.origin.row(), t.turned());
            clearCarry();
            return true;
        }
        switch (o.kind()) {
            case PLACE -> {
                this.grid.place(this.carried, o.col(), o.row(), this.carriedTurned);
                clearCarry();
            }
            case MERGE -> {
                Piece<ItemView> t = this.grid.remove(o.other());
                ItemView m = new ItemView(t.item().id(), t.item().count() + this.carried.count(), t.item().stack());
                this.grid.place(m, t.col(), t.row(), t.turned());
                clearCarry();
            }
            default -> {
                Piece<ItemView> t = this.grid.remove(o.other());
                this.grid.place(this.carried, o.col(), o.row(), this.carriedTurned);
                this.carried = t.item();
                this.carriedTurned = t.turned();
                this.grabX = Math.max(0, Math.min(col - t.col(), t.w() - 1));
                this.grabY = Math.max(0, Math.min(row - t.row(), t.h() - 1));
                this.origin = null;
            }
        }
        return true;
    }

    private boolean exchangeFits(Outcome o) {
        if (this.origin == null) {
            return false;
        }
        Piece<ItemView> t = this.grid.remove(o.other());
        this.grid.place(this.carried, o.col(), o.row(), this.carriedTurned);
        boolean fits = this.grid.evaluate(t.item(), t.turned(), this.origin.col(), this.origin.row()).kind()
                == Outcome.Kind.PLACE;
        this.grid.remove(o.row() * this.cols + o.col());
        this.grid.place(t.item(), t.col(), t.row(), t.turned());
        return fits;
    }

    /** Puts the carried piece back where it was taken, else on the first free spot; false when it has no room. */
    public boolean putBack() {
        if (this.carried == null) {
            return false;
        }
        Piece<ItemView> o = this.origin;
        if (o != null && this.grid.evaluate(this.carried, o.turned(), o.col(), o.row()).kind() == Outcome.Kind.PLACE) {
            this.grid.place(this.carried, o.col(), o.row(), o.turned());
        } else {
            Piece<ItemView> spot = this.grid.findSpot(this.carried, true);
            if (spot == null) {
                return false;
            }
            this.grid.place(this.carried, spot.col(), spot.row(), spot.turned());
        }
        clearCarry();
        return true;
    }

    private void clearCarry() {
        this.carried = null;
        this.origin = null;
        this.carriedTurned = false;
    }

    private Size placedSize() {
        Size s = this.rules.size(this.carried);
        return this.carriedTurned ? s.turned() : s;
    }

    private int[] anchor(int col, int row) {
        return new int[] {col - this.grabX, row - this.grabY};
    }

    /** The cell under the mouse as {@code row * cols + col}, or -1. */
    public int cellAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return -1;
        }
        int c = (int) ((mx - this.x) / PITCH);
        int r = (int) ((my - this.y) / PITCH);
        return c < 0 || r < 0 || c >= this.cols || r >= this.rows ? -1 : r * this.cols + c;
    }

    private Box pieceBox(Piece<ItemView> p) {
        return new Box("piece", this.x + p.col() * PITCH, this.y + p.row() * PITCH, p.w() * PITCH, p.h() * PITCH);
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        FrameStyle frame = theme.frame();
        Palette pal = theme.palette();
        int over = hovered && this.active() ? cellAt(mx, my) : -1;
        boolean carrying = this.carried != null;
        Piece<ItemView> lit = !carrying && over >= 0 ? this.grid.pieceAt(over % this.cols, over / this.cols) : null;
        for (int r = 0; r < this.rows; r++) {
            for (int c = 0; c < this.cols; c++) {
                int o = this.grid.ownerAt(c, r);
                if (o == FootprintGrid.FREE || o == FootprintGrid.BLOCKED) {
                    int cx = this.x + c * PITCH;
                    int cy = this.y + r * PITCH;
                    frame.slot(d, pal, cx, cy, false, false);
                    if (o == FootprintGrid.BLOCKED) {
                        d.fill(cx + 1, cy + 1, cx + PITCH - 1, cy + PITCH - 1, 0xA0000000);
                    }
                }
            }
        }
        for (int i = 0; i < this.cols * this.rows; i++) {
            Piece<ItemView> p = this.grid.pieceAtAnchor(i);
            if (p != null) {
                drawPiece(d, theme, p.item(), pieceBox(p), p == lit);
            }
        }
        int pc = -1;
        int pr = -1;
        if (carrying) {
            if (over >= 0) {
                pc = over % this.cols;
                pr = over / this.cols;
                this.ptrCol = pc;
                this.ptrRow = pr;
            } else if (this.keyed && keyboardOn()) {
                pc = this.curCol;
                pr = this.curRow;
                this.ptrCol = pc;
                this.ptrRow = pr;
            }
        }
        if (pc >= 0) {
            int[] a = anchor(pc, pr);
            Outcome o = this.grid.evaluate(this.carried, this.carriedTurned, a[0], a[1]);
            Size s = placedSize();
            FootprintState state = switch (o.kind()) {
                case BLOCKED -> FootprintState.BLOCKED;
                case SWAP -> FootprintState.SWAP;
                default -> FootprintState.FITS;
            };
            frame.footprint(d, pal, this.x + a[0] * PITCH, this.y + a[1] * PITCH, s.w() * PITCH, s.h() * PITCH, PITCH,
                    state, o.badCells());
            if (o.other() >= 0) {
                Piece<ItemView> t = this.grid.pieceAtAnchor(o.other());
                Box b = pieceBox(t);
                frame.footprintRing(d, pal, b.x(), b.y(), b.w(), b.h());
            }
        }
        if (!this.active()) {
            d.fill(this.x, this.y, this.x + this.cols * PITCH, this.y + this.rows * PITCH,
                    Shapes.alpha(pal.surface() | 0xFF000000, DISABLED_VEIL));
        }
        if (carrying && hovered) {
            Size s = placedSize();
            int w = s.w() * PITCH;
            int h = s.h() * PITCH;
            d.push(0F, 0F, 1F);
            d.nextLayer();
            drawIcon(d, this.carried, mx - this.grabX * PITCH - PITCH / 2, my - this.grabY * PITCH - PITCH / 2, w, h);
            d.pop();
        }
    }

    private void drawPiece(Draw d, Theme theme, ItemView item, Box b, boolean lit) {
        theme.frame().slotSpan(d, theme.palette(), b.x(), b.y(), b.w(), b.h(), lit, false);
        SlotComponent.rarityFrame(d, theme, b.x(), b.y(), b.w(), b.h(), this.rarity.apply(item), 0, this.active());
        drawIcon(d, item, b.x(), b.y(), b.w(), b.h());
        if (item.count() > 1) {
            String label = SlotComponent.shortCount(item.count());
            d.push(0F, 0F, 1F);
            d.nextLayer();
            SlotComponent.countText(d, theme.palette(), label, b.x() + b.w() - 1 - d.width(label), b.y() + b.h() - 9);
            d.pop();
        }
        d.itemDecorations(item, b.x() + (b.w() - 16) / 2, b.y() + b.h() - 17, "");
    }

    private void drawIcon(Draw d, ItemView item, int x, int y, int w, int h) {
        IconArt own = this.art.apply(item);
        if (own != null) {
            own.draw(d, x + (w - own.width()) / 2, y + (h - own.height()) / 2, 0xFFFFFFFF, 1F);
            return;
        }
        int k = Math.max(1, Math.min(3, (Math.min(w, h) - 2) / 16));
        int ix = x + (w - 16 * k) / 2;
        int iy = y + (h - 16 * k) / 2;
        if (k == 1) {
            d.item(item, ix, iy);
        } else {
            d.push(ix, iy, k);
            d.item(item, 0, 0);
            d.pop();
        }
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        if (this.carried != null) {
            return null;
        }
        ItemView item = itemAt(mx, my);
        if (item == null) {
            return super.tooltipAt(mx, my);
        }
        List<String> own = this.tips.apply(item);
        return own != null ? own : SlotComponent.nameTip(item);
    }

    @Override
    public ItemView itemAt(double mx, double my) {
        int cell = cellAt(mx, my);
        Piece<ItemView> p = cell < 0 ? null : this.grid.pieceAt(cell % this.cols, cell / this.cols);
        return p == null ? null : p.item();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int cell = cellAt(mx, my);
        if (!this.active() || cell < 0) {
            return false;
        }
        this.keyed = false;
        this.curCol = cell % this.cols;
        this.curRow = cell / this.cols;
        this.pressCol = this.curCol;
        this.pressRow = this.curRow;
        if (this.link != null) {
            return menuPress(this.curCol, this.curRow, button);
        }
        if (this.carried != null) {
            drop(this.curCol, this.curRow);
            return true;
        }
        return pick(this.curCol, this.curRow);
    }

    /** A drag from one cell to another settles on release; a click on the same cell keeps carrying. */
    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        int cell = cellAt(mx, my);
        if (this.carried == null || !this.active() || cell < 0) {
            return false;
        }
        int c = cell % this.cols;
        int r = cell / this.cols;
        if (c == this.pressCol && r == this.pressRow) {
            return false;
        }
        this.pressCol = -1;
        return this.link != null ? menuPress(c, r, 0) : drop(c, r);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        return this.carried != null && this.active() && isOver(mx, my) && turnCarried();
    }

    @Override
    protected boolean navigable() {
        return true;
    }

    @Override
    protected void enter(boolean forward) {
        this.keyed = true;
        this.curCol = forward ? 0 : this.cols - 1;
        this.curRow = forward ? 0 : this.rows - 1;
    }

    @Override
    protected void enterFrom(InputKey key, Box from) {
        this.keyed = true;
        int cx = (from.x() + from.w() / 2 - this.x) / PITCH;
        int cy = (from.y() + from.h() / 2 - this.y) / PITCH;
        if (key == InputKey.DOWN || key == InputKey.UP) {
            this.curRow = key == InputKey.DOWN ? 0 : this.rows - 1;
            this.curCol = Math.max(0, Math.min(cx, this.cols - 1));
        } else {
            this.curCol = key == InputKey.RIGHT ? 0 : this.cols - 1;
            this.curRow = Math.max(0, Math.min(cy, this.rows - 1));
        }
    }

    /** Arrows move a cell, or past the edge of the piece under the cursor; Escape puts a carried piece back. */
    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        int c = this.curCol;
        int r = this.curRow;
        Piece<ItemView> p = this.carried == null ? this.grid.pieceAt(c, r) : null;
        switch (key) {
            case LEFT -> c = (p == null ? c : p.col()) - 1;
            case RIGHT -> c = p == null ? c + 1 : p.col() + p.w();
            case UP -> r = (p == null ? r : p.row()) - 1;
            case DOWN -> r = p == null ? r + 1 : p.row() + p.h();
            case ESCAPE -> {
                return this.link == null && putBack();
            }
            default -> {
                return false;
            }
        }
        if (c < 0 || r < 0 || c >= this.cols || r >= this.rows) {
            return false;
        }
        this.curCol = c;
        this.curRow = r;
        this.keyed = true;
        return true;
    }

    @Override
    protected boolean activate() {
        if (!this.active()) {
            return false;
        }
        if (this.link != null) {
            return menuPress(this.curCol, this.curRow, 0);
        }
        return this.carried != null ? drop(this.curCol, this.curRow) : pick(this.curCol, this.curRow);
    }

    @Override
    protected Box focusBox() {
        Piece<ItemView> p = this.carried == null ? this.grid.pieceAt(this.curCol, this.curRow) : null;
        return p != null ? pieceBox(p)
                : new Box("cell", this.x + this.curCol * PITCH, this.y + this.curRow * PITCH, PITCH, PITCH);
    }

    @Override
    protected int focusCorner() {
        return 0;
    }
}
