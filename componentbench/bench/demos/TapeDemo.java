package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.HudAnchor;
import dev.dryaides.minuit.HudPart;
import dev.dryaides.minuit.HudWidget;
import dev.dryaides.minuit.TapeComponent;

/** The vertical tape: an altimeter between ticks, a speed tape with a limit, and both on the HUD. */
public final class TapeDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("altitude between ticks", 60, 100, s -> {
            TapeComponent t = s.add(new TapeComponent(new Box("alt", 10, 5, 40, 90), 100, 10).unit(" m"));
            t.setValue(47);
        });
        stage.state("speed with a limit", 60, 100, s -> {
            TapeComponent t = s.add(new TapeComponent(new Box("spd", 10, 5, 40, 90), 40, 2).labelEvery(5).marker(30));
            t.setValue(27.5);
        });
        stage.state("below zero", 60, 100, s -> {
            TapeComponent t = s.add(new TapeComponent(new Box("alt", 10, 5, 40, 90), 100, 10).marker(0));
            t.setValue(-13);
        });
        HudFrames.frame(stage, "on the HUD", 0, () -> {
            TapeComponent alt = new TapeComponent(new Box("alt", 0, 0, 36, 70), 200, 20).unit(" m").marker(64);
            alt.setValue(118);
            TapeComponent spd = new TapeComponent(new Box("spd", 0, 0, 30, 70), 40, 5);
            spd.setValue(22);
            return new HudPart[] {
                    new HudWidget<>("demo", "alt", HudAnchor.CENTER, alt).at(HudAnchor.CENTER, 60, 0),
                    new HudWidget<>("demo", "spd", HudAnchor.CENTER, spd).at(HudAnchor.CENTER, -60, 0)};
        }, null);
    }
}
