package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.internal.WholeGame;
import dev.dryaides.minuit.port.mc.GameScreens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The game's dark grey labels on a container screen's panel (its title, "Inventory") in the theme's text colour while
 * the whole-game pack is loaded ({@link WholeGame#panelText}), one hook for every container screen, the game's and
 * mods', that writes in that grey. Every text overload ends in this one.
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class PanelTextMixin {

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private int minuit$panelInk(int color) {
        return WholeGame.packLoaded() && GameScreens.current() instanceof AbstractContainerScreen<?>
                ? WholeGame.panelText(color) : color;
    }
}
