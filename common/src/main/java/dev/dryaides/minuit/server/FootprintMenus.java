package dev.dryaides.minuit.server;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.internal.FootprintMenuLogic;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * A footprint grid in a menu: one slot per cell, the anchor cell's slot holds the stack, the cells it covers stay
 * empty. Build one in the menu's constructor on both sides, add {@link #data()} with {@code addDataSlots}, and call
 * it from the menu:
 *
 * <pre>{@code
 * public void clicked(int slot, int button, ClickType type, Player player) {
 *     int s = footprints.clicked(slot, button, type);
 *     if (s != FootprintMenus.HANDLED) super.clicked(s, button, type, player);
 * }
 * public boolean clickMenuButton(Player player, int id) {
 *     return footprints.clickButton(id) || super.clickMenuButton(player, id);
 * }
 * // quickMoveStack: a stack moving into the grid goes through quickMoveInto
 * }</pre>
 *
 * The client screen shows it with {@code FootprintGridComponent.menu(firstSlot, footprints::turned,
 * footprints::carriedTurned)}. Sizes ({@link FootprintRules#size}) must read only what the client also has: item
 * tags or the stack's components. Persist the anchor stacks as usual plus {@link #turnedBits}; after a load, call
 * {@link #settle}. The container's {@code canPlaceItem} must refuse what does not fit, else a hopper fills a
 * covered cell. Not on 1.12.2.
 */
@Incubating
public final class FootprintMenus {

    /** {@link #clicked}'s answer when it took the click: the menu does not pass it on. */
    public static final int HANDLED = Integer.MIN_VALUE;
    public static final int TURN = FootprintMenuLogic.TURN;

    private final int first;
    private final List<Slot> cells;
    private final int[] words;
    private final ContainerData data;
    private final FootprintMenuLogic<ItemStack> logic;
    private IntFunction<Slot> hotbar = i -> null;

    /**
     * @param cells     the grid's slots in reading order, the first at menu index {@code firstSlot}
     * @param carried   the menu's {@code getCarried}
     * @param setCarried the menu's {@code setCarried}
     */
    public FootprintMenus(int cols, int rows, FootprintRules<ItemStack> rules, int firstSlot, List<Slot> cells,
                          Supplier<ItemStack> carried, Consumer<ItemStack> setCarried) {
        if (cells.size() != cols * rows) {
            throw new IllegalArgumentException(cells.size() + " slots for " + cols + " by " + rows + " cells");
        }
        this.first = firstSlot;
        this.cells = cells;
        // 16 turn bits a value, as the data packet carries a short; the last value is the carried piece's turn.
        this.words = new int[(cols * rows + 15) / 16 + 1];
        int[] w = this.words;
        this.data = new ContainerData() {
            @Override
            public int get(int i) {
                return w[i];
            }

            @Override
            public void set(int i, int value) {
                w[i] = value & 0xFFFF;
            }

            @Override
            public int getCount() {
                return w.length;
            }
        };
        this.logic = new FootprintMenuLogic<ItemStack>(cols, rows, rules, new FootprintMenuLogic.Stacks<ItemStack>() {
            @Override
            public ItemStack get(int cell) {
                return cells.get(cell).getItem();
            }

            @Override
            public void set(int cell, ItemStack stack) {
                cells.get(cell).set(stack);
            }

            @Override
            public ItemStack carried() {
                return carried.get();
            }

            @Override
            public void carried(ItemStack stack) {
                setCarried.accept(stack);
            }

            @Override
            public boolean empty(ItemStack stack) {
                return stack.isEmpty();
            }

            @Override
            public int count(ItemStack stack) {
                return stack.getCount();
            }

            @Override
            public int max(ItemStack stack) {
                return cells.get(0).getMaxStackSize(stack);
            }

            @Override
            public ItemStack withCount(ItemStack stack, int count) {
                if (count <= 0) {
                    return ItemStack.EMPTY;
                }
                ItemStack out = stack.copy();
                out.setCount(count);
                return out;
            }

            @Override
            public boolean same(ItemStack a, ItemStack b) {
                return !a.isEmpty() && ItemStack.matches(withCount(a, 1), withCount(b, 1));
            }

            @Override
            public boolean turned(int cell) {
                return FootprintMenus.this.turned(cell);
            }

            @Override
            public void turned(int cell, boolean on) {
                bit(cell, on);
            }

            @Override
            public boolean carriedTurned() {
                return FootprintMenus.this.carriedTurned();
            }

            @Override
            public void carriedTurned(boolean on) {
                w[w.length - 1] = on ? 1 : 0;
            }
        });
    }

    /** Where number keys take their stack: hotbar index 0-8 (40 the offhand) to the menu's slot for it. */
    public FootprintMenus hotbar(IntFunction<Slot> hotbar) {
        this.hotbar = hotbar;
        return this;
    }

    public FootprintMenus turning(boolean on) {
        this.logic.turning(on);
        return this;
    }

    /** A locked or missing cell: nothing goes there. */
    public FootprintMenus block(int col, int row) {
        this.logic.block(col, row, true);
        return this;
    }

    /** The turn bits, synced to the client by the menu; add it with {@code addDataSlots}. */
    public ContainerData data() {
        return this.data;
    }

    public boolean turned(int cell) {
        return (this.words[cell / 16] >> (cell % 16) & 1) != 0;
    }

    public boolean carriedTurned() {
        return this.words[this.words.length - 1] != 0;
    }

    private void bit(int cell, boolean on) {
        int m = 1 << (cell % 16);
        this.words[cell / 16] = on ? this.words[cell / 16] | m : this.words[cell / 16] & ~m;
    }

    /** The turn bits to save with the stacks, one per anchor cell. */
    public long[] turnedBits() {
        java.util.BitSet b = new java.util.BitSet();
        for (int i = 0; i < this.cells.size(); i++) {
            if (turned(i)) {
                b.set(i);
            }
        }
        return b.toLongArray();
    }

    /** After a load: restores the saved turn bits, then puts every stack on a place it fits; the rest goes to {@code overflow}. */
    public void settle(long[] turnedBits, Consumer<ItemStack> overflow) {
        java.util.BitSet b = java.util.BitSet.valueOf(turnedBits);
        for (int i = 0; i < this.cells.size(); i++) {
            bit(i, b.get(i));
        }
        this.logic.settle(ItemStack.EMPTY, overflow);
    }

    /**
     * The menu's click: {@link #HANDLED} when the grid took it, else the slot to hand to the game's own click
     * (a covered cell's anchor for a quick move, a throw, a clone or a gather). {@code type} is the game's
     * {@code ClickType} ({@code ContainerInput} from 26.1).
     */
    public int clicked(int slot, int button, Enum<?> type) {
        int cell = slot - this.first;
        if (cell < 0 || cell >= this.cells.size()) {
            return slot;
        }
        String t = type.name();
        if ("PICKUP".equals(t)) {
            this.logic.click(cell, button == 1);
            return HANDLED;
        }
        if ("SWAP".equals(t)) {
            Slot bar = this.hotbar.apply(button);
            if (bar != null) {
                ItemStack had = bar.getItem();
                ItemStack now = this.logic.hotbarSwap(cell, had);
                if (now != had) {
                    bar.set(now);
                }
            }
            return HANDLED;
        }
        if ("QUICK_CRAFT".equals(t)) {
            return HANDLED;
        }
        int anchor = this.logic.anchorOf(cell);
        return anchor < 0 ? HANDLED : this.first + anchor;
    }

    /** The menu's button: {@link #TURN} turns the carried piece; false for other ids. */
    public boolean clickButton(int id) {
        return this.logic.clickButton(id);
    }

    /** A shift-click into the grid: fills stacks of the same item, then the first free spot. Returns what is left. */
    public ItemStack quickMoveInto(ItemStack stack) {
        return this.logic.quickMoveInto(stack);
    }

    /** True when the stack fits somewhere in the grid as it is: a hopper's check for {@code canPlaceItem}. */
    public boolean fits(ItemStack stack) {
        return this.logic.grid().findFree(stack, true) >= 0;
    }
}
