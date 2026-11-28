package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.widget.StatusBarComponent;

/** StatusBarComponent in theme ink: icons and a meter at both edges, a centred clock. */
public final class StatusBarDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("full battery", 180, 28, s -> s.add(new StatusBarComponent(new Box("bar", 8, 8, 164, 12))
                .left(StatusBarComponent.icon(Icon.SIGNAL), StatusBarComponent.text("LTE"))
                .center("14:00")
                .right(StatusBarComponent.icon(Icon.TERMINAL), StatusBarComponent.meter(() -> 1.0))));
        stage.state("low battery with a waypoint", 180, 28, s -> s.add(new StatusBarComponent(new Box("bar", 8, 8, 164, 12))
                .left(StatusBarComponent.icon(Icon.PIN), StatusBarComponent.text("-45 64"))
                .center(() -> "23:59")
                .right(StatusBarComponent.text("15%"), StatusBarComponent.meter(() -> 0.15))));
    }
}
