package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The label of the game's sliders in the theme's button ink while the whole-game pack is loaded, as {@link ButtonLabelMixin}. */
@Mixin(AbstractSliderButton.class)
public abstract class SliderLabelMixin {

    @ModifyArg(method = "renderWidget", require = 0, index = 3, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/AbstractSliderButton;renderScrollingString(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;II)V"))
    private int minuit$sliderInk(int color) {
        return WholeGame.buttonText(color, ((AbstractWidget) (Object) this).active);
    }
}
