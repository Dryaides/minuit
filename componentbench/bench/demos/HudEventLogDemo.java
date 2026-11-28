package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudEventLog;
import dev.dryaides.minuit.widget.HudEventLog.Tone;
import dev.dryaides.minuit.widget.HudPart;
import dev.dryaides.minuit.draw.ItemView;
import java.util.function.Consumer;

/** The event feed: loot and a level up stacked, gold merged into one line, a new line pushing in, the old ones fading. */
public final class HudEventLogDemo implements Demo {

    private static HudPart[] log() {
        return new HudPart[] {new HudEventLog("demo", "events", HudAnchor.BOTTOM_RIGHT)};
    }

    private static final Consumer<HudPart[]> EVENTS = p -> {
        HudEventLog l = (HudEventLog) p[0];
        l.post("shard", Tone.ACCENT, ItemView.of("minecraft:amethyst_shard"), 2, "Dread Shard");
        l.post("xp", Tone.GOOD, ItemView.of("minecraft:experience_bottle"), 15, "Exp");
        l.post("level", Tone.ACCENT, null, 0, "Level up! Axe reached level 3");
        l.post("gold", Tone.GOOD, ItemView.of("minecraft:gold_nugget"), 3, "Gold");
        l.post("gold", Tone.GOOD, ItemView.of("minecraft:gold_nugget"), 5, "Gold");
        l.post("hunger", Tone.BAD, ItemView.of("minecraft:rotten_flesh"), -1, "Food");
    };

    @Override
    public void states(Stage stage) {
        HudFrames.frame(stage, "new line pushing in", 60, HudEventLogDemo::log, EVENTS);
        HudFrames.frame(stage, "lines held, gold merged", 1000, HudEventLogDemo::log, EVENTS);
        HudFrames.frame(stage, "lines fading out", 4250, HudEventLogDemo::log, EVENTS);
    }
}
