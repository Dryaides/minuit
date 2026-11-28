package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.AlertComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.DropdownComponent;
import dev.dryaides.minuit.widget.GridComponent;
import dev.dryaides.minuit.widget.ListComponent;
import dev.dryaides.minuit.widget.StackComponent;
import dev.dryaides.minuit.widget.TextFieldComponent;
import dev.dryaides.minuit.widget.ToastComponent;
import dev.dryaides.minuit.widget.ToastSpec;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Heading;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.widget.Setting;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.widget.SettingsPanel;
import dev.dryaides.minuit.widget.TextComponent;
import dev.dryaides.minuit.theme.Theme;
import java.util.List;

/** Small additions of 2.1: toast variants, empty list and grid, stack padding and align, Dropdown.of, disabled reason, invalid field. */
public final class EverydayDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("masked field", 220, 70, s ->
            s.add(new TextFieldComponent(new Box("f", 8, 8, 160, 20), "hunter2", v -> { }).masked(true)));
        stage.state("heading above text in a stack", 220, 90, s -> {
            StackComponent st = s.add(new StackComponent(new Box("st", 8, 8, 200, 0)));
            st.add(new TextComponent(new Box("h", 0, 0, 200, 0), "Audio").heading(Heading.SECTION));
            st.add(new TextComponent(new Box("t", 0, 0, 200, 0), "Music and effects volume"));
        });
        stage.state("settings float slider and wide choice", 380, 244, s -> {
            s.noSurface();
            s.paint((d, t) -> d.fill(0, 0, 380, 244, 0xFF808080));
            SettingsModel model = new SettingsModel();
            Setting<Float> gamma = model.add(Setting.of("gamma", 0.5F, () -> gv[0], v -> gv[0] = v));
            gv[0] = 0.5F;
            Setting<Quality> quality = model.add(Setting.of("quality", Quality.HIGH, () -> qv[0], v -> qv[0] = v));
            qv[0] = Quality.HIGH;
            model.begin();
            SettingsPanel p = new SettingsPanel(s.theme(), s.words(), 0, 0, model, "Video", () -> { }, null);
            p.tab("v", Icon.CHIP, "Video").group("Picture")
                    .slider(gamma, "Gamma", "Brightness curve", 0F, 1F, 0.05F, null)
                    .choice(quality, "Quality", "Detail level", q -> q.label);
            s.add(new PanelHost(p));
        });
        stage.state("toast variants", 190, 150, s -> {
            int y = 6;
            for (AlertComponent.Variant v : AlertComponent.Variant.values()) {
                s.add(new ToastComponent(new Box("t" + v, 8, y, 160, 32), ToastSpec.of(v.name(), "Backup 3 of 5").variant(v)));
                y += 36;
            }
        });
        stage.state("empty list and grid", 260, 110, s -> {
            ListComponent<String> l = s.add(new ListComponent<String>(new Box("l", 8, 8, 120, 90), 16,
                    (d, t, item, row, hov, sel) -> { }, (String x) -> { }).emptyText("No friends online", "Invite someone"));
            l.setItems(List.of());
            s.add(new GridComponent<String>(new Box("g", 136, 8, 116, 0), 3, 24, 2, 2, List.of(),
                    (d, t, item, cell, hov, sel) -> { }, (String x) -> { }).emptyText("Nothing here yet"));
        });
        stage.state("stack padding and center", 200, 130, s -> {
            StackComponent st = s.add(new StackComponent(new Box("st", 8, 8, 184, 0)).padding(8).align(StackComponent.Align.CENTER));
            st.add(new ButtonComponent(new Box("a", 0, 0, 80, 20), "Short", () -> { }));
            st.add(new ButtonComponent(new Box("b", 0, 0, 140, 20), "Wider button", () -> { }));
            st.add(new ButtonComponent(new Box("c", 0, 0, 60, 20), "Tiny", () -> { }));
        });
        stage.state("dropdown of", 200, 50, s ->
            s.add(DropdownComponent.of(new Box("d", 8, 8, 140, 20), List.of("Easy", "Normal", "Hard"), 1, i -> { })));
        stage.state("dropdown of open", 200, 110, s -> {
            DropdownComponent dd = s.add(DropdownComponent.of(new Box("d", 8, 8, 140, 20), List.of("Easy", "Normal", "Hard"), 1, i -> { }));
            s.click(20, 18);
            s.keepHeight();
        });
        stage.state("disabled with reason", 220, 80, s -> {
            s.add(new ButtonComponent(new Box("b", 8, 8, 120, 20), "Buy", () -> { }).disabled(true, "Not enough gold"));
            s.move(40, 18);
            s.waitMs(900);
        });
        stage.state("invalid field", 220, 70, s -> {
            TextFieldComponent f = s.add(new TextFieldComponent(new Box("f", 8, 8, 160, 20), "ab", v -> { }).invalid("Too short"));
            s.move(40, 18);
            s.waitMs(900);
        });
    }

    private static final float[] gv = new float[1];
    private static final Quality[] qv = new Quality[1];

    enum Quality {
        VERY_LOW("Very low"), LOW("Low"), MEDIUM("Medium"), HIGH("High"), VERY_HIGH("Very high"), ULTRA("Ultra");
        final String label;
        Quality(String label) { this.label = label; }
    }

    private static final class PanelHost extends BaseComponent {
        private final SettingsPanel panel;

        PanelHost(SettingsPanel panel) {
            super(new Box("host", 0, 0, 380, 244));
            this.panel = panel;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            panel.draw(d, mx, my, delta);
        }
    }
}
