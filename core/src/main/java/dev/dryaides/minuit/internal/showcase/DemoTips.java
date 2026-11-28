package dev.dryaides.minuit.internal.showcase;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.ItemTipRules;
import dev.dryaides.minuit.widget.RecipeComponent;
import dev.dryaides.minuit.widget.Tip;

public final class DemoTips {

    private static boolean installed;

    private DemoTips() {
    }

    public static synchronized void install(String planksTag) {
        if (installed) {
            return;
        }
        installed = true;
        ItemTipRules.item("minecraft:golden_sword", item -> Tip.card().title("Ruby edge")
                .line("A demo tip in place of the game's.").build());
        ItemTipRules.tag(planksTag, item -> Tip.of("Craft fuel"), ItemTipRules.Mode.APPEND);
        Tip furnace = Tip.card().component(furnaceRecipe()).build();
        ItemTipRules.item("minecraft:furnace", item -> furnace, ItemTipRules.Mode.APPEND);
    }

    static RecipeComponent furnaceRecipe() {
        ItemView c = ItemView.of("minecraft:cobblestone");
        return new RecipeComponent(new Box("furnace", 0, 0, 0, 0))
                .ingredients(c, c, c, c, null, c, c, c, c)
                .result(ItemView.of("minecraft:furnace"));
    }
}
