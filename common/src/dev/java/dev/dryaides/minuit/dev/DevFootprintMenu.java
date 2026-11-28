package dev.dryaides.minuit.dev;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.SlotLayout;
import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.footprint.Size;
import dev.dryaides.minuit.server.FootprintMenus;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class DevFootprintMenu extends AbstractContainerMenu {

    public static final int COLS = 8;
    public static final int ROWS = 9;
    public static final Box GRID = SlotLayout.grid("grid", 8, 18, ROWS, COLS);
    public static final Box INV = SlotLayout.playerInventory("inv", 8, SlotLayout.inventoryTop(18, ROWS));
    public static final int WIDTH = 176;
    public static final int HEIGHT = SlotLayout.inventoryTop(18, ROWS) + 76 + SlotLayout.EDGE;
    public static final SimpleContainer SHARED = savaru();
    private static long[] sharedTurns = new long[0];

    private final Container container;
    private final boolean server;
    public final FootprintMenus footprints;

    public static Size size(String itemId) {
        switch (itemId) {
            case "minecraft:iron_axe":
            case "minecraft:iron_pickaxe":
                return new Size(1, 2);
            case "minecraft:iron_sword":
                return new Size(2, 3);
            case "minecraft:shield":
                return new Size(2, 2);
            default:
                return Size.ONE;
        }
    }

    private static SimpleContainer savaru() {
        SimpleContainer c = new SimpleContainer(COLS * ROWS);
        c.setItem(0, new ItemStack(Items.IRON_AXE));
        c.setItem(1, new ItemStack(Items.IRON_PICKAXE));
        c.setItem(2, new ItemStack(Items.IRON_SWORD));
        return c;
    }

    public DevFootprintMenu(MenuType<?> type, int id, Inventory inventory) {
        this(type, id, inventory, new SimpleContainer(COLS * ROWS), false);
    }

    public DevFootprintMenu(MenuType<?> type, int id, Inventory inventory, Container container, boolean server) {
        super(type, id);
        this.container = container;
        this.server = server;
        List<Slot> cells = new ArrayList<>();
        for (SlotLayout.Cell c : SlotLayout.cells(GRID, 0)) {
            cells.add(addSlot(new Slot(container, c.index(), c.x(), c.y())));
        }
        int firstInv = this.slots.size();
        for (SlotLayout.Cell c : SlotLayout.playerCells(INV)) {
            addSlot(new Slot(inventory, c.index(), c.x(), c.y()));
        }
        this.footprints = new FootprintMenus(COLS, ROWS, new FootprintRules<ItemStack>() {
            @Override
            public Size size(ItemStack stack) {
                return DevFootprintMenu.size(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            }

            @Override
            public boolean stacks(ItemStack held, ItemStack placed) {
                return ItemStack.isSameItemSameComponents(held, placed) && placed.getCount() < placed.getMaxStackSize();
            }
        }, 0, cells, this::getCarried, this::setCarried)
                // playerCells puts the hotbar last: inventory slots 0-8 sit 27 slots after the first one.
                .hotbar(b -> b >= 0 && b < 9 ? this.slots.get(firstInv + 27 + b) : null);
        addDataSlots(this.footprints.data());
        if (server) {
            this.footprints.settle(sharedTurns, stack -> inventory.player.drop(stack, false));
        }
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        int s = this.footprints.clicked(slot, button, input);
        if (s != FootprintMenus.HANDLED) {
            super.clicked(s, button, input, player);
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return this.footprints.clickButton(id) || super.clickMenuButton(player, id);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (this.server) {
            sharedTurns = this.footprints.turnedBits();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack moved = stack.copy();
        int grid = COLS * ROWS;
        if (slotIndex < grid) {
            if (!moveItemStackTo(stack, grid, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            ItemStack left = this.footprints.quickMoveInto(stack);
            if (left.getCount() == stack.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.setByPlayer(left);
            return moved;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return moved;
    }
}
