package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.internal.showcase.ScreenScenes;

/**
 * The panel the world-tag scene lays on a block face (WorldTag SURFACE, 2 blocks wide), drawn flat here: what the
 * crosshair does to it in game is a mouse here (hover at the ray's pixel, a click from either key, the wheel).
 */
public final class SurfacePanelDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("idle", 136, 116, s -> s.add(ScreenScenes.surfacePanel(8, 8)));
        stage.state("aimed at a row", 136, 116, s -> {
            s.add(ScreenScenes.surfacePanel(8, 8));
            s.move(40, 46);
        });
        stage.state("wheel turned down over the list", 136, 116, s -> {
            s.add(ScreenScenes.surfacePanel(8, 8));
            s.scroll(40, 50, -2);
        });
        stage.state("Buy hit twice", 136, 116, s -> {
            s.add(ScreenScenes.surfacePanel(8, 8));
            s.click(40, 88);
            s.click(40, 88);
        });
    }
}
