package bench.demos;

import bench.api.Stage;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.widget.WindowComponent;
import dev.dryaides.minuit.internal.showcase.SiteScenes;
import java.util.function.Supplier;

/**
 * A bare component inside a light window (Vanilla, light) over the game frame, whatever theme the bench draws: on
 * that face bare text takes the window's text colours, not the HUD's white. Not a demo.
 */
final class BareWindow {
    private static final int PAD = 6;
    private static int keys;

    private BareWindow() {
    }

    static void state(Stage stage, String name, String title, Supplier<BaseComponent> make) {
        BaseComponent probe = make.get();
        int cw = probe.x() + probe.w() + PAD;
        int ch = probe.y() + probe.h() + PAD;
        int w = cw + WindowComponent.chromeWidth() + 16;
        int h = ch + WindowComponent.chromeHeight(true, false) + 16;
        stage.state(name, w, h, s -> {
            s.noSurface();
            BaseComponent bare = make.get();
            SiteScenes.Plain content = new SiteScenes.Plain(Themes.VANILLA, 0, 0, cw, ch, null) {
                {
                    add(bare);
                }
            };
            WindowComponent win = new WindowComponent("minuit_demo:bare_window/" + keys++, content, new Box("w", 8, 8, 0, 0))
                    .title(title);
            s.paint((d, t) -> {
                HudFrames.world(d);
                win.draw(d, Themes.VANILLA, -1000, -1000, 1F);
            });
        });
    }
}
