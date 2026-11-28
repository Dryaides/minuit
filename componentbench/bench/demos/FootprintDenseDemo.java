package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.FootprintGridComponent;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.footprint.FootprintRules;
import dev.dryaides.minuit.footprint.Size;
import java.util.Map;

/** 300 cells with about 35 pieces, for `python build.py perf --demo FootprintDense`. */
public final class FootprintDenseDemo implements Demo {
    private static final Map<String, Size> SIZES = Map.of("minecraft:netherite_sword", new Size(2, 3),
            "minecraft:diamond_chestplate", new Size(2, 2), "minecraft:bow", new Size(3, 2), "minecraft:iron_axe", new Size(1, 2));

    @Override
    public void states(Stage stage) {
        stage.state("dense 20x15, pieces", 376, 286, s -> {
            FootprintGridComponent g = new FootprintGridComponent(new Box("g", 8, 8, 360, 270), 20, 15)
                    .rules(new FootprintRules<ItemView>() {
                        @Override public Size size(ItemView i) { return SIZES.getOrDefault(i.id(), Size.ONE); }
                    });
            String[] ids = {"minecraft:netherite_sword", "minecraft:bow", "minecraft:diamond_chestplate", "minecraft:iron_axe"};
            int n = 0;
            for (int r = 0; r + 3 <= 15; r += 3) {
                for (int c = 0; c + 3 <= 20; c += 3) {
                    g.place(ItemView.of(ids[n++ % ids.length]), c, r, false);
                }
            }
            s.add(g);
        });
    }
}
