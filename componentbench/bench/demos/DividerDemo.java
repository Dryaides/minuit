package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.DividerComponent;

public final class DividerDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("plain and dashed", 200, 40, s -> {
            s.add(new DividerComponent(new Box("a", 8, 8, 184, 6)));
            s.add(new DividerComponent(new Box("b", 8, 24, 184, 6)).dashed(true));
        });
        stage.state("labelled", 200, 60, s -> {
            s.add(new DividerComponent(new Box("a", 8, 8, 184, 12), "or"));
            s.add(new DividerComponent(new Box("b", 8, 28, 184, 12), "Advanced settings").dashed(true));
        });
        stage.state("label wider than the box", 120, 30, s ->
                s.add(new DividerComponent(new Box("a", 8, 8, 104, 12), "A very long divider label that cannot fit")));
    }
}
