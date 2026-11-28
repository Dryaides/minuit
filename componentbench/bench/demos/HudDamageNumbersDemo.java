package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.HudDamageNumbers;
import dev.dryaides.minuit.widget.HudPart;
import java.util.function.Consumer;

/** Damage numbers over a mob's spot: a crit with a small hit just landed, then the same hits risen and fading. */
public final class HudDamageNumbersDemo implements Demo {

    private static HudPart[] numbers() {
        return new HudPart[] {new HudDamageNumbers("demo", "hits")};
    }

    private static final Consumer<HudPart[]> HITS = p -> ((HudDamageNumbers) p[0])
            .hit(160, 70, 162F, true).hit(166, 92, 0.81F, false).hit(240, 110, 7F, false).hit(80, 120, "Immune", false);

    /** A mob 6 blocks ahead, a little left of the view's centre, hit twice; a hit behind the player is not drawn. */
    private static final Consumer<HudPart[]> WORLD = p -> ((HudDamageNumbers) p[0])
            .hit(1.0, 65.5, 6.0, 12F, true).hit(1.3, 65.0, 6.0, 3.5F, false).hit(0.0, 65.0, -4.0, 99F, false);

    @Override
    public void states(Stage stage) {
        HudFrames.frame(stage, "crit popping", 40, HudDamageNumbersDemo::numbers, HITS);
        HudFrames.frame(stage, "just landed", 150, HudDamageNumbersDemo::numbers, HITS);
        HudFrames.frame(stage, "risen and fading", 700, HudDamageNumbersDemo::numbers, HITS);
        HudFrames.frame(stage, "on a mob in the world", 150, HudDamageNumbersDemo::numbers, WORLD,
                hud -> hud.camera.set(0, 65, 0, 0F, 0F, 70F));
    }
}
