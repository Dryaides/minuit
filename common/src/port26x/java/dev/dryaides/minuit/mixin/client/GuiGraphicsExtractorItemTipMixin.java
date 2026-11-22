package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.client.ItemTipHook;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Declared item tips ({@link ItemTipHook}) on 26.x: the stack overload carries its stack, and every queue overload
 * hands its parts to the hook, which applies the rules once. Matching the queue by name keeps one hook across
 * 26.1.2 (seven arguments) and 26.3 (an eighth). Only on Fabric; NeoForge carries the stack to its own event.
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorItemTipMixin {

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At("HEAD"))
    private void minuit$carryStack(Font font, ItemStack stack, int x, int y, CallbackInfo ci) {
        ItemTipHook.carry(stack);
    }

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At("RETURN"))
    private void minuit$dropStack(Font font, ItemStack stack, int x, int y, CallbackInfo ci) {
        ItemTipHook.carry(ItemStack.EMPTY);
    }

    @ModifyVariable(method = "setTooltipForNextFrameInternal*", at = @At("HEAD"), argsOnly = true)
    private List<ClientTooltipComponent> minuit$itemTip(List<ClientTooltipComponent> lines) {
        return ItemTipHook.take(lines);
    }
}
