package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Themes;
import dev.dryaides.minuit.Tip;
import dev.dryaides.minuit.internal.ContainerTab;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/**
 * Minuit tips on the game's own tooltip paths, for a mod that draws a vanilla tooltip (an item's
 * {@code getTooltipImage}, a slot of a vanilla container screen). Keep the calls in one class of the mod that only
 * loads when the loader lists {@code minuit}, with signatures in vanilla types only.
 */
@Incubating
public final class MinuitTips {

    private static MinuitTooltip last;
    private static boolean lastThemed;
    private static int lastGeneration = -1;

    private MinuitTips() {
    }

    /**
     * {@code tip} as a part of the game's tooltip, in the box's inks: the player's theme when they theme the game's
     * tooltips, the game's colours otherwise. Item parts of {@code tip} are left out; pass the item's own lines
     * beside it. The same tip asked again returns the same part, laid out once.
     */
    public static TooltipComponent component(Tip tip) {
        MinuitTooltip known = last;
        if (known != null && known.tip().equals(tip) && lastGeneration == Themes.generation()
                && lastThemed == themed()) {
            return known;
        }
        lastThemed = themed();
        lastGeneration = Themes.generation();
        last = new MinuitTooltip(tip, lastThemed ? Themes.byId(ContainerTab.THEME_ID) : null);
        return last;
    }

    /** True when the player chose to draw the game's tooltips in their theme. */
    public static boolean themed() {
        return MinuitClient.themedItemTips();
    }
}
