package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.internal.MenuLook;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.SplashRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No splash text on the title when the modpack hides it ({@link MenuLook#hideSplash}). 1.20.1 and 1.21.1. */
@Mixin(SplashRenderer.class)
public abstract class SplashRendererMixin {

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;ILnet/minecraft/client/gui/Font;I)V", at = @At("HEAD"), cancellable = true)
    private void minuit$hideSplash(GuiGraphics graphics, int screenWidth, Font font, int color, CallbackInfo ci) {
        if (MenuLook.hideSplash()) {
            ci.cancel();
        }
    }
}
