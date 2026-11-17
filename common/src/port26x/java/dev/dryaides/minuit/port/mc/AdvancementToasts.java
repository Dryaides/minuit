package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.ToastSpec;
import dev.dryaides.minuit.client.MinuitItems;
import dev.dryaides.minuit.internal.GameToasts;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The game's toasts as minuit draws them ({@link GameToasts}). Client only, not API. */
public final class AdvancementToasts {

    private static final Logger LOG = LoggerFactory.getLogger("minuit");
    private static final Identifier CARD = Identifier.withDefaultNamespace("toast/advancement");
    private static final int CARD_W = 160;
    private static final int CARD_H = 32;
    private static final int EDGE = 4;

    private AdvancementToasts() {
    }

    /** An advancement toast as a spec, built once per toast; the log line is what a scripted proof reads. */
    public static ToastSpec spec(Component frameName, Component title, GameToasts.Kind kind, ItemStack icon) {
        ToastSpec spec = GameToasts.advancement(frameName.getString(), title.getString(),
                icon.isEmpty() ? null : MinuitItems.view(icon));
        LOG.info("minuit: themed advancement toast, {}: {}", kind.name().toLowerCase(java.util.Locale.ROOT),
                spec.body());
        return spec;
    }

    /**
     * The game's advancement card, resource packs included, {@code w} wide: the sprite stretches, so a card wider or
     * narrower than 160 repeats or cuts its middle and keeps both edges.
     */
    public static void card(GuiGraphicsExtractor g, int w) {
        if (w == CARD_W) {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, CARD, 0, 0, CARD_W, CARD_H);
            return;
        }
        int x = 0;
        while (x < w - EDGE) {
            int u = x == 0 ? 0 : EDGE;
            int span = Math.min(w - EDGE - x, CARD_W - EDGE - u);
            g.blitSprite(RenderPipelines.GUI_TEXTURED, CARD, CARD_W, CARD_H, u, 0, x, 0, span, CARD_H);
            x += span;
        }
        g.blitSprite(RenderPipelines.GUI_TEXTURED, CARD, CARD_W, CARD_H, CARD_W - EDGE, 0, w - EDGE, 0, EDGE, CARD_H);
    }
}
