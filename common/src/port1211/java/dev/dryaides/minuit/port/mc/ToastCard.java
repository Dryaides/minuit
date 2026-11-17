package dev.dryaides.minuit.port.mc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.resources.ResourceLocation;

/** The game's advancement toast card, 1.21.1: the {@code toast/advancement} sprite. Client only, not API. */
public final class ToastCard {

    private static final ResourceLocation CARD = ResourceLocation.withDefaultNamespace("toast/advancement");
    private static final int CARD_W = 160;
    private static final int CARD_H = 32;
    private static final int EDGE = 4;

    private ToastCard() {
    }

    /**
     * The card {@code w} wide, resource packs included: a stretch sprite repeats or cuts its middle; a nine-slice or
     * tiled one is sized by the game, since the sub-sprite blit squeezes the whole sprite into each span.
     */
    public static void draw(GuiGraphics g, int w) {
        var sprites = Minecraft.getInstance().getGuiSprites();
        if (w == CARD_W || !(sprites.getSpriteScaling(sprites.getSprite(CARD)) instanceof GuiSpriteScaling.Stretch)) {
            g.blitSprite(CARD, 0, 0, w, CARD_H);
            return;
        }
        int x = 0;
        while (x < w - EDGE) {
            int u = x == 0 ? 0 : EDGE;
            int span = Math.min(w - EDGE - x, CARD_W - EDGE - u);
            g.blitSprite(CARD, CARD_W, CARD_H, u, 0, x, 0, span, CARD_H);
            x += span;
        }
        g.blitSprite(CARD, CARD_W, CARD_H, CARD_W - EDGE, 0, w - EDGE, 0, EDGE, CARD_H);
    }
}
