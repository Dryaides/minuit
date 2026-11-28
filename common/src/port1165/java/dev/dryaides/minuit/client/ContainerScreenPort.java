package dev.dryaides.minuit.client;

import dev.dryaides.minuit.internal.ContainerLogic;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** {@link MinuitContainerScreen}'s 1.16.5 spots: the carried stack sits on the player's inventory, the tick is {@code tick}. */
abstract class ContainerScreenPort<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {

    ContainerScreenPort(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    abstract void minuitTick();

    @Override
    public void tick() {
        super.tick();
        minuitTick();
    }

    final ItemStack heldStack() {
        return this.minecraft.player.inventory.getCarried();
    }

    final void setHeldStack(ItemStack stack) {
        this.minecraft.player.inventory.setCarried(stack);
    }

    /** Armour and offhand slots are the inventory slots with an empty-slot icon (1.16 Slot hides its index). */
    static boolean mainInventorySlot(Slot s) {
        return s.container instanceof Inventory && s.getNoItemIcon() == null;
    }

    final int inventorySlotOf(int index) {
        return this.menu instanceof InventoryMenu ? ContainerLogic.playerMenuSlot(index) : -1;
    }

    final Component inventoryTitle() {
        return this.inventory.getDisplayName();
    }
}
