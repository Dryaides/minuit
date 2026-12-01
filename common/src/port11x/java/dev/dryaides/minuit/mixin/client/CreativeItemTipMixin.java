package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.client.ItemTipHook;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * As {@link ScreenItemTipMixin}, for the creative screen's override of the stack overload: on the search tab it
 * builds its own lines (the tab names) and calls the stack-less overload; other tabs go through the super call.
 */
@Mixin(value = CreativeModeInventoryScreen.class, priority = 500)
public abstract class CreativeItemTipMixin {

    @Redirect(method = "renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;II)V",
            require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen;renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/List;Ljava/util/Optional;II)V"))
    private void minuit$itemTip(CreativeModeInventoryScreen self, PoseStack pose, List<Component> lines,
                                Optional<TooltipComponent> image, int x, int y, PoseStack samePose, ItemStack stack,
                                int sameX, int sameY) {
        List<ClientTooltipComponent> parts = ItemTipHook.parts(stack, lines, image);
        if (parts == null) {
            self.renderTooltip(pose, lines, image, x, y);
        } else {
            ((ScreenTooltipAccessor) self).minuit$renderTooltip(pose, parts, x, y);
        }
    }
}
