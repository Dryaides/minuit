package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudPart;
import dev.dryaides.minuit.widget.HudWidget;
import dev.dryaides.minuit.widget.Mark;
import dev.dryaides.minuit.widget.SurfaceSide;
import dev.dryaides.minuit.widget.TapeComponent;

/** The tape: an altimeter between ticks, a speed tape with a limit, the readout box, mirrored sides, depth, a heading strip, bare on the HUD and in a light window. */
public final class TapeDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("altitude between ticks", 60, 100, s -> {
            TapeComponent t = s.add(new TapeComponent(new Box("alt", 10, 5, 40, 90), 100, 10).unit(" m"));
            t.setValue(47);
        });
        stage.state("speed with a limit", 60, 100, s -> {
            TapeComponent t = s.add(new TapeComponent(new Box("spd", 10, 5, 40, 90), 40, 2).labelEvery(5).mark(0, 30, Mark.LINE));
            t.setValue(27.5);
        });
        stage.state("below zero", 60, 100, s -> {
            TapeComponent t = s.add(new TapeComponent(new Box("alt", 10, 5, 40, 90), 100, 10).mark(0, 0, Mark.LINE));
            t.setValue(-13);
        });
        stage.state("box readout, minor ticks, bug and limit", 60, 100, s -> {
            TapeComponent t = s.add(new TapeComponent(new Box("spd", 10, 5, 40, 90), 80, 10)
                    .minorEvery(2).readout(TapeComponent.Readout.BOX).unit("m/s").unitBelow(true));
            t.mark(0, 55, Mark.BUG);
            t.mark(1, 72, Mark.LINE);
            t.setValue(48);
        });
        stage.state("left speed, right altitude, mirrored", 120, 100, s -> {
            TapeComponent spd = s.add(new TapeComponent(new Box("spd", 6, 5, 40, 90), 80, 10)
                    .scaleSide(SurfaceSide.LEFT).minorEvery(2).readout(TapeComponent.Readout.BOX));
            spd.mark(0, 55, Mark.BUG);
            spd.setValue(48);
            TapeComponent alt = s.add(new TapeComponent(new Box("alt", 74, 5, 40, 90), 200, 20)
                    .minorEvery(2).readout(TapeComponent.Readout.BOX).readoutScale(2));
            alt.setValue(118);
        });
        stage.state("depth, inverted", 60, 100, s -> {
            TapeComponent t = s.add(new TapeComponent(new Box("dep", 10, 5, 40, 90), 40, 5).inverted(true).unit(" m"));
            t.mark(0, 30, Mark.LINE);
            t.setValue(18);
        });
        stage.state("heading strip", 180, 40, s -> {
            TapeComponent t = s.add(new TapeComponent(new Box("hdg", 10, 8, 160, 24), 90, 5)
                    .wrap(360).labelEvery(6).readout(TapeComponent.Readout.BOX).scaleSide(SurfaceSide.BOTTOM));
            t.mark(0, 10, Mark.BUG);
            t.setValue(352);
        });
        HudFrames.frame(stage, "on the HUD", 0, () -> {
            TapeComponent alt = new TapeComponent(new Box("alt", 0, 0, 36, 70), 200, 20).unit(" m").mark(0, 64, Mark.LINE);
            alt.setValue(118);
            TapeComponent spd = new TapeComponent(new Box("spd", 0, 0, 30, 70), 40, 5);
            spd.setValue(22);
            return new HudPart[] {
                    new HudWidget<>("demo", "alt", HudAnchor.CENTER, alt).at(HudAnchor.CENTER, 60, 0),
                    new HudWidget<>("demo", "spd", HudAnchor.CENTER, spd).at(HudAnchor.CENTER, -60, 0)};
        }, null);
        HudFrames.frame(stage, "bare over the world", 0, () -> {
            TapeComponent spd = new TapeComponent(new Box("spd", 0, 0, 34, 90), 80, 10)
                    .minorEvery(2).scaleSide(SurfaceSide.LEFT).readout(TapeComponent.Readout.BOX)
                    .unit("m/s").unitBelow(true).bare(true);
            spd.mark(0, 55, Mark.BUG);
            spd.mark(1, 72, Mark.LINE);
            spd.setValue(48);
            TapeComponent hdg = new TapeComponent(new Box("hdg", 0, 0, 160, 18), 90, 5)
                    .wrap(360).labelEvery(6).bare(true).scaleSide(SurfaceSide.BOTTOM);
            hdg.setValue(352);
            return new HudPart[] {
                    new HudWidget<>("demo", "spd", HudAnchor.CENTER, spd).at(HudAnchor.CENTER, -60, 0),
                    new HudWidget<>("demo", "hdg", HudAnchor.CENTER, hdg).at(HudAnchor.CENTER, 0, -60)};
        }, null);
        BareWindow.state(stage, "bare inside a light window", "Speed", () -> {
            TapeComponent spd = new TapeComponent(new Box("spd", 6, 6, 34, 90), 80, 10)
                    .minorEvery(2).scaleSide(SurfaceSide.LEFT).readout(TapeComponent.Readout.BOX)
                    .unit("m/s").unitBelow(true).bare(true);
            spd.mark(0, 55, Mark.BUG);
            spd.mark(1, 72, Mark.LINE);
            spd.setValue(48);
            return spd;
        });
    }
}
