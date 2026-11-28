package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.HudAnchor;
import dev.dryaides.minuit.widget.HudCombo;
import dev.dryaides.minuit.widget.HudPart;
import java.util.function.Consumer;

/** The combo readout: a hit popping the total, the stack of last hits half faded, the whole readout fading out. */
public final class HudComboDemo implements Demo {

    private static HudPart[] combo() {
        return new HudPart[] {new HudCombo("demo", "combo", HudAnchor.TOP_RIGHT)};
    }

    private static final Consumer<HudPart[]> HITS = p -> {
        HudCombo c = (HudCombo) p[0];
        for (int i = 0; i < 37; i++) {
            c.hit(4.1F);
        }
        c.hit(4.8F).hit(1.6F).hit(0.8F).hit(4F);
    };

    @Override
    public void states(Stage stage) {
        HudFrames.frame(stage, "hit popping the total", 40, HudComboDemo::combo, HITS);
        HudFrames.frame(stage, "last hits fading", 1100, HudComboDemo::combo, HITS);
        HudFrames.frame(stage, "combo over, fading out", 3250, HudComboDemo::combo, HITS);
    }
}
