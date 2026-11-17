package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.Tip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/**
 * A minuit tip as a part of one of the game's tooltips. Each loader's tooltip factory turns it into its
 * {@link MinuitClientTooltip}, measured once per instance.
 */
@Internal
public final class MinuitTooltip implements TooltipComponent {

    private final Tip tip;
    private final Theme theme;
    private MinuitClientTooltip client;

    MinuitTooltip(Tip tip, Theme theme) {
        this.tip = tip;
        this.theme = theme;
    }

    public Tip tip() {
        return this.tip;
    }

    /** The factory the loaders register for this type. */
    public MinuitClientTooltip client() {
        if (this.client == null) {
            this.client = new MinuitClientTooltip(this.tip, this.theme);
        }
        return this.client;
    }
}
