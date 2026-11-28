package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.SectionComponent;
import dev.dryaides.minuit.widget.ToggleComponent;
import dev.dryaides.minuit.widget.WindowComponent;
import dev.dryaides.minuit.internal.showcase.SiteScenes;

/** A window title bar and section headers: in a family with a title font they use it, in the others the body font. */
public final class TitleFontBarsDemo implements Demo {
    private static int keys;

    private static PanelComponent page(Scene s) {
        return new SiteScenes.Plain(s.theme(), 0, 0, 180, 90, null) {
            {
                SectionComponent a = new SectionComponent(new Box("a", 4, 4, 172, 14), "Rules", true);
                add(a);
                add(new ToggleComponent(new Box("pvp", 6, 24, 160, 12), "Friendly fire", false, v -> { }));
                add(new SectionComponent(new Box("b", 4, 44, 172, 14), "Rewards", false));
            }
        };
    }

    @Override
    public void states(Stage stage) {
        stage.state("window and sections", 200, 150, s -> s.add(
                new WindowComponent("minuit_demo:title_font/" + keys++, page(s), new Box("w", 8, 8, 0, 0)).title("Room")));
    }
}
