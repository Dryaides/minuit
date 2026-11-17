package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.CyclerRowComponent;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.FullScreen;
import dev.dryaides.minuit.Icon;
import dev.dryaides.minuit.Setting;
import dev.dryaides.minuit.SettingsModel;
import dev.dryaides.minuit.SettingsPanel;
import dev.dryaides.minuit.Theme;

import java.util.List;

/** The settings page full screen in both modes: one centred column framed, the line grid edge to edge (FT3). */
public final class FullScreenSettingsDemo implements Demo {

    private static final int[][] SIZES = {{480, 270}, {960, 540}, {1280, 720}};

    private static <T> Setting<T> setting(SettingsModel model, String id, T initial) {
        Object[] value = {initial};
        @SuppressWarnings("unchecked")
        Setting<T> s = Setting.of(id, initial, () -> (T) value[0], v -> value[0] = v);
        return model.add(s);
    }

    private static SettingsPanel build(FullScreen.Mode mode, Scene s, int w, int h) {
        SettingsModel model = new SettingsModel();
        Setting<Boolean> enabled = setting(model, "enabled", true);
        Setting<Boolean> show = setting(model, "show", true);
        Setting<Integer> size = setting(model, "size", 160);
        Setting<Integer> shape = setting(model, "shape", 0);
        Setting<Integer> zoom = setting(model, "zoom", 1);
        Setting<Integer> corner = setting(model, "corner", 1);
        Setting<Integer> border = setting(model, "border", 0xFFF9801D);
        Setting<Boolean> cave = setting(model, "cave", false);
        Setting<Integer> depth = setting(model, "depth", 30);
        Setting<Boolean> names = setting(model, "names", true);
        Setting<Integer> fade = setting(model, "fade", 400);
        Setting<Boolean> death = setting(model, "death", true);
        Setting<Boolean> share = setting(model, "share", false);
        Setting<Boolean> grid = setting(model, "grid", false);
        Setting<Boolean> remember = setting(model, "remember", true);
        model.begin();
        size.set(120);
        fade.set(250);
        SettingsPanel p = SettingsPanel.fullScreen(mode, s.theme(), s.words(), w, h, model, "Trailblazer", () -> { },
                null);
        p.master(enabled, "Enabled")
                .footer("v3.4.1")
                .railHeading("MAP")
                .tab("minimap", Icon.CHIP, "Minimap")
                .group("Display")
                .toggle(show, "Show minimap", "Draw the map in a screen corner")
                .slider(size, "Size", "px wide", 64, 256, 16, v -> v + " px")
                .choice(shape, "Shape", "Square or round frame", "Square", "Round")
                .choice(zoom, "Zoom", "Blocks per map pixel", "x1", "x2", "x4", "x8")
                .choice(corner, "Corner", "Where the map sits", "Top left", "Top right")
                .color(border, "Border colour", "Frame around the map",
                        new int[]{0xFF202020, 0xFFFFFFFF, 0xFFF9801D, 0xFF3AB3DA})
                .toggle(cave, "Cave view", "Cut the map at your height")
                .slider(depth, "Cave depth", "Needs Cave view", 0, 64, 4, null).enabledWhen(cave::get)
                .group("Waypoints")
                .toggle(names, "Show names", "Over each marker")
                .slider(fade, "Fade distance", "Blocks", 0, 1000, 50, null)
                .toggle(death, "Death marker", "Placed when you respawn")
                .toggle(share, "Share on join", "Send your markers to your team")
                .cycler(setting(model, "style", 0), "Marker style", List.of(
                        new CyclerRowComponent.Option("Pin", "A pin over the spot"),
                        new CyclerRowComponent.Option("Beam", "A beam of light to the sky")))
                .group("World map")
                .toggle(grid, "Show grid", "Chunk lines")
                .toggle(remember, "Remember position", "Open where you left it")
                .railHeading("OTHER")
                .tab("advanced", Icon.WRENCH, "Advanced")
                .toggle(setting(model, "debug", false), "Debug lines", "Shows chunk borders")
                .hint("{Esc}", "Close")
                .hint("{Ctrl}+{F}", "Search")
                .hint("{Tab}", "Next setting");
        return p;
    }

    /** Draws a whole panel inside the scene and hands it the mouse and the wheel. */
    private static final class Host extends BaseComponent {
        private final SettingsPanel panel;

        Host(SettingsPanel panel, int w, int h) {
            super(new Box("host", 0, 0, w, h));
            this.panel = panel;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            panel.draw(d, mx, my, delta);
        }

        @Override public boolean mouseClicked(double mx, double my, int button) { return panel.mouseClicked(mx, my, button); }
        @Override public boolean mouseScrolled(double mx, double my, double amount) { return panel.mouseScrolled(mx, my, amount); }
        @Override public List<String> tooltipAt(double mx, double my) { return panel.tooltipAt(mx, my); }
    }

    private static void backdrop(Scene s, int w, int h) {
        s.paint((d, t) -> {
            for (int i = 0; i * 24 < w; i++) {
                d.fill(i * 24, 0, Math.min(w, i * 24 + 24), h, i % 2 == 0 ? 0xFFE8E8E8 : 0xFF202020);
            }
        });
    }

    @Override
    public void states(Stage stage) {
        for (FullScreen.Mode mode : FullScreen.Mode.values()) {
            for (int[] size : SIZES) {
                add(stage, "settings", mode, size);
            }
        }
    }

    private static void add(Stage stage, String name, FullScreen.Mode mode, int[] size) {
        int w = size[0];
        int h = size[1];
        stage.state(name + ", " + mode.name().toLowerCase().replace('_', ' ') + ", " + w + "x" + h, w, h, s -> {
            s.noSurface();
            backdrop(s, w, h);
            s.add(new Host(build(mode, s, w, h), w, h));
        });
    }
}
