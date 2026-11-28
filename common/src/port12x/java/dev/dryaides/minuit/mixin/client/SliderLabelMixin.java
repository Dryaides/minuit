package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.internal.GameArea;
import dev.dryaides.minuit.internal.WholeGame;
import dev.dryaides.minuit.internal.LabelShadow;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The label of the game's sliders in the theme's button ink while the whole-game pack is loaded, as {@link ButtonLabelMixin}. */
@Mixin(AbstractSliderButton.class)
public abstract class SliderLabelMixin {

    @ModifyArg(method = "renderWidget", require = 0, index = 3, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/AbstractSliderButton;renderScrollingString(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;II)V"))
    private int minuit$sliderInk(int color) {
        int ink = WholeGame.buttonText(color, ((AbstractWidget) (Object) this).active);
        LabelShadow.ink = WholeGame.on(GameArea.MENUS) ? ink : 0;
        return ink;
    }

    @Inject(method = "renderWidget", require = 0, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/components/AbstractSliderButton;renderScrollingString(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;II)V"))
    private void minuit$labelDone(CallbackInfo ci) {
        LabelShadow.ink = 0;
    }
}
