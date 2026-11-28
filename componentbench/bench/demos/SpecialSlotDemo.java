package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.SpecialSlot;

public final class SpecialSlotDemo implements Demo {
    @Override
    public void states(Stage stage) {
        ItemView sword = ItemView.of("minecraft:iron_sword");
        ItemView diamond = ItemView.of("minecraft:diamond");
        stage.state("ghost item, empty and filled", 120, 36, s -> {
            s.add(new SpecialSlot(new Box("a", 8, 8, 18, 18)).ghostItem(sword));
            s.add(new SpecialSlot(new Box("b", 40, 8, 18, 18)).ghostItem(sword).item(diamond));
            s.add(new SpecialSlot(new Box("c", 72, 8, 18, 18)));
        });
        stage.state("carried stack fits, does not fit, disabled", 120, 36, s -> {
            s.add(new SpecialSlot(new Box("a", 8, 8, 18, 18)).ghostItem(sword)
                    .carried(() -> sword).accepts(v -> v.id().contains("sword")));
            s.add(new SpecialSlot(new Box("b", 40, 8, 18, 18)).ghostItem(sword)
                    .carried(() -> diamond).accepts(v -> v.id().contains("sword")));
            SpecialSlot off = s.add(new SpecialSlot(new Box("c", 72, 8, 18, 18)).ghostItem(sword)
                    .carried(() -> diamond).accepts(v -> true));
            off.active(false);
        });
    }
}
