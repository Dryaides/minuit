package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.widget.AttitudeComponent;
import dev.dryaides.minuit.Box;

/** The artificial horizon of a flight or airship HUD, level, climbing, banking; bare over the world and in a light window. */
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
        stage.state("bare, clipped window, conformal, climbing", 140, 150, s -> {
            overWorld(s);
            s.add(new AttitudeComponent(new Box("a", 8, 8, 124, 134)).bare(true).clip(90, 120)
                    .conformal(70, 134).attitude(15, 12));
        });
        stage.state("bare, diving with dashed rungs, no craft mark, no labels", 140, 150, s -> {
            overWorld(s);
            s.add(new AttitudeComponent(new Box("a", 8, 8, 124, 134)).bare(true).clip(90, 120)
                    .conformal(70, 134).craftMark(false).rungLabels(false).attitude(-25, -30));
        });
        BareWindow.state(stage, "bare inside a light window", "Horizon", () ->
                new AttitudeComponent(new Box("a", 6, 6, 100, 100)).bare(true).clip(80, 90).attitude(15, 12));
    }

    /** No panel face: the bare ladder sits on the game frame, as on the HUD. */
    private static void overWorld(Scene s) {
        s.noSurface();
        s.paint((d, t) -> HudFrames.world(d));
    }
}
