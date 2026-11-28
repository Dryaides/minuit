package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.KeyBinding;
import dev.dryaides.minuit.KeyPress;
import dev.dryaides.minuit.widget.Setting;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.widget.SettingsPanel;
import dev.dryaides.minuit.widget.SettingsTemplate;
import dev.dryaides.minuit.theme.Theme;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The ready-made mod settings screen: a small mod (6 settings) and a big one (40 settings in 5 sections). */
public final class SettingsTemplateDemo implements Demo {

    private static final int W = 420;
    private static final int H = 260;

    private enum Camera { SMOOTH, SNAPPY, OFF }

    private enum Quality { LOW, MEDIUM, HIGH, ULTRA }

    private static final class Store {
        final Map<String, Object> values = new HashMap<>();

        @SuppressWarnings("unchecked")
        <T> Setting<T> of(SettingsModel model, String id, T def) {
            values.put(id, def);
            return model.add(Setting.of(id, def, () -> (T) values.get(id), v -> values.put(id, v)));
        }
    }

    private static final class FakeKey implements KeyBinding {
        private final String def;
        private String key;

        FakeKey(String def) {
            this.def = def;
            this.key = def;
        }

        @Override public String keyName() { return key; }
        @Override public boolean isDefault() { return key.equals(def); }
        @Override public List<String> conflicts() { return List.of(); }
        @Override public void bind(KeyPress press) { key = "G"; }
        @Override public void unbind() { key = ""; }
        @Override public void reset() { key = def; }
    }

    private static final class Host extends BaseComponent {
        private final SettingsPanel panel;

        Host(SettingsPanel panel) {
            super(new Box("host", 0, 0, W, H));
            this.panel = panel;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            panel.draw(d, mx, my, delta);
        }

        @Override public boolean mouseClicked(double mx, double my, int button) { return panel.mouseClicked(mx, my, button); }
        @Override public boolean mouseReleased(double mx, double my, int button) { return panel.mouseReleased(mx, my, button); }
        @Override public boolean mouseScrolled(double mx, double my, double amount) { return panel.mouseScrolled(mx, my, amount); }
        @Override public List<String> tooltipAt(double mx, double my) { return panel.tooltipAt(mx, my); }
        @Override public void tick() { panel.tickAll(); }
    }

    private static void small(Scene s, boolean changed) {
        Store store = new Store();
        SettingsModel model = new SettingsModel();
        Setting<Boolean> vertigo = store.of(model, "vertigo", true);
        Setting<Integer> intensity = store.of(model, "intensity", 100);
        Setting<Double> fade = store.of(model, "fade", 2.0);
        Setting<Integer> drop = store.of(model, "drop", 8);
        Setting<Camera> camera = store.of(model, "camera", Camera.SMOOTH);
        Setting<Boolean> third = store.of(model, "third", false);
        model.begin();
        SettingsTemplate t = SettingsTemplate.of("Vertige", model)
                .row(vertigo, "Vertigo")
                .row(intensity, "Intensity").range(0, 150, 5).unit("%")
                .row(fade, "Fade in", "Time to reach full strength").range(0.3, 5.0, 0.1).unit(" s")
                .row(drop, "Minimum drop").range(4, 64, 1).unit(" blocks")
                .row(camera, "Camera")
                .row(third, "Third person");
        SettingsPanel p = t.panel(s.theme(), s.words(), W, H, () -> { });
        if (changed) {
            intensity.set(60);
            third.set(true);
        }
        p.tick();
        s.add(new Host(p));
    }

    private static void big(Scene s) {
        Store store = new Store();
        SettingsModel model = new SettingsModel();
        SettingsTemplate t = SettingsTemplate.of("Big mod", model);
        // b toggle, p percent slider, d decimal slider, q quality choice, k key, t text
        String[][] sections = {
                {"General", "b:Enabled:Turns the whole mod on or off", "b:Show tips", "b:Announce updates", "b:Sounds",
                        "b:Auto save", "b:Debug log:Writes more lines to the game log", "t:Server name", "b:Welcome screen"},
                {"Display", "p:Brightness", "d:Scale", "p:Opacity", "q:Quality", "b:Show coordinates", "b:Show biome",
                        "b:Compass", "b:Clock"},
                {"Audio", "p:Volume", "p:Music", "p:Effects", "p:Voices", "p:Ambient", "b:Mute when away",
                        "b:Subtitles", "d:Pitch"},
                {"Controls", "k:Open menu", "k:Quick action", "k:Zoom", "d:Sensitivity", "b:Invert mouse",
                        "b:Hold to zoom", "t:Chat prefix", "b:Toggle sprint"},
                {"Advanced", "q:Cache size", "p:Tick budget", "q:Particles", "b:Experimental:Features that may still change",
                        "b:Telemetry", "b:Server sync", "b:Strict mode", "d:Smoothing"},
        };
        int n = 0;
        for (String[] section : sections) {
            t.section(section[0]);
            for (int i = 1; i < section.length; i++, n++) {
                String[] part = section[i].split(":");
                String title = part[1];
                String desc = part.length > 2 ? part[2] : null;
                String id = "s" + n;
                switch (part[0]) {
                    case "b" -> t.row(store.of(model, id, n % 3 != 1), title, desc);
                    case "p" -> t.row(store.of(model, id, 80), title, desc).range(0, 100, 5).unit("%");
                    case "d" -> t.row(store.of(model, id, 1.0), title, desc).range(0.5, 2.0, 0.1).unit("x");
                    case "q" -> t.row(store.of(model, id, Quality.HIGH), title, desc);
                    case "k" -> t.row(store.of(model, id, (KeyBinding) new FakeKey(title.equals("Zoom") ? "C" : "R")), title, desc);
                    default -> t.row(store.of(model, id, title.equals("Chat prefix") ? "[mod]" : "My server"), title, desc);
                }
            }
        }
        model.begin();
        SettingsPanel p = t.panel(s.theme(), s.words(), W, H, () -> { });
        p.tick();
        s.add(new Host(p));
    }

    @Override
    public void states(Stage stage) {
        stage.state("small mod: six settings, compact", W, H, s -> small(s, false));
        stage.state("small mod: two changed, Reset all live", W, H, s -> small(s, true));
        stage.state("big mod: forty settings in five sections", W, H, s -> big(s));
    }
}
