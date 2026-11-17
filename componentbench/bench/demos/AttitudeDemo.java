package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.AttitudeComponent;
import dev.dryaides.minuit.Box;

/** The artificial horizon of a flight or airship HUD, level, climbing, banking. */
public final class AttitudeDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("level flight", 80, 80, s -> s.add(new AttitudeComponent(new Box("a", 8, 8, 64, 64))));
        stage.state("climbing, right wing down", 80, 80, s ->
                s.add(new AttitudeComponent(new Box("a", 8, 8, 64, 64)).attitude(12, 20)));
        stage.state("diving, hard left bank", 80, 80, s ->
                s.add(new AttitudeComponent(new Box("a", 8, 8, 64, 64)).attitude(-18, -45)));
        stage.state("wide range, Nether colours", 120, 80, s ->
                s.add(new AttitudeComponent(new Box("a", 8, 8, 104, 64)).pitchRange(60).attitude(25, 10)
                        .colors(0xFF6B1F1F, 0xFF3A2418)));
    }
}
