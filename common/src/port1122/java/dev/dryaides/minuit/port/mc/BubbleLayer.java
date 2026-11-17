package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.WorldBubbles;
import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.internal.BubbleFrame;
import net.minecraft.client.Minecraft;

/**
 * The HUD layer of {@link WorldBubbles} and the world tags: bubbles first, then tags, over a {@link GameWorldView}.
 * Client only, render thread only.
 */
public final class BubbleLayer {

    private BubbleLayer() {
    }

    public static void render(float partial) {
        if (WorldBubbles.said().isEmpty() && !WorldTags.any()) {
            return;
        }
        GuiDraw d = new GuiDraw();
        BubbleFrame.draw(d, new GameWorldView(Minecraft.getMinecraft(), d.guiWidth(), d.guiHeight(), partial), partial);
    }
}
