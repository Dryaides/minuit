package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.Currency;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.PriceTagComponent;

public final class PriceTagDemo implements Demo {
    private static final Currency EMERALDS = Currency.of("Emeralds", ItemView.of("minecraft:emerald"));

    @Override
    public void states(Stage stage) {
        stage.state("small amount", 140, 56, s -> {
            s.add(new PriceTagComponent(new Box("a", 8, 8, 0, 12), 5).currency(EMERALDS));
            s.add(new PriceTagComponent(new Box("b", 8, 28, 0, 12), 1250).currency(EMERALDS).tint(0xFFE0B040));
        });
        stage.state("5B shrunk into a narrow box", 140, 56, s -> {
            s.add(new PriceTagComponent(new Box("a", 8, 8, 60, 12), 5_000_000_000L).currency(EMERALDS));
            s.add(new PriceTagComponent(new Box("b", 8, 28, 36, 12), 5_000_000_000L).currency(EMERALDS));
        });
        stage.state("right aligned, grouped format", 160, 36, s ->
                s.add(new PriceTagComponent(new Box("a", 8, 8, 144, 12), 1_234_567L).currency(EMERALDS)
                        .alignRight(true).format(Currency::grouped)));
    }
}
