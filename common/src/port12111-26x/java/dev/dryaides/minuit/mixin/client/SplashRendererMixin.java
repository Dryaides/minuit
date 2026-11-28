package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.internal.MenuLook;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SplashRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No splash text on the title when the modpack hides it ({@link MenuLook#hideSplash}). 26.1.2, 26.2, 26.3. */
@Mixin(SplashRenderer.class)
public abstract class SplashRendererMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;ILnet/minecraft/client/gui/Font;F)V", at = @At("HEAD"), cancellable = true)
    private void minuit$hideSplash(GuiGraphicsExtractor graphics, int screenWidth, Font font, float alpha, CallbackInfo ci) {
        if (MenuLook.hideSplash()) {
            ci.cancel();
        }
    }
}
