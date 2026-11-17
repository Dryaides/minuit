package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The label of the game's buttons in the theme's button ink while the whole-game pack is loaded
 * ({@link WholeGame#buttonText}): the game writes it white, which a light theme's face would swallow. Unchanged
 * otherwise; optional, so a mod that rewrites the draw keeps its own.
 */
@Mixin(AbstractButton.class)
public abstract class ButtonLabelMixin {

    @ModifyArg(method = "renderWidget", require = 0, index = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/AbstractButton;renderString(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;I)V"))
    private int minuit$buttonInk(int color) {
        return WholeGame.buttonText(color, ((AbstractWidget) (Object) this).active);
    }
}
