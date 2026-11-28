package dev.dryaides.minuit.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The field of view the game renders this frame with; Camera carries it from 26.1 only. */
@Mixin(GameRenderer.class)
public interface GameRendererInvoker {

    @Invoker("getFov")
    float minuit$fov(Camera camera, float partial, boolean useFovSetting);
}
