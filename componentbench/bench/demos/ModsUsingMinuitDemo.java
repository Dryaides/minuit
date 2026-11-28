package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.Feature;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.ThemePickerPanel;
import java.util.EnumSet;
import java.util.List;

/** The "Other mods" tab of minuit's theme page: two asking mods, the second withheld. */
public final class ModsUsingMinuitDemo implements Demo {

    private static final class Host extends BaseComponent {
        private final ThemePickerPanel panel;

        Host(ThemePickerPanel panel) {
            super(new Box("host", 0, 0, ThemePickerPanel.WIDTH, ThemePickerPanel.HEIGHT));
            this.panel = panel;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            panel.draw(d, mx, my, delta);
        }

        @Override public boolean mouseClicked(double mx, double my, int button) { return panel.mouseClicked(mx, my, button); }
        @Override public boolean mouseReleased(double mx, double my, int button) { return panel.mouseReleased(mx, my, button); }
        @Override public List<String> tooltipAt(double mx, double my) { return panel.tooltipAt(mx, my); }
        @Override public void tick() { panel.tickAll(); }
    }

    @Override
    public void states(Stage stage) {
        stage.state("mods using minuit", ThemePickerPanel.WIDTH, ThemePickerPanel.HEIGHT, s -> {
            SettingsModel model = new SettingsModel();
            model.tab("mods");
            model.begin();
            ThemePickerPanel p = new ThemePickerPanel(s.words(), 0, 0, s.theme(), null, c -> { }, c -> { },
                    () -> { }, () -> { }, () -> { }, model);
            p.modsUsingMinuit(List.of(
                    new ThemePickerPanel.AskingMod("polymorph", "Polymorph+",
                            EnumSet.of(Feature.THEME_TAB, Feature.GAME_TOOLTIPS), true, true),
                    new ThemePickerPanel.AskingMod("chatty", "Chatty",
                            EnumSet.of(Feature.CHAT_BUBBLES), false, false)), (id, on) -> { }, (id, on) -> { });
            s.add(new Host(p));
        });
    }
}
