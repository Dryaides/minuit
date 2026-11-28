package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudPart;
import dev.dryaides.minuit.widget.HudWidget;
import dev.dryaides.minuit.widget.Mark;
import dev.dryaides.minuit.widget.RadarComponent;

/** The radar: blips by bearing and range, a heading that turns the rose, a needle, the smallest face, bare on the HUD. */
public final class RadarDemo implements Demo {
    private static RadarComponent mobs(Box box, double heading) {
        RadarComponent r = new RadarComponent(box).heading(heading);
        r.blip(0, 90, 0.5, Mark.LINE, 0);
        r.blip(1, 20, 0.8, Mark.LINE, 0);
        r.blip(2, 200, 0.3, Mark.BUG, 0);
        r.blip(3, 300, 3, Mark.LINE, 0);
        return r;
    }

    @Override
    public void states(Stage stage) {
        stage.state("heading 0", 80, 80, s -> s.add(mobs(new Box("r", 8, 8, 64, 64), 0)));
        stage.state("heading 180, same blips", 80, 80, s -> s.add(mobs(new Box("r", 8, 8, 64, 64), 180)));
        stage.state("treasure compass, needle, no rings", 80, 80, s -> s.add(
                new RadarComponent(new Box("r", 8, 8, 64, 64)).heading(35).needle(110).rings(0)));
        stage.state("smallest face, 32 by 32", 48, 48, s -> s.add(mobs(new Box("r", 8, 8, 32, 32), 0)));
        stage.state("fine ticks, three rings", 96, 96, s -> s.add(
                new RadarComponent(new Box("r", 8, 8, 80, 80)).ticks(10).labelEvery(9).rings(3).heading(300)
                        .blip(0, 45, 0.6, Mark.BUG, 0)));
        HudFrames.frame(stage, "bare over the world", 0, () -> {
            RadarComponent r = mobs(new Box("radar", 0, 0, 64, 64), 40).bare(true);
            return new HudPart[] {new HudWidget<>("demo", "radar", HudAnchor.CENTER, r).at(HudAnchor.CENTER, 90, 40)};
        }, null);
        BareWindow.state(stage, "bare inside a light window", "Radar", () -> mobs(new Box("radar", 0, 0, 64, 64), 40).bare(true));
    }
}
