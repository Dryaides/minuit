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
import dev.dryaides.minuit.ToggleGroupComponent;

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
        return build(mode, s, w, h, p -> { });
    }

    /** {@code before} runs on the empty panel, before any row: where a page sets its columns. */
    private static SettingsPanel build(FullScreen.Mode mode, Scene s, int w, int h,
                                       java.util.function.Consumer<SettingsPanel> before) {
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
        before.accept(p);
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
                .details("Draws the border of every loaded chunk and the block the map is centred on. Costs a few frames.")
                .hint("{Esc}", "Close")
                .hint("{Ctrl}+{F}", "Search")
                .hint("{Tab}", "Next setting");
        return p;
    }

    /**
     * Two columns as an adopter's page (Round Earth): joined rows whose labels differ in width, an "Auto" chosen
     * with the option it resolves to marked, an action row beside a slider, rows with two description lines.
     */
    private static SettingsPanel adopter(Scene s, int w, int h, ToggleGroupComponent.MarkStyle mark) {
        SettingsModel model = new SettingsModel();
        Setting<Integer> detail = setting(model, "detail", 0);
        Setting<Integer> grain = setting(model, "grain", 1);
        Setting<Integer> range = setting(model, "range", 12);
        model.begin();
        SettingsPanel p = SettingsPanel.fullScreen(FullScreen.Mode.EDGE_TO_EDGE, s.theme(), s.words(), w, h, model,
                "Round world", () -> { }, null);
        p.tab("sky", Icon.CHIP, "Sky")
                .choice(detail, "Detail", "Resolved from the view distance", "Auto", "Blocks", "On")
                .marked(() -> 1, mark)
                .choice(grain, "Grain", "How fine the curve is", "Low", "Medium", "High")
                .slider(range, "Range", "Chunks", 2, 32, 1, null)
                .action("Clear cache", "Drops the curve tables", "Clear", () -> { });
        for (int i = 0; i < 8; i++) {
            p.toggle(setting(model, "t" + i, i % 2 == 0), "Option " + i,
                    "A description long enough to wrap onto a second line in a column of this width");
        }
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
        @Override public Box tooltipAvoids(double mx, double my) { return panel.tooltipAvoids(mx, my); }
        @Override public Box tooltipRoom(double mx, double my) { return panel.tooltipRoom(mx, my); }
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
        int w = 1600;
        int h = 900;
        stage.state("wide window: three columns up to 420 px at 1600x900", w, h, s -> {
            s.noSurface();
            backdrop(s, w, h);
            s.add(new Host(build(FullScreen.Mode.EDGE_TO_EDGE, s, w, h, p -> p.columns(3, 420)), w, h));
        });
        stage.state("row details: the tip beside a lone first row in two columns", w, h, s -> {
            s.noSurface();
            backdrop(s, w, h);
            SettingsPanel p = build(FullScreen.Mode.EDGE_TO_EDGE, s, w, h);
            s.add(new Host(p, w, h));
            p.mouseClicked(450, 110, 0);
            s.move(0, 0);
            for (int y = 30; y < 120; y += 3) {
                for (int x = 500; x < 700; x += 10) {
                    if (p.tooltipAt(x, y) != null) {
                        s.move(x, y);
                        return;
                    }
                }
            }
        });
        int aw = 960;
        int ah = 540;
        stage.state("adopter rows: joined labels on one baseline", aw, ah, s -> {
            s.noSurface();
            backdrop(s, aw, ah);
            s.add(new Host(adopter(s, aw, ah, ToggleGroupComponent.MarkStyle.UNDERLINE), aw, ah));
        });
        stage.state("adopter rows: marked option as a fill", aw, ah, s -> {
            s.noSurface();
            backdrop(s, aw, ah);
            s.add(new Host(adopter(s, aw, ah, ToggleGroupComponent.MarkStyle.FILL), aw, ah));
        });
        stage.state("adopter rows: equal segments as wide as the widest label", aw, ah, s -> {
            s.noSurface();
            backdrop(s, aw, ah);
            s.add(new Host(adopter(s, aw, ah, ToggleGroupComponent.MarkStyle.UNDERLINE), aw, ah));
        });
        stage.state("adopter rows: action button beside a slider in two columns", aw, ah, s -> {
            s.noSurface();
            backdrop(s, aw, ah);
            s.add(new Host(adopter(s, aw, ah, ToggleGroupComponent.MarkStyle.UNDERLINE), aw, ah));
        });
        int sh = 300;
        stage.state("adopter rows: scrolled to the end with two description lines", aw, sh, s -> {
            s.noSurface();
            backdrop(s, aw, sh);
            SettingsPanel p = adopter(s, aw, sh, ToggleGroupComponent.MarkStyle.UNDERLINE);
            s.add(new Host(p, aw, sh));
            p.mouseScrolled(aw * 0.6, sh / 2.0, -1000);
        });
        stage.state("wide window: default two columns at 1600x900", w, h, s -> {
            s.noSurface();
            backdrop(s, w, h);
            s.add(new Host(build(FullScreen.Mode.EDGE_TO_EDGE, s, w, h), w, h));
        });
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
