package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.widget.ToastSpec;
import dev.dryaides.minuit.client.MinuitItems;
import dev.dryaides.minuit.internal.GameToasts;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The game's toasts as minuit draws them ({@link GameToasts}). */
public final class AdvancementToasts {

    private static final Logger LOG = LogManager.getLogger("minuit");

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
}
