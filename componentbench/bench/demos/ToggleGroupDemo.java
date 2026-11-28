package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.widget.ToggleGroupComponent;
import dev.dryaides.minuit.widget.ToggleGroupComponent.Mode;
import java.util.List;
import java.util.Set;

public final class ToggleGroupDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("icons and tints, multiple", 220, 36, s -> {
            ToggleGroupComponent g = s.add(new ToggleGroupComponent(new Box("g", 8, 8, 204, 20),
                    List.of("Good", "Warn", "Bad"), Mode.MULTIPLE, Set.of(0, 2), on -> { }));
            g.icon(0, Icon.CHECK).icon(1, Icon.WARN).icon(2, Icon.CLOSE);
            g.tint(0, 0xFF3FA34D).tint(1, 0xFFD9A441).tint(2, 0xFFC0443C);
        });
        stage.state("single with a disabled item", 220, 36, s -> {
            ToggleGroupComponent g = s.add(new ToggleGroupComponent(new Box("g", 8, 8, 204, 20),
                    List.of("Day", "Night", "Storm"), Mode.SINGLE, Set.of(1), on -> { }));
            g.icon(0, Icon.CHECK).tint(1, 0xFF5B6EE1).disabled(2, true, "Needs a thunder rod");
        });
        stage.state("two narrow segments", 100, 36, s ->
                s.add(new ToggleGroupComponent(new Box("g", 8, 8, 84, 20),
                        List.of("Normal", "Mini"), Mode.SINGLE, Set.of(0), on -> { })));
        stage.state("nothing on", 220, 36, s ->
                s.add(new ToggleGroupComponent(new Box("g", 8, 8, 204, 20),
                        List.of("Left", "Centre", "Right"), Mode.SINGLE, Set.of(), on -> { })));
    }
}
