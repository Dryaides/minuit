package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudCountdown;
import dev.dryaides.minuit.widget.HudPart;

/** The countdown's text-only mode: a steady line while the round waits, then the time again. */
public final class HudCountdownTextDemo implements Demo {
    @Override
    public void states(Stage stage) {
        HudFrames.frame(stage, "waiting for players", 100, () -> new HudPart[] {
                new HudCountdown("demo", "c", HudAnchor.TOP_CENTER).label("Next round").remaining(-1)
                        .text("Waiting for players")}, null);
        HudFrames.frame(stage, "text cleared, time back", 100, () -> new HudPart[] {
                new HudCountdown("demo", "c", HudAnchor.TOP_CENTER).label("Next round").remaining(30000)
                        .text("Waiting for players").text(null)}, null);
    }
}
