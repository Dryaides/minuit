package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.client.ItemTipHook;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Declared item tips ({@link ItemTipHook}) on the stack overload of the game's tooltip, for screens other than
 * the containers (see {@link AbstractContainerScreenItemTipMixin}). Only on Fabric; Forge and NeoForge patch this
 * path and fire their own event.
 */
@Mixin(value = GuiGraphics.class, priority = 500)
public abstract class GuiGraphicsItemTipMixin {

    @Redirect(method = "renderTooltip(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
            require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;II)V"))
    private void minuit$itemTip(GuiGraphics self, Font font, List<Component> lines, Optional<TooltipComponent> image,
                                int x, int y, Font sameFont, ItemStack stack, int sameX, int sameY) {
        List<ClientTooltipComponent> parts = ItemTipHook.parts(stack, lines, image);
        if (parts == null) {
            self.renderTooltip(font, lines, image, x, y);
        } else {
            ((GuiGraphicsAccessor) self).minuit$renderTooltip(font, parts, x, y, DefaultTooltipPositioner.INSTANCE);
        }
    }
}
