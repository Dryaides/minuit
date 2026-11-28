package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.List;

/**
 * The player's 3 by 9 inventory over the hotbar, in one {@link SlotLayout#playerInventory} box. Display
 * mode takes the 36 items in vanilla's index order: 0 to 8 the hotbar, 9 to 35 the rows.
 */
public class PlayerInventoryComponent extends BaseComponent implements ItemSource, ItemDropTarget {

    public final SlotGridComponent rows;
    public final HotbarComponent hotbar;
    private String label;
    private final boolean hudHotbar;

    public PlayerInventoryComponent(Box inventory) {
        this(inventory, false);
    }

    public String label() {
        return this.label;
    }

    /**
     * @param hudHotbar true to draw the hotbar as the game's HUD bar ({@link HotbarComponent#hud}, 182 by 22,
     *                  cells 20 px apart, selection framed) under the rows, which stay 18 px slots. The bar is
     *                  centred on {@code inventory} ({@link SlotLayout#hudHotbar(Box)}) and its items sit level
     *                  with the rows' items. A container screen shows a vanilla menu's hotbar slots on the bar
     *                  by itself; a menu built for the HUD look takes {@link SlotLayout#playerCellsHud}.
     */
    public PlayerInventoryComponent(Box inventory, boolean hudHotbar) {
        super(inventory);
        this.hudHotbar = hudHotbar;
        this.rows = new SlotGridComponent(SlotLayout.inventoryRows(inventory), 3, 9);
        if (hudHotbar) {
            Box bar = SlotLayout.hudHotbar(inventory);
            this.hotbar = HotbarComponent.hud(bar.name(), bar.x(), bar.y());
        } else {
            this.hotbar = new HotbarComponent(SlotLayout.hotbar(inventory));
            this.hotbar.framesSelection(false);
        }
    }

    /** Display mode: the 36 items in vanilla's index order, null for an empty slot. */
    public PlayerInventoryComponent items(List<ItemView> all36) {
        List<ItemView> padded = new ArrayList<>(all36);
        while (padded.size() < 36) {
            padded.add(null);
        }
        this.hotbar.items(padded.subList(0, 9));
        this.rows.items(padded.subList(9, 36));
        return this;
    }

    public PlayerInventoryComponent label(String text) {
        this.label = text;
        return this;
    }

    /** Display mode: the vanilla index (0 to 35) and the mouse button of a click. */
    public PlayerInventoryComponent onClick(java.util.function.BiConsumer<Integer, Integer> indexAndButton) {
        this.hotbar.onClick(indexAndButton);
        this.rows.onClick((cell, button) -> indexAndButton.accept(cell + 9, button));
        return this;
    }

    /** True over menu slots, so the container screen gives the click to the game. */
    public boolean holdsMenu() {
        return this.rows.holdsMenu() && this.hotbar.holdsMenu();
    }

    /**
     * The rows' wells, then the hotbar's. On the HUD look each hotbar index gives two: the HUD item's own
     * 16 px box first, for a menu built for that look, then the classic row's 18 px well shifted onto the bar,
     * for a vanilla menu. The exact box comes first because vanilla slots 3 to 5 also fall in HUD cells 3 to 5.
     */
    @Override
    protected List<SlotLayout.Well> menuWells() {
        if (!holdsMenu()) {
            return List.of();
        }
        List<SlotLayout.Well> out = new ArrayList<>(this.rows.menuWells());
        if (!this.hudHotbar) {
            out.addAll(this.hotbar.menuWells());
            return out;
        }
        List<SlotLayout.Cell> classic = SlotLayout.cells(SlotLayout.hotbar(box()), 0);
        for (int i = 0; i < 9; i++) {
            int ix = this.hotbar.itemX(i);
            int iy = this.hotbar.itemY(i);
            SlotLayout.Cell cell = classic.get(i);
            out.add(new SlotLayout.Well(new Box("hud" + i, ix, iy, 16, 16), 0, 0));
            out.add(new SlotLayout.Well(new Box("slot" + i, cell.x() - 1, cell.y() - 1, SlotLayout.PITCH, SlotLayout.PITCH),
                    ix - cell.x(), iy - cell.y()));
        }
        return out;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (this.label != null) {
            d.text(this.label, this.x + 1, this.y + 1 - SlotLayout.LABEL_GAP, theme.palette().text());
        }
        this.rows.draw(d, theme, mx, my, this.delta);
        this.hotbar.draw(d, theme, mx, my, this.delta);
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        List<String> tip = this.rows.tooltipAt(mx, my);
        return tip != null ? tip : this.hotbar.tooltipAt(mx, my);
    }

    @Override
    public ItemView itemAt(double mx, double my) {
        ItemView item = this.rows.itemAt(mx, my);
        return item != null ? item : this.hotbar.itemAt(mx, my);
    }

    @Override
    public List<Drop> dropTargets() {
        List<Drop> out = new ArrayList<>(this.rows.dropTargets());
        out.addAll(this.hotbar.dropTargets());
        return out;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        return this.rows.mouseClicked(mx, my, button) || this.hotbar.mouseClicked(mx, my, button);
    }

    /** {@link SlotGridComponent#keys} on the rows and the hotbar. */
    public PlayerInventoryComponent keys(boolean on) {
        this.rows.keys(on);
        this.hotbar.keys(on);
        return this;
    }

    @Override
    public List<BaseComponent> stops() {
        List<BaseComponent> out = new ArrayList<>(this.rows.stops());
        out.addAll(this.hotbar.stops());
        return out;
    }

    @Override
    public void tick() {
        this.rows.tick();
        this.hotbar.tick();
    }
}
