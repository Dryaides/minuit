package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.TabsComponent;
import java.util.List;

/** TabsComponent.hidden: a tab taken out of the strip while it does not apply, its index kept. */
public final class TabsHiddenDemo implements Demo {
    private static final List<String> TABS = List.of("Inventory", "Skills", "Party", "Map");

    @Override
    public void states(Stage stage) {
        stage.state("all four shown", 240, 40, s ->
                s.add(new TabsComponent(new Box("t", 8, 8, 224, 20), TABS, 0, i -> { })));
        stage.state("Party hidden when alone", 240, 40, s ->
                s.add(new TabsComponent(new Box("t", 8, 8, 224, 20), TABS, 0, i -> { }).hidden(2, true)));
        stage.state("hiding the shown tab hands over", 240, 40, s ->
                s.add(new TabsComponent(new Box("t", 8, 8, 224, 20), TABS, 2, i -> { })).hidden(2, true));
        stage.state("indexes kept: Map is still 3", 240, 56, s -> {
            int[] picked = {1};
            s.add(new TabsComponent(new Box("t", 8, 8, 224, 20), TABS, 1, i -> picked[0] = i).hidden(2, true));
            s.caption(() -> "Selected index " + picked[0]);
            s.click(190, 18);
        });
    }
}
