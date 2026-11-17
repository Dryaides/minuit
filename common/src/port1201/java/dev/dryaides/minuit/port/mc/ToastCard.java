package dev.dryaides.minuit.port.mc;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;

/** The game's advancement toast card, 1.20.1: the top 160 by 32 of {@code toasts.png}. Client only, not API. */
public final class ToastCard {

    private static final int CARD_W = 160;
    private static final int CARD_H = 32;
    private static final int EDGE = 4;

    private ToastCard() {
    }

    /** The card {@code w} wide, resource packs included: a wider or narrower card repeats or cuts its middle. */
    public static void draw(GuiGraphics g, int w) {
        int x = 0;
        while (x < w - EDGE) {
            int u = x == 0 ? 0 : EDGE;
            int span = Math.min(w - EDGE - x, CARD_W - EDGE - u);
            g.blit(Toast.TEXTURE, x, 0, u, 0, span, CARD_H);
            x += span;
        }
        g.blit(Toast.TEXTURE, w - EDGE, 0, CARD_W - EDGE, 0, EDGE, CARD_H);
    }
}
