package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.client.ItemTipHook;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Declared item tips ({@link ItemTipHook}) where the game draws a stack's tooltip on 1.19.2 and 1.18.2: the stack
 * overload, which the container screens call with the hovered slot's stack. Only on Fabric; Forge patches this
 * overload and fires its own event, so the redirect may not apply there.
 */
@Mixin(value = Screen.class, priority = 500)
public abstract class ScreenItemTipMixin {

    @Redirect(method = "renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;II)V",
            require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/List;Ljava/util/Optional;II)V"))
    private void minuit$itemTip(Screen self, PoseStack pose, List<Component> lines, Optional<TooltipComponent> image,
                                int x, int y, PoseStack samePose, ItemStack stack, int sameX, int sameY) {
        List<ClientTooltipComponent> parts = ItemTipHook.parts(stack, lines, image);
        if (parts == null) {
            self.renderTooltip(pose, lines, image, x, y);
        } else {
            ((ScreenTooltipAccessor) self).minuit$renderTooltip(pose, parts, x, y);
        }
    }
}
