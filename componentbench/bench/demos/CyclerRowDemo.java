package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.CyclerRowComponent;
import dev.dryaides.minuit.widget.CyclerRowComponent.Option;
import java.util.List;

public final class CyclerRowDemo implements Demo {
    private static final List<Option> OPTIONS = List.of(
            new Option("Fast", "Skips the animation"),
            new Option("Fancy", "Full particles and sky effects"),
            new Option("Fabulous!", "Looks best, costs the most frame time on slow machines"));

    @Override
    public void states(Stage stage) {
        stage.state("middle option", 240, 40, s ->
                s.add(new CyclerRowComponent(new Box("c", 8, 8, 224, 24), OPTIONS, 1, i -> { })));
        stage.state("at the end, no wrap", 240, 40, s -> {
            CyclerRowComponent row = s.add(new CyclerRowComponent(new Box("c", 8, 8, 224, 24), OPTIONS, 2, i -> { }));
            row.wrap(false);
        });
        stage.state("at the start, no wrap", 240, 40, s -> {
            CyclerRowComponent row = s.add(new CyclerRowComponent(new Box("c", 8, 8, 224, 24), OPTIONS, 0, i -> { }));
            row.wrap(false);
        });
        stage.state("narrow box, long description", 130, 40, s ->
                s.add(new CyclerRowComponent(new Box("c", 8, 8, 114, 24), OPTIONS, 2, i -> { })));
        stage.state("disabled", 240, 40, s -> {
            CyclerRowComponent row = s.add(new CyclerRowComponent(new Box("c", 8, 8, 224, 24), OPTIONS, 1, i -> { }));
            row.active(false);
        });
    }
}
