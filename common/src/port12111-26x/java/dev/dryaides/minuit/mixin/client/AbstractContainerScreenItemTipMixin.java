package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.client.ItemTipHook;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Carries the hovered slot's stack to {@link ItemTipHook} while a container screen queues its tooltip on 26.x: the
 * game queues it through the stack-less overload. Creative tabs go through here too. Only on Fabric.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenItemTipMixin {

    @Shadow
    protected Slot hoveredSlot;

    @Inject(method = "extractTooltip", at = @At("HEAD"))
    private void minuit$carryStack(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        Slot slot = this.hoveredSlot;
        ItemTipHook.carry(slot != null && slot.hasItem() ? slot.getItem() : ItemStack.EMPTY);
    }

    @Inject(method = "extractTooltip", at = @At("RETURN"))
    private void minuit$dropStack(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        ItemTipHook.carry(ItemStack.EMPTY);
    }
}
