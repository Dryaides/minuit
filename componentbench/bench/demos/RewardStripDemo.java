package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.Currency;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.RewardStripComponent;

/** One reward line: coins, items, a text; claimed; too many items for the width. */
public final class RewardStripDemo implements Demo {
    private static final int H = RewardStripComponent.HEIGHT;
    private static final Currency EMERALDS = Currency.of("Emeralds", ItemView.of("minecraft:emerald"));

    private static RewardStripComponent daily(Box box) {
        return new RewardStripComponent(box).amount(EMERALDS, 12)
                .item(ItemView.of("minecraft:golden_apple", 2))
                .item(ItemView.of("minecraft:experience_bottle", 8));
    }

    @Override
    public void states(Stage stage) {
        stage.state("daily reward", 220, 40, s -> s.add(daily(new Box("r", 8, 8, 204, H))));
        stage.state("claimed", 220, 40, s -> s.add(daily(new Box("r", 8, 8, 204, H)).claimed(true)));
        stage.state("text reward", 220, 40, s -> s.add(new RewardStripComponent(new Box("r", 8, 8, 204, H))
                .label("Unlocks").text(ItemView.of("minecraft:elytra"), "The End gateway", Palette.Role.ACCENT)));
        stage.state("more items than room", 160, 40, s -> {
            RewardStripComponent strip = s.add(new RewardStripComponent(new Box("r", 8, 8, 144, H)).amount(EMERALDS, 40));
            for (String id : new String[] {"diamond", "netherite_scrap", "totem_of_undying", "enchanted_golden_apple",
                    "nether_star", "heart_of_the_sea"}) {
                strip.item(ItemView.of("minecraft:" + id));
            }
        });
    }
}
