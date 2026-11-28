package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Menus across the top of a screen. The menus themselves are a {@link ContextMenuComponent}: the same rows,
 * submenus, checks, shortcuts and keys. While one is open, the pointer on another title switches to it, and left
 * and right walk the bar.
 *
 * <pre>{@code
 * MenubarComponent bar = add(new MenubarComponent(at(new Box("bar", 0, 0, 300, 14)), this)
 *         .menu("File",
 *                 Item.action("New", this::create).icon(Icon.PLUS).shortcut("Ctrl+N"),
 *                 Item.separator(),
 *                 Item.submenu("Recent", Item.action("Survival", this::openSurvival)))
 *         .menu("View", Item.check("Grid", grid, on -> grid = on)));
 * }</pre>
 *
 * <h2>Popup</h2>
 * The open menu is a popup of the panel's {@link OverlayLayer}, drawn over every widget and outside every scissor.
 * A click outside it closes it and goes on to the widget beneath, so a click on another title opens that menu; a
 * click on the open menu's own title only closes it. The menus stay in the panel's bounds, or in {@link #area}.
 *
 * <h2>Keys</h2>
 * On the bar: left and right move and wrap, Home and End jump, Down, Enter or Space open with the first item
 * lit. In a menu: its own keys, and left at the first level or right on an item with no submenu move to the
 * next menu. Escape comes back to the bar. A title that does not fit moves into an ellipsis menu at the bar's end.
 *
 * <p>{@code active = false} or {@code visible = false} closes an open menu.
 */
public class MenubarComponent extends BaseComponent {
    private static final int PAD = 5;
    private static final int MAX_TITLE = 100;
    private static final int RING_ROOM = 2;
    private static final int OVERFLOW = -1;

    private static final class Menu {
        final String label;
        final List<ContextMenuComponent.Item> items;
        boolean enabled = true;

        Menu(String label, List<ContextMenuComponent.Item> items) {
            this.label = label == null ? "" : label;
            this.items = items;
        }
    }

    private final PanelComponent host;
    private final List<Menu> menus = new ArrayList<>();
    private final RowLook.HoverFade hover = new RowLook.HoverFade();
    private final ContextMenuComponent menu;
    private int titleSlot = -1;
    private final BaseComponent openTitle = new BaseComponent(new Box("title", 0, 0, 0, 0)) {
        @Override
        protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
        }

        @Override
        public boolean isOver(double mx, double my) {
            return titleSlot >= 0 && slotAt(mx, my) == titleSlot;
        }
    };
    private int lastMx;
    private int lastMy;
    private String overflowLabel = Draw.ELLIPSIS;
    private boolean background = true;

    private boolean stale = true;
    private int laidW = -1;
    private int count;
    private int[] slotMenu = new int[0];
    private int[] slotX = new int[0];
    private int[] slotW = new int[0];
    private String[] slotText = new String[0];
    private int firstHidden = -1;

    private int openSlot = -1;
    private int cursor = -1;

    /**
     * @param box the bar
     * @param host the panel this bar is added to
     */
    public MenubarComponent(Box box, PanelComponent host) {
        super(box);
        this.host = Objects.requireNonNull(host, "host");
        this.menu = new ContextMenuComponent(host.bounds(), host);
        this.menu.owned = true;
        this.menu.ownerKeys = true;
        this.menu.opener = openTitle;
        this.menu.onClose(this::closed);
    }

    /** Adds a menu at the bar's end. A menu with no items shows greyed. */
    public MenubarComponent menu(String label, ContextMenuComponent.Item... items) {
        return menu(label, Arrays.asList(items));
    }

    /** Adds a menu at the bar's end. A menu with no items shows greyed. */
    public MenubarComponent menu(String label, List<ContextMenuComponent.Item> items) {
        menus.add(new Menu(label, items == null ? new ArrayList<>() : new ArrayList<>(items)));
        stale = true;
        return this;
    }

    /** Greys a menu's title, by its place in the order of adding. The {@code tip} lines are not shown by a menubar. */
    public MenubarComponent disabled(int index, boolean disabled, String... tip) {
        menus.get(index).enabled = !disabled;
        return this;
    }

    /** Greys out the menu item labelled {@code id}, at any depth, as {@link ContextMenuComponent#disabled} does. The {@code tip} lines show over the item. */
    public MenubarComponent disabled(String id, boolean disabled, String... tip) {
        menu.disabled(id, disabled, tip);
        return this;
    }

    /** False draws the titles straight on what is beneath. On by default. */
    public MenubarComponent background(boolean background) {
        this.background = background;
        return this;
    }

    /** The box the menus stay in, in the panel's coordinates: the panel by default, the screen for menus that may leave it. */
    public MenubarComponent area(Box area) {
        menu.x = area.x();
        menu.y = area.y();
        menu.w = area.w();
        menu.h = area.h();
        return this;
    }

    @Override
    public MenubarComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    public boolean isOpen() {
        return menu.isOpen();
    }

    /** The menu showing now, or null: for its current item and its places. */
    public ContextMenuComponent openMenu() {
        return isOpen() ? menu : null;
    }

    /** The place on the bar of the open menu, or -1. */
    public int openIndex() {
        return isOpen() ? openSlot : -1;
    }

    int slotCount() {
        layout();
        return count;
    }

    Box slotBox(int slot) {
        layout();
        return new Box("title" + slot, x + slotX[slot], y, slotW[slot], h);
    }

    String slotText(int slot) {
        layout();
        return slotText[slot];
    }

    int cursorSlot() {
        return cursor;
    }

    private int titleWidth(String label) {
        return Math.min(MAX_TITLE, TextMeasure.width(label) + 2 * PAD);
    }

    private void layout() {
        if (!stale && laidW == w) {
            return;
        }
        stale = false;
        laidW = w;
        int n = menus.size();
        if (slotMenu.length < n + 1) {
            slotMenu = new int[n + 1];
            slotX = new int[n + 1];
            slotW = new int[n + 1];
            slotText = new String[n + 1];
        }
        count = 0;
        firstHidden = -1;
        int total = 0;
        for (Menu m : menus) {
            total += titleWidth(m.label);
        }
        Draw measure = TextMeasure.draw();
        int at = 0;
        int reserve = total <= w ? 0 : titleWidth(overflowLabel);
        for (int i = 0; i < n; i++) {
            int width = titleWidth(menus.get(i).label);
            if (at + width + reserve > w) {
                firstHidden = i;
                break;
            }
            pushSlot(i, at, width, measure.ellipsize(menus.get(i).label, width - 2 * PAD));
            at += width;
        }
        if (firstHidden >= 0 && at + reserve <= w) {
            pushSlot(OVERFLOW, at, reserve, overflowLabel);
        }
        if (cursor >= count) {
            cursor = count - 1;
        }
    }

    private void pushSlot(int index, int at, int width, String text) {
        slotMenu[count] = index;
        slotX[count] = at;
        slotW[count] = width;
        slotText[count] = text;
        count++;
    }

    private int slotAt(double mx, double my) {
        layout();
        if (my < y || my >= y + h) {
            return -1;
        }
        for (int s = 0; s < count; s++) {
            if (mx >= x + slotX[s] && mx < x + slotX[s] + slotW[s]) {
                return s;
            }
        }
        return -1;
    }

    private boolean slotEnabled(int slot) {
        int index = slotMenu[slot];
        if (index == OVERFLOW) {
            return true;
        }
        Menu m = menus.get(index);
        return m.enabled && !m.items.isEmpty();
    }

    private int walk(int from, int by) {
        for (int i = 1; i <= count; i++) {
            int at = Math.floorMod(from + by * i, count);
            if (slotEnabled(at)) {
                return at;
            }
        }
        return -1;
    }

    private List<ContextMenuComponent.Item> itemsOf(int slot) {
        int index = slotMenu[slot];
        if (index != OVERFLOW) {
            return menus.get(index).items;
        }
        List<ContextMenuComponent.Item> items = new ArrayList<>();
        for (int i = firstHidden; i < menus.size(); i++) {
            Menu m = menus.get(i);
            ContextMenuComponent.Item sub = ContextMenuComponent.Item.submenu(m.label, m.items);
            items.add(m.enabled ? sub : sub.enabled(false));
        }
        return items;
    }

    private void openSlot(int slot, boolean lightFirst) {
        if (!slotEnabled(slot)) {
            return;
        }
        host.closeOverlay();
        BaseComponent.click();
        openSlot = slot;
        titleSlot = slot;
        cursor = slot;
        menu.items(itemsOf(slot));
        Box anchor = new Box("title", x + slotX[slot], y, slotW[slot], h);
        boolean opened = lightFirst ? menu.openBelow(anchor) : menu.open(anchor.x(), anchor.bottom() + RING_ROOM);
        if (opened) {
            host.focus(this);
        } else {
            openSlot = -1;
        }
    }

    private void walkOpen(int by) {
        int next = walk(openSlot, by);
        if (next >= 0 && next != openSlot) {
            openSlot(next, true);
        }
    }

    private void closed() {
        openSlot = -1;
    }

    private boolean sync() {
        if (menu.isOpen() && (!visible() || !active())) {
            menu.close();
        }
        return menu.isOpen();
    }

    @Override
    protected void render(Draw d, Theme t, int mx, int my, boolean hovered) {
        layout();
        Palette p = t.palette();
        if (background) {
            t.frame().section(d, p, x, y, w, h);
        }
        int surface = NavLook.solid(p.surface());
        int section = p.section();
        int under = background ? Shapes.mix(surface, NavLook.solid(section), (section >>> 24) / 255F) : surface;
        boolean moved = mx != lastMx || my != lastMy;
        lastMx = mx;
        lastMy = my;
        boolean open = sync();
        // Only a pointer that moved: one at rest on a title must not fight the arrow keys.
        int title = open && moved ? slotAt(mx, my) : -1;
        if (title >= 0 && title != openSlot && slotEnabled(title)) {
            openSlot(title, false);
        }
        int over = active() && hovered && !open ? slotAt(mx, my) : -1;
        if (over >= 0 && !slotEnabled(over)) {
            over = -1;
        }
        hover.step(over);
        d.scissor(x, y, x + w, y + h);
        int textY = RowLook.textY(y, h);
        for (int s = 0; s < count; s++) {
            int sx = x + slotX[s];
            int sw = slotW[s];
            boolean lit = open && s == openSlot;
            int ink;
            if (lit) {
                t.frame().row(d, p, sx, y, sw, h, p.primary());
                ink = p.primaryText();
            } else if (!active() || !slotEnabled(s)) {
                ink = NavLook.disabled(p, under);
            } else {
                ink = Ink.on(p, under);
                if (s == over) {
                    t.frame().row(d, p, sx, y, sw, h, Shapes.alpha(ink, Math.round(NavLook.WASH_HOVER * hover.fade())));
                }
            }
            d.text(slotText[s], sx + PAD, textY, ink);
        }
        d.endScissor();
        if (open) {
            if (host.focus() != this) {
                host.focus(this);
            }
            menu.draw(d, t, mx, my, delta);
        }
    }

    @Override
    public void tick() {
        if (sync()) {
            menu.tick();
        }
    }

    @Override
    protected Box focusBox() {
        layout();
        if (cursor >= 0 && cursor < count) {
            return new Box("title", x + slotX[cursor] + 2, y + 2, Math.max(0, slotW[cursor] - 4), Math.max(0, h - 4));
        }
        return super.focusBox();
    }

    @Override
    protected int focusCorner() {
        return cursor >= 0 && cursor < count ? 0 : super.focusCorner();
    }

    /** While a menu is open its title is lit: a ring there would only add noise. */
    @Override
    protected boolean drawFocus(Draw d, Theme t) {
        return isOpen() || super.drawFocus(d, t);
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        layout();
        int s = slotAt(mx, my);
        if (s >= 0 && slotMenu[s] != OVERFLOW && !slotText[s].equals(menus.get(slotMenu[s]).label)) {
            return List.of(menus.get(slotMenu[s]).label);
        }
        return tooltipLines();
    }

    @Override
    protected boolean takesFocus() {
        return visible() && active();
    }

    @Override
    protected boolean navigable() {
        layout();
        return visible() && active() && settled() && walk(-1, 1) >= 0 && count > 0;
    }

    @Override
    protected void enter(boolean forward) {
        layout();
        if (cursor < 0 || cursor >= count || !slotEnabled(cursor)) {
            cursor = count == 0 ? -1 : forward ? walk(-1, 1) : walk(0, -1);
        }
    }

    @Override
    protected boolean activate() {
        if (sync()) {
            return menu.keyPressed(InputKey.ENTER, false);
        }
        layout();
        if (!active() || !visible() || count == 0) {
            return false;
        }
        if (cursor < 0 || !slotEnabled(cursor)) {
            cursor = walk(-1, 1);
        }
        if (cursor < 0) {
            return false;
        }
        openSlot(cursor, true);
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!active() || !visible() || button != 0) {
            return false;
        }
        int s = slotAt(mx, my);
        if (s < 0) {
            return false;
        }
        if (slotEnabled(s)) {
            openSlot(s, false);
        }
        return true;
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        if (sync()) {
            return menuKey(key, shift);
        }
        layout();
        if (!active() || !visible() || count == 0) {
            return false;
        }
        switch (key) {
            case LEFT, RIGHT -> {
                int next = walk(cursor < 0 ? (key == InputKey.LEFT ? 0 : -1) : cursor, key == InputKey.LEFT ? -1 : 1);
                if (next >= 0) {
                    cursor = next;
                }
                return true;
            }
            case HOME -> {
                cursor = walk(-1, 1);
                return true;
            }
            case END -> {
                cursor = walk(0, -1);
                return true;
            }
            case DOWN, ENTER, SPACE -> {
                return activate();
            }
            default -> {
                return false;
            }
        }
    }

    private boolean menuKey(InputKey key, boolean shift) {
        if (key == InputKey.LEFT && menu.depth() == 1) {
            walkOpen(-1);
            return true;
        }
        if (key == InputKey.RIGHT) {
            int depth = menu.depth();
            String lit = menu.currentLabel();
            menu.keyPressed(key, shift);
            if (menu.isOpen() && menu.depth() == depth && Objects.equals(menu.currentLabel(), lit)) {
                walkOpen(1);
            }
            return true;
        }
        return menu.keyPressed(key, shift);
    }

    @Override
    public boolean charTyped(int codePoint) {
        return sync() && menu.charTyped(codePoint);
    }
}
