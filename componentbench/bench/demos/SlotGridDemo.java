package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.SlotGridComponent;

public final class SlotGridDemo implements Demo {
    private static final String[] IDS = {"minecraft:diamond", "minecraft:iron_ingot", "minecraft:apple",
            "minecraft:oak_log", "minecraft:arrow", "minecraft:emerald", "minecraft:stick"};

    @Override
    public void states(Stage stage) {
        stage.state("paged, page 1 of 7", 190, 90, s -> {
            SlotGridComponent grid = new SlotGridComponent(new Box("g", 8, 8, 162, 36), 2, 9).paged(120);
            fill(grid, 120);
            s.add(grid);
            s.add(grid.pager(new Box("p", 55, 62, 80, 18)));
        });
        stage.state("last page is short", 190, 90, s -> {
            SlotGridComponent grid = new SlotGridComponent(new Box("g", 8, 8, 162, 36), 2, 9).paged(40);
            fill(grid, 40);
            grid.page(2);
            s.add(grid);
            s.add(grid.pager(new Box("p", 55, 62, 80, 18)));
        });
        stage.state("one page hides the pager", 190, 90, s -> {
            SlotGridComponent grid = new SlotGridComponent(new Box("g", 8, 8, 162, 36), 2, 9).paged(10);
            s.add(grid);
            s.add(grid.pager(new Box("p", 55, 62, 80, 18)));
        });
    }

    private static void fill(SlotGridComponent grid, int total) {
        for (int i = 0; i < total; i++) {
            grid.item(i, ItemView.of(IDS[i % IDS.length]), 1 + i);
        }
    }
}
