package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.ExpandableHotbarComponent;
import dev.dryaides.minuit.widget.FootprintGridComponent;
import dev.dryaides.minuit.widget.HotbarDrag;
import dev.dryaides.minuit.widget.ItemDropTarget;
import dev.dryaides.minuit.widget.ItemSource;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.KeyPress;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.PlayerInventoryComponent;
import dev.dryaides.minuit.widget.ScreenAreas;
import dev.dryaides.minuit.widget.SlotComponent;
import dev.dryaides.minuit.widget.SlotGridComponent;
import dev.dryaides.minuit.widget.SlotLayout;
import dev.dryaides.minuit.widget.SlotPlacement;
import dev.dryaides.minuit.internal.port.KeyStroke;
import dev.dryaides.minuit.internal.port.Platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;

public final class ContainerLogic {

    public interface MenuView {
        ItemView hoveredSlotItem();

        Box container();

        default SlotLayout.Cell hoveredCell() {
            return null;
        }

        default ItemView slotItem(int slot) {
            return null;
        }

        default ItemView carried() {
            return null;
        }

        default void click(int slot) {
        }

        default void click(int slot, int button) {
            if (button == 0) {
                click(slot);
            }
        }

        default void button(int id) {
            buttons.accept(id);
        }

        default boolean quickMove(int slot) {
            return false;
        }

        default boolean takes(int slot) {
            return false;
        }

        /**
         * Empties the cursor on the client only, after a drop target took the stack: the server, which
         * removed it through the target's own path, sends the empty cursor too.
         */
        default void clearCarried() {
        }

        /**
         * True when the menu slot's own {@code mayPlace} allows the carried stack (it may still swap).
         * False on a result slot: a click there with the same item takes another craft or trade.
         */
        default boolean mayPlace(int slot) {
            return true;
        }

        default boolean playerSlot(int slot) {
            return false;
        }
    }

    private static IntConsumer buttons = id -> { };

    public static void buttons(IntConsumer send) {
        buttons = send;
    }

    public enum OverKey { NONE, TO_VANILLA, CLOSE }

    public static OverKey overKey(boolean inventoryKey, boolean movementKey, boolean hasVanilla, boolean closesOnMovement) {
        if (inventoryKey && hasVanilla) {
            return OverKey.TO_VANILLA;
        }
        return movementKey && closesOnMovement ? OverKey.CLOSE : OverKey.NONE;
    }

    /** The one wheel axis the panel reads: some systems turn a shift-held wheel into a horizontal scroll. */
    public static double wheel(double scrollX, double scrollY, boolean shift) {
        return scrollY == 0 && shift ? scrollX : scrollY;
    }

    private final HostCore host;
    private final MenuView menu;
    private double mouseX = -1;
    private double mouseY = -1;
    private List<SlotLayout.Cell> slots = List.of();
    private SlotPlacement placement = SlotPlacement.NONE;
    private boolean footprintCarry;
    private int panelPresses;
    private int origin = -1;
    private boolean barPick;
    private boolean dragging;
    private static final Set<String> NOTED = java.util.Collections.newSetFromMap(new ConcurrentHashMap<>());

    public ContainerLogic(HostCore host, MenuView menu) {
        this.host = host;
        this.menu = menu;
    }

    public void init(PanelComponent current, List<SlotLayout.Cell> slots, IntPredicate shown, String screen, Box title) {
        this.slots = List.copyOf(slots);
        this.placement = SlotPlacement.of(current, this.slots);
        this.panelPresses = 0;
        forget();
        if (current != null) {
            for (BaseComponent widget : current.widgets()) {
                if (widget instanceof SlotGridComponent grid) {
                    grid.menuKey((cell, quick) -> menuKey(grid, cell, quick));
                }
                if (widget instanceof FootprintGridComponent fp && fp.holdsMenu()) {
                    fp.link(footprintLink());
                }
                if (widget instanceof PlayerInventoryComponent inv) {
                    inv.rows.menuKey((cell, quick) -> menuKey(inv.rows, cell, quick));
                    inv.hotbar.menuKey((cell, quick) -> menuKey(inv.hotbar, cell, quick));
                }
            }
        }
        ExpandableHotbarComponent bar = hotbar(current);
        if (bar != null) {
            bar.carried(this.menu::carried);
        }
        if (current != null && Platform.development() && NOTED.add(screen)) {
            for (String note : notes(current, this.placement, this.slots, shown, screen, title)) {
                Platform.note(note);
            }
        }
    }

    boolean menuKey(SlotGridComponent grid, int cell, boolean quick) {
        Box well = grid.cellBox(cell);
        for (SlotLayout.Cell slot : this.slots) {
            if (this.placement.placed(slot.index()) && well.contains(new Box("item", slot.x(), slot.y(), 16, 16))) {
                if (quick) {
                    return this.menu.quickMove(slot.index());
                }
                this.menu.click(slot.index(), 0);
                return true;
            }
        }
        return false;
    }

    private static BaseComponent underTitle(PanelComponent current, SlotPlacement placement, List<SlotLayout.Cell> slots, Box title) {
        for (BaseComponent widget : current.widgets()) {
            if (!widget.visible() || !widget.box().intersects(title)) {
                continue;
            }
            if (!widget.stops().isEmpty()) {
                return widget;
            }
            for (SlotLayout.Cell slot : slots) {
                Box well = new Box("well", slot.x() - 1, slot.y() - 1, SlotLayout.PITCH, SlotLayout.PITCH);
                if (placement.placed(slot.index()) && well.intersects(title) && widget.box().contains(well)) {
                    return widget;
                }
            }
        }
        return null;
    }

    static List<String> notes(PanelComponent current, SlotPlacement placement, List<SlotLayout.Cell> slots,
                              IntPredicate shown, String screen, Box title) {
        List<String> out = new ArrayList<>();
        List<Integer> loose = new ArrayList<>();
        for (SlotLayout.Cell slot : slots) {
            if (shown.test(slot.index()) && !placement.placed(slot.index())) {
                loose.add(slot.index());
            }
        }
        loose.sort(null);
        if (!loose.isEmpty()) {
            out.add("minuit: " + screen + " shows menu slots no panel component places: " + ranges(loose)
                    + ". The pointer never finds them; place them with a slot part, or leave showsSlot to its default, which hides them.");
        }
        BaseComponent under = title == null ? null : underTitle(current, placement, slots, title);
        if (under != null) {
            out.add("minuit: " + screen + " draws its title under " + under.box().name()
                    + "; move the widget, the title (titleLabelX/Y) or turn labels off (drawsLabels).");
        }
        return out;
    }

    static String ranges(List<Integer> sorted) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < sorted.size(); i++) {
            int start = sorted.get(i);
            while (i + 1 < sorted.size() && sorted.get(i + 1) == sorted.get(i) + 1) {
                i++;
            }
            if (out.length() > 0) {
                out.append(", ");
            }
            out.append(start == sorted.get(i) ? String.valueOf(start) : start + "-" + sorted.get(i));
        }
        return out.toString();
    }

    private FootprintGridComponent.MenuLink footprintLink() {
        MenuView view = this.menu;
        return new FootprintGridComponent.MenuLink() {
            @Override
            public ItemView slotItem(int slot) {
                return view.slotItem(slot);
            }

            @Override
            public ItemView carried() {
                return view.carried();
            }

            @Override
            public void click(int slot, int button) {
                view.click(slot, button);
            }

            @Override
            public void button(int id) {
                view.button(id);
            }
        };
    }

    public boolean carriesOverFootprint() {
        return this.footprintCarry;
    }

    public SlotPlacement placement() {
        return this.placement;
    }

    public Box inventoryLabel(PanelComponent current) {
        if (current == null) {
            return null;
        }
        for (BaseComponent widget : current.widgets()) {
            if (widget.visible() && widget instanceof PlayerInventoryComponent) {
                return new Box("inventoryLabel", widget.x() + 1, widget.y() + 1 - SlotLayout.LABEL_GAP, 0, 0);
            }
        }
        return null;
    }

    public boolean clickedOutside(PanelComponent current, double x, double y, boolean vanilla) {
        return vanilla && !SlotPlacement.of(current, List.of()).covers(x, y);
    }

    public void drawBase(Draw d, PanelComponent current, int mx, int my) {
        this.placement = SlotPlacement.of(current, this.slots);
        this.footprintCarry = false;
        if (current == null) {
            return;
        }
        menuItems(current);
        for (BaseComponent widget : current.widgets()) {
            if (widget instanceof FootprintGridComponent fp && fp.holdsMenu()) {
                fp.syncMenu();
                this.footprintCarry |= widget.visible() && fp.carrying() && fp.isOver(mx, my);
            }
        }
        this.host.drawTab(d, current.theme(), current.bounds(), mx, my);
        current.drawBase(d, mx, my, this.host.frame());
    }

    private void menuItems(PanelComponent current) {
        List<BaseComponent> widgets = current.widgets();
        for (BaseComponent widget : widgets) {
            if (widget instanceof SlotComponent) {
                ((SlotComponent) widget).menuItem(null);
            }
        }
        for (SlotLayout.Cell slot : this.slots) {
            Box item = new Box("item", slot.x(), slot.y(), 16, 16);
            for (int i = widgets.size() - 1; i >= 0; i--) {
                BaseComponent widget = widgets.get(i);
                if (widget.visible() && widget instanceof SlotComponent && ((SlotComponent) widget).holdsMenu()
                        && widget.box().contains(item)) {
                    ((SlotComponent) widget).menuItem(this.menu.slotItem(slot.index()));
                    break;
                }
            }
        }
    }

    public void drawOverlay(Draw d, PanelComponent current, int mx, int my) {
        if (current != null) {
            current.drawOverlay(d, mx, my, 1F);
        }
    }

    public void drawTop(Draw d, PanelComponent current, int mx, int my) {
        this.mouseX = mx;
        this.mouseY = my;
        if (current == null) {
            return;
        }
        current.drawTooltip(d, mx, my);
        this.host.drawTabTip(d, current.theme(), current.bounds(), mx, my);
    }

    public int labelColor(PanelComponent current) {
        return current == null ? 0xFF404040 : current.theme().palette().text();
    }

    public ItemView itemUnderMouse(PanelComponent current) {
        if (current != null) {
            ItemView shown = ItemSource.under(current, this.mouseX, this.mouseY);
            if (shown != null) {
                return shown;
            }
        }
        return this.menu.hoveredSlotItem();
    }

    public List<Box> extraAreas(PanelComponent current) {
        return current == null ? List.of() : ScreenAreas.outside(current, this.menu.container());
    }

    public List<ItemDropTarget.Drop> dropTargets(PanelComponent current) {
        return current == null ? List.of() : ItemDropTarget.all(current);
    }

    static boolean onMenuSlots(PanelComponent current, double mx, double my) {
        List<BaseComponent> widgets = current.widgets();
        for (int i = widgets.size() - 1; i >= 0; i--) {
            BaseComponent widget = widgets.get(i);
            if (widget.isOver(mx, my)) {
                if (widget instanceof SlotGridComponent) {
                    return ((SlotGridComponent) widget).holdsMenu();
                }
                if (widget instanceof PlayerInventoryComponent) {
                    return ((PlayerInventoryComponent) widget).holdsMenu();
                }
                return widget instanceof SlotComponent && ((SlotComponent) widget).holdsMenu();
            }
        }
        return true;
    }

    public boolean mouseClicked(PanelComponent current, double mx, double my, int gameButton) {
        if (current == null) {
            return false;
        }
        boolean took = takesClick(current, mx, my, gameButton);
        if (!took && KeyRouter.button(gameButton, Platform.keyCodes()) == 0) {
            took = pressStack(current, mx, my);
        } else if (!took) {
            gamePress();
        }
        if (took && gameButton >= 0 && gameButton < 32) {
            this.panelPresses |= 1 << gameButton;
        }
        return took;
    }

    private boolean takesClick(PanelComponent current, double mx, double my, int gameButton) {
        if (current.capturing() && current.rawKey(KeyPress.mouse(gameButton))) {
            return true;
        }
        int button = KeyRouter.button(gameButton, Platform.keyCodes());
        boolean toPanel = button >= 0 && (current.popupOpen() || !onMenuSlots(current, mx, my));
        if (toPanel && current.mouseClicked(mx, my, button)) {
            return true;
        }
        return button >= 0 && this.host.clickTab(current.theme(), current.bounds(), mx, my);
    }

    public boolean mouseReleased(PanelComponent current, double mx, double my, int gameButton) {
        boolean pressed = gameButton >= 0 && gameButton < 32 && (this.panelPresses & 1 << gameButton) != 0;
        if (pressed) {
            this.panelPresses &= ~(1 << gameButton);
        }
        int button = KeyRouter.button(gameButton, Platform.keyCodes());
        if (current != null && button >= 0) {
            current.mouseReleased(mx, my, button);
        }
        return pressed || button == 0 && releaseStack(current, mx, my);
    }

    private static ExpandableHotbarComponent hotbar(PanelComponent current) {
        if (current == null) {
            return null;
        }
        for (BaseComponent widget : current.widgets()) {
            if (widget.visible() && widget instanceof ExpandableHotbarComponent) {
                return (ExpandableHotbarComponent) widget;
            }
        }
        return null;
    }

    private boolean pressStack(PanelComponent current, double mx, double my) {
        ExpandableHotbarComponent bar = hotbar(current);
        this.dragging = false;
        if (bar == null) {
            return false;
        }
        SlotLayout.Cell cell = this.menu.hoveredCell();
        ItemView carried = this.menu.carried();
        if (carried == null) {
            boolean pick = HotbarDrag.press(false, under(bar, cell, mx, my, null), this.menu.hoveredSlotItem() != null) == HotbarDrag.Act.PICK;
            this.origin = pick ? cell.index() : -1;
            this.barPick = pick;
            this.dragging = pick;
            return false;
        }
        HotbarDrag.Act act = HotbarDrag.press(true, under(bar, cell, mx, my, carried), cell != null);
        if (act == HotbarDrag.Act.PLACE) {
            placed(cell, carried);
            this.barPick = true;
            return false;
        }
        if (act == HotbarDrag.Act.RETURN && !this.barPick) {
            forget();
            return false;
        }
        return settle(act, bar, mx, my, carried);
    }

    private void gamePress() {
        if (this.menu.carried() == null) {
            SlotLayout.Cell cell = this.menu.hoveredCell();
            this.origin = cell == null ? -1 : cell.index();
            this.barPick = false;
        }
    }

    private void placed(SlotLayout.Cell cell, ItemView carried) {
        ItemView there = this.menu.hoveredSlotItem();
        if (there != null && !there.id().equals(carried.id())) {
            this.origin = cell.index();
        }
    }

    private void forget() {
        this.origin = -1;
        this.barPick = false;
        this.dragging = false;
    }

    private boolean releaseStack(PanelComponent current, double mx, double my) {
        boolean wasDragging = this.dragging;
        this.dragging = false;
        ExpandableHotbarComponent bar = hotbar(current);
        ItemView carried = this.menu.carried();
        if (!wasDragging || bar == null || carried == null) {
            return false;
        }
        SlotLayout.Cell cell = this.menu.hoveredCell();
        HotbarDrag.Under under = cell != null && !this.menu.mayPlace(cell.index()) ? HotbarDrag.Under.NOTHING : under(bar, cell, mx, my, carried);
        HotbarDrag.Act act = HotbarDrag.release(true, under, cell != null && cell.index() == this.origin);
        if (act == HotbarDrag.Act.PLACE) {
            placed(cell, carried);
            this.menu.click(cell.index(), 0);
            return true;
        }
        return settle(act, bar, mx, my, carried);
    }

    private static HotbarDrag.Under under(ExpandableHotbarComponent bar, SlotLayout.Cell cell, double mx, double my, ItemView carried) {
        if (cell != null) {
            return HotbarDrag.Under.SLOT;
        }
        ItemDropTarget.Drop drop = bar.isOver(mx, my) ? null : bar.targetAt((int) mx, (int) my);
        return drop != null && (carried == null || drop.fits(carried)) ? HotbarDrag.Under.TARGET : HotbarDrag.Under.NOTHING;
    }

    private boolean settle(HotbarDrag.Act act, ExpandableHotbarComponent bar, double mx, double my, ItemView carried) {
        if (act == HotbarDrag.Act.DROP) {
            if (bar.targetAt((int) mx, (int) my).acceptDrop(carried)) {
                this.menu.clearCarried();
                forget();
            } else {
                giveBack();
            }
            return true;
        }
        return act == HotbarDrag.Act.RETURN && giveBack();
    }

    private boolean giveBack() {
        int slot = giveBackSlot();
        if (slot < 0) {
            return false;
        }
        this.menu.click(slot, 0);
        forget();
        return true;
    }

    private int giveBackSlot() {
        if (this.origin >= 0 && this.menu.takes(this.origin)) {
            return this.origin;
        }
        for (SlotLayout.Cell cell : this.slots) {
            if (this.menu.playerSlot(cell.index()) && this.menu.takes(cell.index())) {
                return cell.index();
            }
        }
        return -1;
    }

    public boolean holdHotbar(PanelComponent current, boolean open) {
        ExpandableHotbarComponent bar = hotbar(current);
        if (bar != null) {
            bar.hold(open);
        }
        return bar != null;
    }

    public boolean mouseDragged(PanelComponent current, double mx, double my, int gameButton, double dx, double dy) {
        int button = KeyRouter.button(gameButton, Platform.keyCodes());
        return current != null && button >= 0 && current.mouseDragged(mx, my, button, dx, dy);
    }

    public boolean mouseScrolled(PanelComponent current, double mx, double my, double scrollY) {
        return current != null && current.mouseScrolled(mx, my, scrollY);
    }

    public boolean keyPressed(PanelComponent current, KeyStroke stroke) {
        if (current != null && FootprintGridComponent.isTurnKey(stroke.code())) {
            for (BaseComponent widget : current.widgets()) {
                if (widget.visible() && widget instanceof FootprintGridComponent fp && fp.carrying() && fp.turnCarried()) {
                    return true;
                }
            }
        }
        boolean took = current != null && (this.host.keyPressed(current, stroke) || current.focus() != null);
        if (!took) {
            gamePress();
        }
        return took;
    }

    public boolean keyReleased(PanelComponent current, KeyStroke stroke) {
        return current != null && this.host.keyReleased(current, stroke);
    }

    public boolean closeOverlay(PanelComponent current) {
        return current != null && current.closeOverlay();
    }

    public boolean charTyped(PanelComponent current, int codepoint) {
        return current != null && current.charTyped(codepoint);
    }

    public void tick(PanelComponent current) {
        if (current != null) {
            current.tickAll();
        }
    }

    public boolean removed(PanelComponent current) {
        if (this.host.away()) {
            return false;
        }
        if (current != null) {
            current.closingAll();
        }
        forget();
        return true;
    }

    public interface QuickMove {
        boolean carrying();

        boolean empty(int slot);

        boolean merges(int slot);

        void click(int slot);
    }

    /**
     * A slot of the game's player menu ({@code InventoryMenu}, fixed since 1.9) as its index in the player
     * inventory: armour 5 to 8 are 39 to 36, the rows keep 9 to 35, the hotbar 36 to 44 is 0 to 8, the offhand
     * 45 is 40; -1 for the craft result and grid. For a port whose names give no slot's inventory index.
     */
    public static int playerMenuSlot(int index) {
        if (index >= 5 && index <= 8) {
            return 44 - index;
        }
        if (index >= 9 && index <= 35) {
            return index;
        }
        if (index >= 36 && index <= 44) {
            return index - 36;
        }
        return index == 45 ? 40 : -1;
    }

    private static boolean equipment(int playerSlot) {
        return playerSlot >= 36 && playerSlot <= 40;
    }

    public static List<Integer> quickTargets(int from, int menuSize, IntUnaryOperator playerSlot, IntPredicate finds) {
        if (!hidesEquipment(menuSize, playerSlot, finds, false)) {
            return null;
        }
        int own = playerSlot.applyAsInt(from);
        boolean rows = own >= 9 && own <= 35;
        if (!rows && (own < 0 || own > 8)) {
            return null;
        }
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < menuSize; i++) {
            int p = playerSlot.applyAsInt(i);
            if (finds.test(i) && (rows ? p >= 0 && p <= 8 : p >= 9 && p <= 35)) {
                out.add(i);
            }
        }
        return out;
    }

    /**
     * True when the offhand key (swap with inventory slot 40) must do nothing: the menu holds the offhand slot
     * and no panel part places it, so the swapped stack would land out of sight.
     */
    public static boolean blocksOffhandSwap(int menuSize, IntUnaryOperator playerSlot, IntPredicate finds) {
        return hidesEquipment(menuSize, playerSlot, finds, true);
    }

    private static boolean hidesEquipment(int menuSize, IntUnaryOperator playerSlot, IntPredicate finds, boolean offhandOnly) {
        for (int i = 0; i < menuSize; i++) {
            int p = playerSlot.applyAsInt(i);
            if ((offhandOnly ? p == 40 : equipment(p)) && !finds.test(i)) {
                return true;
            }
        }
        return false;
    }

    public static void route(int from, List<Integer> targets, QuickMove menu) {
        menu.click(from);
        if (!menu.carrying()) {
            return;
        }
        for (int t : targets) {
            if (!menu.carrying()) {
                return;
            }
            if (menu.merges(t)) {
                menu.click(t);
            }
        }
        for (int t : targets) {
            if (!menu.carrying()) {
                return;
            }
            if (menu.empty(t)) {
                menu.click(t);
            }
        }
        if (menu.carrying()) {
            menu.click(from);
        }
    }

    public List<Integer> quickTargets(int from, int menuSize, IntUnaryOperator playerSlot) {
        return quickTargets(from, menuSize, playerSlot, this.placement::finds);
    }

    public boolean blocksOffhandSwap(int menuSize, IntUnaryOperator playerSlot) {
        return blocksOffhandSwap(menuSize, playerSlot, this.placement::finds);
    }
}
