package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.internal.GameArea;
import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The label of the game's buttons and sliders in the theme's button ink while the whole-game pack is loaded
 * ({@link WholeGame#buttonText}), shadowed by {@link WholeGame#labelShadow}: the game writes it white on a face the
 * pack may have made light. Optional, so a mod that rewrites the draw keeps its own.
 */
@Mixin(value = AbstractWidget.class, priority = 500)
public abstract class ButtonLabelMixin {

    @Redirect(method = "renderButton", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/AbstractWidget;drawCenteredString(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
    private void minuit$buttonInk(PoseStack pose, Font font, Component text, int x, int y, int color) {
        Object self = this;
        if (!WholeGame.on(GameArea.MENUS) || !(self instanceof AbstractButton || self instanceof AbstractSliderButton)) {
            GuiComponent.drawCenteredString(pose, font, text, x, y, color);
            return;
        }
        int ink = WholeGame.buttonText(color, ((AbstractWidget) self).active);
        float left = x - font.width(text) / 2F;
        if (WholeGame.labelShadow(ink, true)) {
            font.drawShadow(pose, text, left, y, ink);
        } else {
            font.draw(pose, text, left, y, ink);
        }
    }
}
