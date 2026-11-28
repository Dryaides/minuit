package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.SlotGridComponent;

/** SlotGridComponent.emptyText: what an empty grid says instead of rows of blank slots. */
public final class SlotGridEmptyDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("no upgrades yet", 180, 52, s ->
                s.add(new SlotGridComponent(new Box("g", 8, 8, 162, 36), 2, 9).onClick((i, b) -> { }).emptyText("No upgrades yet")));
        stage.state("one row, long text", 120, 34, s ->
                s.add(new SlotGridComponent(new Box("g", 8, 8, 108, 18), 1, 6).onClick((i, b) -> { }).emptyText("Drop items to sell")));
    }
}
