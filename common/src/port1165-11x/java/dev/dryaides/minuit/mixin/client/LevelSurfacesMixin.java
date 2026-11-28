package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import dev.dryaides.minuit.port.mc.BubbleLayer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The world pass of surface tags at the end of the level's render, depth buffer still the world's, on both
 * loaders. The pose is the camera's rotation as the game renderer hands it to the level renderer.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelSurfacesMixin {

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void minuit$surfaces(CallbackInfo ci) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        PoseStack pose = new PoseStack();
        pose.mulPose(Vector3f.XP.rotationDegrees(camera.getXRot()));
        pose.mulPose(Vector3f.YP.rotationDegrees(camera.getYRot() + 180F));
        BubbleLayer.surfaces(pose);
    }
}
