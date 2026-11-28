package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ChecklistComponent;
import dev.dryaides.minuit.InputKey;
import java.util.List;

/** Quest goals: done, counted, failed, a hint under the current one, keyboard moves. */
public final class ChecklistDemo implements Demo {
    private static ChecklistComponent quest(Box box) {
        ChecklistComponent goals = new ChecklistComponent(box,
                List.of("Talk to the smith", "Mine iron ore", "Smelt 12 iron ingots", "Forge an iron sword"));
        goals.state(0, ChecklistComponent.State.DONE);
        goals.progress(1, 5, 12).hint(1, "Look below y 64, near caves");
        goals.progress(2, 0, 12);
        return goals;
    }

    @Override
    public void states(Stage stage) {
        stage.state("quest under way", 220, 72, s -> s.add(quest(new Box("goals", 8, 8, 204, 0))));
        stage.state("goal reached by count", 220, 72, s -> {
            ChecklistComponent goals = s.add(quest(new Box("goals", 8, 8, 204, 0)));
            goals.progress(1, 12, 12);
        });
        stage.state("failed and disabled rows", 220, 72, s -> {
            ChecklistComponent goals = s.add(new ChecklistComponent(new Box("goals", 8, 8, 204, 0),
                    List.of("Escort the villager", "Keep the villager alive", "Reach the village before night")));
            goals.state(1, ChecklistComponent.State.FAILED);
            goals.disabled(2, true, "Needs the escort first");
        });
        stage.state("keyboard moves the cursor", 220, 72, s -> {
            ChecklistComponent goals = s.add(quest(new Box("goals", 8, 8, 204, 0)).onClick(i -> { }));
            s.focus(goals);
            s.key(InputKey.DOWN);
            s.key(InputKey.DOWN);
        });
    }
}
