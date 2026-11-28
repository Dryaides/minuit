package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.resources.ResourceLocation;

/** Binds a texture for the next blit, the one call that differs between 1.16.5 and 1.18.2+. */
final class GameBind {

    private GameBind() {
    }

    static void texture(ResourceLocation texture) {
        RenderSystem.setShaderTexture(0, texture);
    }
}
