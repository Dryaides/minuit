package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Blends a smooth pack's container background over the screen: the game draws plain textured blits unblended, so
 * the clear texels outside the panel's rounded corners would show black.
 */
@Mixin(GuiGraphics.class)
public abstract class ContainerBlendMixin {

    @Inject(method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFF)V", at = @At("HEAD"))
    private void minuit$blendContainer(ResourceLocation texture, int x0, int x1, int y0, int y1, int z, float u0,
            float u1, float v0, float v1, CallbackInfo ci) {
        if (WholeGame.blendsContainer(texture.toString())) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    @Inject(method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFF)V", at = @At("RETURN"))
    private void minuit$endBlend(ResourceLocation texture, int x0, int x1, int y0, int y1, int z, float u0,
            float u1, float v0, float v1, CallbackInfo ci) {
        if (WholeGame.blendsContainer(texture.toString())) {
            RenderSystem.disableBlend();
        }
    }
}
