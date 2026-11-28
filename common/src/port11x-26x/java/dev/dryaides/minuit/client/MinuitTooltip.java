package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.Tip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/**
 * A minuit tip as a part of one of the game's tooltips. Each loader's tooltip factory turns it into its
 * {@link MinuitClientTooltip}, measured once per instance.
 */
@Internal
public final class MinuitTooltip implements TooltipComponent {

    private final Tip tip;
    private final Theme theme;
    private final Tip dress;
    private MinuitClientTooltip client;

    MinuitTooltip(Tip tip, Theme theme) {
        this(tip, theme, tip);
    }

    /** As {@link #MinuitTooltip(Tip, Theme)}, the game's box dressed as {@code dress}'s frame (null: left as is). */
    MinuitTooltip(Tip tip, Theme theme, Tip dress) {
        this.tip = tip;
        this.theme = theme;
        this.dress = dress;
    }

    public Tip tip() {
        return this.tip;
    }

    /** The factory the loaders register for this type. */
    public MinuitClientTooltip client() {
        if (this.client == null) {
            this.client = new MinuitClientTooltip(this.tip, this.theme, this.dress);
        }
        return this.client;
    }
}
