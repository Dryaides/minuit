package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.client.MinuitContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Drops vanilla's white slot hover on a {@link MinuitContainerScreen}: it vanishes on a light theme, and
 * the screen's slot components draw the theme's hover instead. 1.16.5 has no highlight method: the hover is
 * the one gradient fill of {@code render}. Forge colours it through {@code getSlotColor}, which the screen
 * also overrides. The low priority gives the call to another mod's redirect of it.
 */
@Mixin(value = AbstractContainerScreen.class, priority = 500)
public abstract class ContainerHoverMixin {

    @Redirect(method = "render", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;fillGradient(Lcom/mojang/blaze3d/vertex/PoseStack;IIIIII)V"))
    private void minuit$themeHover(AbstractContainerScreen<?> screen, PoseStack pose, int x0, int y0, int x1, int y1,
                                   int from, int to) {
        if (!((Object) this instanceof MinuitContainerScreen<?>)) {
            ((GuiComponentInvoker) screen).minuit$fillGradient(pose, x0, y0, x1, y1, from, to);
        }
    }
}
