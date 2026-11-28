package bench.demos;

import bench.api.Stage;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.HudLayer;
import dev.dryaides.minuit.widget.HudPart;
import dev.dryaides.minuit.widget.VanillaHud;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** HUD parts over a plain game frame, as HudPartsDemo draws them. Not a demo. */
final class HudFrames {
    static final int W = 320;
    static final int H = 180;

    private HudFrames() {
    }

    /** One state: the parts on the HUD layer, {@code after} run on them once added, the picture taken {@code settleMs} later. */
    static void frame(Stage stage, String name, int settleMs, Supplier<HudPart[]> parts, Consumer<HudPart[]> after) {
        frame(stage, name, settleMs, parts, after, null);
    }

    /** Same, with {@code setup} run on the frame's VanillaHud first, to place a camera. */
    static void frame(Stage stage, String name, int settleMs, Supplier<HudPart[]> parts, Consumer<HudPart[]> after,
                      Consumer<VanillaHud> setup) {
        stage.state(name, W, H, s -> {
            s.noSurface();
            VanillaHud hud = new VanillaHud();
            hud.guiWidth(W);
            hud.guiHeight(H);
            hud.offhand(-1);
            if (setup != null) {
                setup.accept(hud);
            }
            HudLayer layer = new HudLayer();
            HudPart[] made = parts.get();
            for (HudPart part : made) {
                layer.add(part);
            }
            if (after != null) {
                after.accept(made);
            }
            s.paint((d, t) -> {
                world(d);
                layer.themes(id -> t).render(d, hud, 0F);
            });
            s.settle(settleMs);
        });
    }

    static void world(Draw d) {
        int horizon = H * 11 / 20;
        d.gradient(0, 0, W, horizon, 0xFF7FA8F0, 0xFF7FA8F0, 0xFFB9D2F7, 0xFFB9D2F7);
        d.fill(0, horizon, W, horizon + 4, 0xFF5E9E3A);
        d.gradient(0, horizon + 4, W, H, 0xFF7A5634, 0xFF7A5634, 0xFF4E3620, 0xFF4E3620);
    }
}
