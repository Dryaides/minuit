package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.HelpPage;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.ThemePickerPanel;
import java.util.List;

/** A help tab: Discord, wiki and bug links, Copy debug info, version line. */
public final class HelpPageDemo implements Demo {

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
        stage.state("help page", ThemePickerPanel.WIDTH, ThemePickerPanel.HEIGHT, s -> {
            SettingsModel model = new SettingsModel();
            model.tab("help");
            model.begin();
            ThemePickerPanel p = new ThemePickerPanel(s.words(), 0, 0, s.theme(), null, c -> { }, c -> { },
                    () -> { }, () -> { }, () -> { }, model);
            new HelpPage("My Mod", "1.4.0")
                    .link(HelpPage.Link.DISCORD, "https://example.com/discord")
                    .link(HelpPage.Link.WIKI, "https://example.com/wiki")
                    .link(HelpPage.Link.BUG_REPORT, "https://example.com/issues")
                    .changed(java.util.Map.of("chatBubbles", "true"))
                    .addTo(p, s.words());
            s.add(new Host(p));
        });
    }
}
