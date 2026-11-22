package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.CentredBarComponent;
import dev.dryaides.minuit.HudAnchor;
import dev.dryaides.minuit.HudPart;
import dev.dryaides.minuit.HudWidget;

/** The bar with zero in the middle: climbing, sinking past the safe limit, on its side, and on the HUD. */
public final class CentredBarDemo implements Demo {
    private static CentredBarComponent vs(double v) {
        CentredBarComponent b = new CentredBarComponent(new Box("vs", 20, 5, 9, 70), 40).curve(Math::sqrt).warnBelow(-12).marker(-12);
        b.setValue(v);
        return b;
    }

    @Override
    public void states(Stage stage) {
        stage.state("climbing", 50, 80, s -> s.add(vs(6)));
        stage.state("sinking, safe", 50, 80, s -> s.add(vs(-5)));
        stage.state("sinking past the limit", 50, 80, s -> s.add(vs(-20)));
        stage.state("on its side, balance", 120, 30, s -> {
            CentredBarComponent b = s.add(new CentredBarComponent(new Box("b", 10, 10, 100, 9), 10));
            b.setValue(-3.5);
        });
        HudFrames.frame(stage, "on the HUD", 0, () -> new HudPart[] {
                new HudWidget<>("demo", "vs", HudAnchor.CENTER, vs(-8)).at(HudAnchor.CENTER, 50, 0)}, null);
    }
}
