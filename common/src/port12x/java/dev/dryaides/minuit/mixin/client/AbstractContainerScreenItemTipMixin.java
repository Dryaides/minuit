package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.client.ItemTipHook;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Declared item tips ({@link ItemTipHook}) on a container slot's tooltip on 1.21.1 and 1.20.1: the game draws it
 * through the stack-less overload, so the stack comes from the hovered slot. Creative tabs go through here too.
 * Only on Fabric; Forge and NeoForge pass the stack and fire their own event.
 */
@Mixin(value = AbstractContainerScreen.class, priority = 500)
public abstract class AbstractContainerScreenItemTipMixin {

    @Shadow
    protected Slot hoveredSlot;

    @Redirect(method = "renderTooltip(Lnet/minecraft/client/gui/GuiGraphics;II)V", require = 0,
            at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;II)V"))
    private void minuit$itemTip(GuiGraphics graphics, Font font, List<Component> lines,
                                Optional<TooltipComponent> image, int x, int y) {
        List<ClientTooltipComponent> parts = this.hoveredSlot == null ? null
                : ItemTipHook.parts(this.hoveredSlot.getItem(), lines, image);
        if (parts == null) {
            graphics.renderTooltip(font, lines, image, x, y);
        } else {
            ((GuiGraphicsAccessor) graphics).minuit$renderTooltip(font, parts, x, y,
                    DefaultTooltipPositioner.INSTANCE);
        }
    }
}
