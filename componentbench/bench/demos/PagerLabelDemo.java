package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.PagerComponent;
import java.util.List;

/** PagerComponent.label: the page's name in place of "n/m", cut with dots when long. */
public final class PagerLabelDemo implements Demo {
    private static final List<String> STEPS = List.of("Gather wood", "Craft a table", "Make a pickaxe", "Mine cobblestone");

    @Override
    public void states(Stage stage) {
        stage.state("step names", 236, 36, s -> {
            int[] page = {1};
            s.add(new PagerComponent(new Box("p", 8, 8, 220, 18), () -> page[0], STEPS::size, i -> page[0] = i)
                    .label(i -> "Step " + (i + 1) + ": " + STEPS.get(i)));
        });
        stage.state("next clicked", 160, 36, s -> {
            int[] page = {1};
            s.add(new PagerComponent(new Box("p", 8, 8, 144, 18), () -> page[0], STEPS::size, i -> page[0] = i)
                    .label(STEPS::get));
            s.click(144, 17);
        });
        stage.state("narrow, cut with dots", 100, 36, s -> {
            int[] page = {2};
            s.add(new PagerComponent(new Box("p", 8, 8, 84, 18), () -> page[0], STEPS::size, i -> page[0] = i)
                    .label(STEPS::get));
        });
    }
}
