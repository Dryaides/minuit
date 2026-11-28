package dev.dryaides.minuit.forge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.port.mc.BubbleLayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The world pass of surface tags on Forge 26, which has no level-render event. NeoForge posts its
 * SubmitCustomGeometryEvent right after this method with the same pose stack and collector; Fabric's
 * COLLECT_SUBMITS fires at the same point.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelSurfacesMixin {

    @Inject(method = "submitBlockDestroyAnimation", at = @At("RETURN"))
    private void minuit$surfaces(PoseStack pose, SubmitNodeCollector collector, LevelRenderState state, CallbackInfo ci) {
        BubbleLayer.surfaces(pose, collector, state.cameraRenderState);
    }
}
