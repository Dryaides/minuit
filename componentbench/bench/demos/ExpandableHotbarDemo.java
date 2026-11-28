package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.ExpandableHotbarComponent;

/** The edge hotbar with the game's HUD hidden: dropped to its strip, back on hover, rows unfolded. */
public final class ExpandableHotbarDemo implements Demo {
    private static final int W = 240;
    private static final int H = 120;

    @Override
    public void states(Stage stage) {
        stage.state("slim, bar dropped", W, H, s -> {
            s.noSurface();
            s.add(slimBar());
            s.move(4, 4);
            s.waitMs(400);
        });
        stage.state("slim, pointer on the bar", W, H, s -> {
            s.noSurface();
            s.add(slimBar());
            s.move(W / 2, H - 10);
            s.waitMs(400);
        });
        stage.state("slim, rows unfolded", W, H, s -> {
            s.noSurface();
            s.add(slimBar());
            s.move(W / 2, H - 10);
            s.waitMs(400);
            s.move(W / 2, H - 10);
            s.waitMs(400);
        });
        stage.state("not slim", W, H, s -> {
            s.noSurface();
            s.add(ExpandableHotbarComponent.bottom(W, H, 3, true));
            s.move(4, 4);
            s.waitMs(400);
        });
    }

    private static ExpandableHotbarComponent slimBar() {
        return new ExpandableHotbarComponent((W - 182) / 2, H - 22, ExpandableHotbarComponent.Unfold.UP, 3, true) {
            @Override
            protected boolean hudHidden() {
                return true;
            }
        }.slimWhenHidden(true);
    }
}
