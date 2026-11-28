package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.internal.MenuLook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LogoRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The modpack's logo, or none, in place of the game's ({@link MenuLook#logo}). 1.20.1 and 1.21.1. */
@Mixin(LogoRenderer.class)
public abstract class LogoRendererMixin {

    @Inject(method = "renderLogo(Lnet/minecraft/client/gui/GuiGraphics;IFI)V", at = @At("HEAD"), cancellable = true)
    private void minuit$packLogo(GuiGraphics graphics, int screenWidth, float alpha, int y, CallbackInfo ci) {
        if (MenuLook.logo(new GuiDraw(graphics), screenWidth, alpha)) {
            ci.cancel();
        }
    }
}
