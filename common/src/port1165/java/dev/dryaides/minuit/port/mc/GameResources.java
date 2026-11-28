package dev.dryaides.minuit.port.mc;

import net.minecraft.client.Minecraft;

/** Reads a file of the loaded resource packs; per version because the id type differs. */
final class GameResources {

    private GameResources() {
    }

    /** A file of the loaded resource packs; throws when no pack holds it. */
    static java.io.InputStream resource(net.minecraft.resources.ResourceLocation id) throws java.io.IOException {
        return Minecraft.getInstance().getResourceManager().getResource(id).getInputStream();
    }
}
