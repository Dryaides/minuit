package dev.dryaides.minuit.internal.showcase;

import dev.dryaides.minuit.ItemTipRules;
import dev.dryaides.minuit.Tip;

/**
 * The item tip rules the demo screen declares the first time it opens, so a player who never opens the demo keeps
 * the game's tooltips. Not API.
 */
public final class DemoTips {

    private static boolean installed;

    private DemoTips() {
    }

    /** {@code planksTag}: the planks tag as this game names it ({@code minecraft:planks}, or 1.12.2's ore name). */
    public static synchronized void install(String planksTag) {
        if (installed) {
            return;
        }
        installed = true;
        ItemTipRules.item("minecraft:golden_sword", item -> Tip.card().title("Ruby edge")
                .line("A demo tip in place of the game's.").build());
        ItemTipRules.tag(planksTag, item -> Tip.of("Craft fuel"), ItemTipRules.Mode.APPEND);
    }
}
