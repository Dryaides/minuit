package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The player list (Tab) in the theme of the whole-game pack while it is loaded: the game draws its box and row
 * cells with plain fills and its header, footer and names in white, so the colours change at those calls
 * ({@link WholeGame#tabFill}, {@link WholeGame#tabText}).
 */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {

    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"), index = 4, require = 0)
    private int minuit$fill(int color) {
        return WholeGame.tabFill(color);
    }

    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)V"),
            index = 4, require = 0)
    private int minuit$headerInk(int color) {
        return WholeGame.tabText(color, false);
    }

    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"),
            index = 4, require = 0)
    private int minuit$nameInk(int color) {
        return WholeGame.tabText(color, true);
    }
}
