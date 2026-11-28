package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.TierLadderComponent;
import java.util.List;

public final class TierLadderDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("done, current, next, locked", 240, 56, s ->
                s.add(new TierLadderComponent(new Box("t", 8, 8, 224, 40), 4).current(1)
                        .labels(List.of("Wood", "Stone", "Iron", "Diamond"))));
        stage.state("with icons", 240, 56, s ->
                s.add(new TierLadderComponent(new Box("t", 8, 8, 224, 40), 4).current(2)
                        .labels(List.of("Wood", "Stone", "Iron", "Diamond"))
                        .icons(List.of(ItemView.of("minecraft:oak_log"), ItemView.of("minecraft:cobblestone"),
                                ItemView.of("minecraft:iron_ingot"), ItemView.of("minecraft:diamond")))));
        stage.state("all done and long labels", 240, 56, s ->
                s.add(new TierLadderComponent(new Box("t", 8, 8, 224, 40), 4).current(4)
                        .labels(List.of("Apprentice", "Journeyman", "Expert", "Grandmaster"))));
        stage.state("seven steps, narrow", 160, 56, s ->
                s.add(new TierLadderComponent(new Box("t", 8, 8, 144, 40), 7).current(0)));
    }
}
