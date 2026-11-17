package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.client.WorldBubbles;
import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.internal.BubbleFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The HUD layer of {@link WorldBubbles} and {@link WorldTags}: draws the 1.20.1 client's {@link GameWorldView}.
 * Client only, render thread only.
 */
public final class BubbleLayer {

    private BubbleLayer() {
    }

    public static void render(GuiGraphics graphics, float partial) {
        if (WorldBubbles.said().isEmpty() && !WorldTags.any()) {
            return;
        }
        GuiDraw d = new GuiDraw(graphics);
        BubbleFrame.draw(d, new GameWorldView(Minecraft.getInstance(), d.guiWidth(), d.guiHeight(), partial), partial);
    }
}
