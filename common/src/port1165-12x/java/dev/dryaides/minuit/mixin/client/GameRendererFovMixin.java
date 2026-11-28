package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.port.mc.GameWorldView;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps the FOV of the world render (sprint, speed, spyglass, water), which the options value does not give. */
@Mixin(GameRenderer.class)
public abstract class GameRendererFovMixin {

    @Inject(method = "getFov", at = @At("RETURN"))
    private void minuit$tagFov(Camera camera, float partial, boolean useFovSetting, CallbackInfoReturnable<Double> cir) {
        if (useFovSetting) {
            GameWorldView.renderFov = cir.getReturnValueD();
        }
    }
}
