package dev.dryaides.minuit.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** {@link MinuitContainerScreen}'s 1.18.2 and 1.19.2 spots: the carried stack sits on the menu, the tick is {@code containerTick}. */
abstract class ContainerScreenPort<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {

    ContainerScreenPort(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    abstract void minuitTick();

    @Override
    protected void containerTick() {
        super.containerTick();
        minuitTick();
    }

    final ItemStack heldStack() {
        return this.menu.getCarried();
    }

    final void setHeldStack(ItemStack stack) {
        this.menu.setCarried(stack);
    }

    static boolean mainInventorySlot(Slot s) {
        return s.container instanceof Inventory && s.getContainerSlot() < 36;
    }

    final int inventorySlotOf(int index) {
        Slot slot = this.menu.slots.get(index);
        return slot.container instanceof Inventory ? slot.getContainerSlot() : -1;
    }

    final Component inventoryTitle() {
        return this.playerInventoryTitle;
    }
}
