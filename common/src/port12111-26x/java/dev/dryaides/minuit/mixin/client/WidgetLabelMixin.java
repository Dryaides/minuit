package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.internal.GameArea;
import dev.dryaides.minuit.internal.WholeGame;
import dev.dryaides.minuit.port.mc.LabelInk;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The labels of the game's buttons, checkboxes and sliders in the theme's button ink while the whole-game pack is
 * loaded ({@link WholeGame#buttonText}), as {@code ButtonLabelMixin} on 1.21. On 26.x every widget label goes through
 * the collector this method makes, which writes white; string widgets and tabs keep it. Optional, so a mod that
 * rewrites the method keeps its own.
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class WidgetLabelMixin {

    @Inject(method = "textRendererForWidget", at = @At("RETURN"), require = 0)
    private void minuit$labelInk(AbstractWidget widget, GuiGraphicsExtractor.HoveredTextEffects effects,
                                 CallbackInfoReturnable<ActiveTextCollector> cir) {
        if (WholeGame.on(GameArea.MENUS) && (widget instanceof AbstractButton || widget instanceof AbstractSliderButton)
                && cir.getReturnValue() instanceof LabelInk collector) {
            collector.minuit$ink(WholeGame.buttonText(0xFFFFFFFF, widget.active));
        }
    }
}
