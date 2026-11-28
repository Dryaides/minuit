package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.ItemView;

/** The same 300 cells as a SlotGridComponent with 100 items, for `python build.py perf --demo SlotDenseRef`. */
public final class SlotDenseRefDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("dense 20x15, slot grid reference", 376, 286, s -> {
            dev.dryaides.minuit.widget.SlotGridComponent g = new dev.dryaides.minuit.widget.SlotGridComponent(new Box("g", 8, 8, 360, 270), 15, 20);
            String[] ids = {"minecraft:netherite_sword", "minecraft:bow", "minecraft:diamond_chestplate", "minecraft:iron_axe"};
            for (int i = 0; i < 300; i += 3) {
                g.item(i, ItemView.of(ids[(i / 3) % ids.length]), 1);
            }
            s.add(g);
        });
    }
}
