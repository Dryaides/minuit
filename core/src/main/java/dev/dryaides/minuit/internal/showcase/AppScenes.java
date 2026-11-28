package dev.dryaides.minuit.internal.showcase;

import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.EmptyStateComponent;
import dev.dryaides.minuit.widget.FullScreen;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.KeyBinding;
import dev.dryaides.minuit.KeyPress;
import dev.dryaides.minuit.widget.ListComponent;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.draw.RoundShapes;
import dev.dryaides.minuit.widget.RowCard;
import dev.dryaides.minuit.widget.Setting;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.widget.SettingsPanel;
import dev.dryaides.minuit.widget.SettingsTemplate;
import dev.dryaides.minuit.widget.TextFieldComponent;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.TitleCountComponent;
import dev.dryaides.minuit.widget.ToggleGroupComponent;
import dev.dryaides.minuit.widget.ToggleGroupComponent.Mode;
import dev.dryaides.minuit.internal.showcase.SiteScenes.Stage;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AppScenes {
    public static final List<String> IDS = List.of("settingstemplate/small", "settingstemplate/big",
            "justreplay/list", "justreplay/empty", "justreplay/buttons");

    private static final int PAD = SiteScenes.PAD;
    private static final int W = SettingsPanel.WIDTH + 2 * PAD;
    private static final int H = SettingsPanel.HEIGHT + 2 * PAD;
    private static final int RW = 320;
    private static final int RH = 232;

    private enum Camera { SMOOTH, SNAPPY, OFF }

    private enum Quality { LOW, MEDIUM, HIGH, ULTRA }

    private record Replay(String name, String date, String length, String size) { }

    private static final List<Replay> REPLAYS = List.of(
            new Replay("Castle build, day 3", "2026-11-17 21:04", "12:40", "38.2 MB"),
            new Replay("Ender dragon fight", "2026-11-15 18:22", "6:05", "21.7 MB"),
            new Replay("Nether highway", "2026-11-12 14:51", "3:12", "9.4 MB"),
            new Replay("Server event, spleef", "2026-11-09 20:30", "25:58", "77.0 MB"));

    private AppScenes() {
    }

    public static Stage stage(String id, Theme t) {
        return stage(id, t, true);
    }

    public static Stage stage(String id, Theme t, boolean standInWorld) {
        switch (id) {
            case "settingstemplate/small":
                return new Stage(id, t, W, H, 0, 0, -100, -100, 6).panel(small(t));
            case "settingstemplate/big":
                return new Stage(id, t, W, H, 0, 0, -100, -100, 6).panel(big(t));
            case "justreplay/list":
                return replays(id, t, REPLAYS, standInWorld);
            case "justreplay/empty":
                return replays(id, t, List.of(), standInWorld);
            case "justreplay/buttons": {
                World w = new World(t, 260, 36, standInWorld);
                w.put(new ButtonComponent(w.place(8, 8, 118, 20), "Start recording", () -> { })
                        .icon(Icon.DOT).role(ButtonComponent.Role.DESTRUCTIVE));
                w.put(new ButtonComponent(w.place(134, 8, 118, 20), "Save last 5 min", () -> { })
                        .icon(Icon.SAVE));
                return new Stage(id, t, 260 + 2 * PAD, 36 + 2 * PAD, 0, 0, -100, -100, 6).panel(w);
            }
            default:
                return null;
        }
    }

    private static final class Store {
        final Map<String, Object> values = new HashMap<>();

        @SuppressWarnings("unchecked")
        <T> Setting<T> of(SettingsModel model, String id, T def) {
            this.values.put(id, def);
            return model.add(Setting.of(id, def, () -> (T) this.values.get(id), v -> this.values.put(id, v)));
        }
    }

    private static final class FakeKey implements KeyBinding {
        private final String def;
        private String key;

        FakeKey(String def) {
            this.def = def;
            this.key = def;
        }

        @Override public String keyName() { return this.key; }
        @Override public boolean isDefault() { return this.key.equals(this.def); }
        @Override public List<String> conflicts() { return List.of(); }
        @Override public void bind(KeyPress press) { this.key = "G"; }
        @Override public void unbind() { this.key = ""; }
        @Override public void reset() { this.key = this.def; }
    }

    private static SettingsPanel small(Theme theme) {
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
        SettingsPanel p = t.panel(theme, McScenes.words, W, H, () -> { });
        p.tick();
        return p;
    }

    private static SettingsPanel big(Theme theme) {
        Store store = new Store();
        SettingsModel model = new SettingsModel();
        SettingsTemplate t = SettingsTemplate.of("Big mod", model);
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
        SettingsPanel p = t.panel(theme, McScenes.words, W, H, () -> { });
        p.tick();
        return p;
    }

    private static final class World extends PanelComponent {
        private final int w;
        private final int h;
        private final boolean standIn;

        World(Theme theme, int w, int h, boolean standIn) {
            super(theme, SiteScenes.WORDS, PAD, PAD);
            this.w = w;
            this.h = h;
            this.standIn = standIn;
        }

        @Override public int width() { return this.w; }

        @Override public int height() { return this.h; }

        Box place(int x, int y, int bw, int bh) {
            return at(new Box("cell", x, y, bw, bh));
        }

        <T extends BaseComponent> T put(T widget) {
            return add(widget);
        }

        @Override
        protected void drawBackground(Draw d, int mx, int my) {
            if (!this.standIn) {
                return;
            }
            int x0 = this.left;
            int y0 = this.top;
            for (int y = 0; y < this.h; y++) {
                float k = y / (float) Math.max(1, this.h - 1);
                d.fill(x0, y0 + y, x0 + this.w, y0 + y + 1, mix(0xFF7FA8D6, 0xFF4F7A45, k));
            }
            RoundShapes.fill(d, x0 - this.w / 8, y0 - this.h / 6, this.w / 2, this.h / 2, this.h / 4F, 0x90D9A3C8);
            RoundShapes.fill(d, x0 + this.w * 5 / 8, y0 - this.h / 8, this.w / 2, this.h * 3 / 5, this.h / 4F, 0x80C892B8);
            RoundShapes.fill(d, x0 + this.w / 4, y0 + this.h * 2 / 3, this.w / 2, this.h / 2, this.h / 4F, 0x703F2E24);
            int dim = Math.round(FullScreen.DIM_DEFAULT * 2.55F);
            d.fill(x0, y0, x0 + this.w, y0 + this.h, dim << 24 | 0x060A10);
        }
    }

    private static int mix(int a, int b, float k) {
        int out = 0xFF000000;
        for (int shift = 0; shift < 24; shift += 8) {
            int ca = a >> shift & 0xFF;
            int cb = b >> shift & 0xFF;
            out |= Math.round(ca + (cb - ca) * k) << shift;
        }
        return out;
    }

    private static Stage replays(String id, Theme t, List<Replay> replays, boolean standInWorld) {
        World s = new World(t, RW, RH, standInWorld);
        s.put(new TitleCountComponent(s.place(8, 6, 200, 12), "Replays")
                .icon(Icon.FILM).count(replays.size() + " replays").onScreen(true));
        s.put(new ToggleGroupComponent(s.place(8, 22, 120, 18),
                List.of("Date", "Name", "Size"), Mode.SINGLE, Set.of(0), on -> { }));
        s.put(new TextFieldComponent(s.place(136, 22, RW - 144, 18), "", x -> { })
                .placeholder("Search replays").leadingIcon(Icon.SEARCH));

        Box area = s.place(8, 46, RW - 16, RH - 46 - 32);
        boolean empty = replays.isEmpty();
        if (empty) {
            s.put(new EmptyStateComponent(area, "")
                    .text("No replay yet. Press F8 in game to record one.")
                    .icon(Icon.FILM).card(true));
        } else {
            ListComponent<Replay> rows = new ListComponent<>(area, 24,
                    RowCard.renderer(r -> new RowCard(r.name()).icon(Icon.FILM)
                            .subtitle(r.date() + "  " + r.length()).badge(r.size())),
                    r -> { });
            rows.setItems(replays);
            rows.selected(replays.get(0));
            s.put(rows);
        }

        ButtonComponent open = new ButtonComponent(new Box("open", 0, 0, 0, 0), "Open", () -> { })
                .icon(Icon.PLAY).role(ButtonComponent.Role.PRIMARY).disabled(empty, "Pick a replay");
        ButtonComponent rename = new ButtonComponent(new Box("rename", 0, 0, 0, 0), "Rename", () -> { })
                .icon(Icon.PENCIL).disabled(empty, "Pick a replay");
        ButtonComponent delete = new ButtonComponent(new Box("delete", 0, 0, 0, 0), "Delete", () -> { })
                .icon(Icon.TRASH).role(ButtonComponent.Role.DESTRUCTIVE).disabled(empty, "Pick a replay");
        ButtonComponent folder = new ButtonComponent(new Box("folder", 0, 0, 0, 0), "Open folder", () -> { })
                .icon(Icon.FOLDER);
        ButtonComponent back = new ButtonComponent(new Box("back", 0, 0, 0, 0), "Back", () -> { }).icon(Icon.BACK);
        ButtonComponent.fitRow(s.place(8, RH - 26, RW - 16, 20), 4, open, rename, delete, folder, back);
        for (ButtonComponent b : List.of(open, rename, delete, folder, back)) {
            s.put(b);
        }
        return new Stage(id, t, RW + 2 * PAD, RH + 2 * PAD, 0, 0, -100, -100, 6).panel(s);
    }
}
