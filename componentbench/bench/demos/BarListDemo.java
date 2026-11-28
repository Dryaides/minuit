package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.BarListComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudBar;
import dev.dryaides.minuit.widget.HudPart;
import dev.dryaides.minuit.widget.HudWidget;

/** Thin labelled bars: bare by default over the world and in a light window; THR, FUEL and LOX in the opt-in sunken well, a row under its warn level, 4 px segments. */
public final class BarListDemo implements Demo {
    private static BarListComponent tanks(int w, boolean bare) {
        BarListComponent b = new BarListComponent(new Box("tanks", 10, 8, w, 40))
                .row("THR").row("FUEL", HudBar.Tone.GOOD).row("LOX", HudBar.Tone.PRIMARY)
                .warnBelow(1, 0.15)
                .valueFormat(0, f -> Math.round(f * 100) + "%")
                .valueFormat(1, f -> Math.round(f * 100) + "%")
                .bare(bare);
        b.set(0, 0.72).set(1, 0.64).set(2, 0.4);
        return b;
    }

    @Override
    public void states(Stage stage) {
        stage.state("stacked in the sunken well", 120, 56, s -> s.add(tanks(100, false)));
        stage.state("fuel under its warn level", 120, 56, s -> s.add(tanks(100, false).set(1, 0.1)));
        stage.state("4 px bars in segments", 120, 56, s -> s.add(tanks(100, false).barHeight(4).segments(0, 8).segments(2, 5)));
        stage.state("vertical thrust and hold", 80, 64, s -> s.add(new BarListComponent(new Box("vert", 10, 4, 60, 56))
                .row("THR").row("HOLD", HudBar.Tone.GOOD).vertical(true).barHeight(3)
                .valueFormat(0, f -> Math.round(f * 100) + "%").valueFormat(1, f -> Math.round(f * 100) + "%")
                .set(0, 0.72).set(1, 0.3).bare(false)));
        stage.state("min and max captions", 120, 56, s -> s.add(new BarListComponent(new Box("caps", 10, 4, 100, 48))
                .row("THR").row("HOLD", HudBar.Tone.GOOD).captions(0, "0", "100").captions(1, "-5", "+5")
                .set(0, 0.72).set(1, 0.5).bare(false)));
        HudFrames.frame(stage, "bare over the world", 0, () -> {
            BarListComponent b = tanks(100, true).set(1, 0.1);
            return new HudPart[] {new HudWidget<>("demo", "tanks", HudAnchor.CENTER, b).at(HudAnchor.CENTER, 0, 40)};
        }, null);
        BareWindow.state(stage, "bare inside a light window", "Tanks", () -> tanks(100, true).set(1, 0.1));
    }
}
