package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.internal.MenuLook;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LogoRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The modpack's logo, or none, in place of the game's ({@link MenuLook#logo}). 26.1.2, 26.2, 26.3. */
@Mixin(LogoRenderer.class)
public abstract class LogoRendererMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IFI)V", at = @At("HEAD"), cancellable = true)
    private void minuit$packLogo(GuiGraphicsExtractor graphics, int screenWidth, float alpha, int y, CallbackInfo ci) {
        if (MenuLook.logo(new GuiDraw(graphics), screenWidth, alpha)) {
            ci.cancel();
        }
    }
}
