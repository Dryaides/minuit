package dev.dryaides.minuit.port.mc;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** Binds a texture for the next blit, the one call that differs between 1.16.5 and 1.18.2+. */
final class GameBind {

    private GameBind() {
    }

    static void texture(ResourceLocation texture) {
        Minecraft.getInstance().getTextureManager().bind(texture);
    }
}
