package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.CyclerRowComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.FullScreen;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.KeyBinding;
import dev.dryaides.minuit.KeyPress;
import dev.dryaides.minuit.widget.MultiStopToggleComponent;
import dev.dryaides.minuit.widget.Setting;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.widget.SettingsPanel;
import dev.dryaides.minuit.widget.SwatchPickerComponent;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.ToggleComponent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** The settings page with every row kind, at its 376 x 240 size. */
public final class SettingsPanelDemo implements Demo {

    private enum Hand { LEFT, RIGHT, BOTH }

    /** A plain store: what a mod's config would hold. */
    private static final class Store {
        final Map<String, Object> values = new HashMap<>();

        @SuppressWarnings("unchecked")
        <T> Setting<T> of(SettingsModel model, String id, T def) {
            values.put(id, def);
            return model.add(Setting.of(id, def, () -> (T) values.get(id), v -> values.put(id, v)));
        }
    }

    private static final class FakeKey implements KeyBinding {
        private String key = "R";

        @Override public String keyName() { return key; }
        @Override public boolean isDefault() { return key.equals("R"); }
        @Override public List<String> conflicts() { return List.of(); }
        @Override public void bind(KeyPress press) { key = "G"; }
        @Override public void unbind() { key = ""; }
        @Override public void reset() { key = "R"; }
    }

    /** Draws a whole panel inside the scene and hands it the input. */
    private static final class Host extends BaseComponent {
        private final SettingsPanel panel;

        Host(SettingsPanel panel) {
            this(panel.centredIn(SettingsPanel.WIDTH, SettingsPanel.HEIGHT), SettingsPanel.WIDTH, SettingsPanel.HEIGHT);
        }

        Host(SettingsPanel panel, int w, int h) {
            super(new Box("host", 0, 0, w, h));
            this.panel = panel;
        }

        @Override
        protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
            panel.draw(d, mx, my, delta);
        }

        @Override public boolean mouseClicked(double mx, double my, int button) { return panel.mouseClicked(mx, my, button); }
        @Override public boolean mouseReleased(double mx, double my, int button) { return panel.mouseReleased(mx, my, button); }
        @Override public boolean mouseDragged(double mx, double my, int b, double dx, double dy) { return panel.mouseDragged(mx, my, b, dx, dy); }
        @Override public boolean mouseScrolled(double mx, double my, double amount) { return panel.mouseScrolled(mx, my, amount); }
        @Override public List<String> tooltipAt(double mx, double my) { return panel.tooltipAt(mx, my); }
        @Override public Box tooltipAvoids(double mx, double my) { return panel.tooltipAvoids(mx, my); }
        @Override public Box tooltipRoom(double mx, double my) { return panel.tooltipRoom(mx, my); }
        @Override public void tick() { panel.tickAll(); }
    }

    private static final class Built {
        SettingsModel model;
        SettingsPanel panel;
        Setting<Boolean> enabled;
        Setting<Integer> swing;
        Setting<Integer> outline;
        Setting<Hand> hand;
    }

    private static Built build(Scene s, String tab, boolean back) {
        return build(s, tab, back, b -> { });
    }

    /** {@code before} changes values after the page's opening snapshot, before the panel is built. */
    private static Built build(Scene s, String tab, boolean back, Consumer<Built> before) {
        Store store = new Store();
        Built b = new Built();
        SettingsModel model = new SettingsModel();
        b.model = model;
        b.enabled = store.of(model, "enabled", true);
        Setting<Boolean> sounds = store.of(model, "sounds", true);
        Setting<Integer> volume = store.of(model, "volume", 80);
        b.swing = store.of(model, "swing", 1);
        b.hand = store.of(model, "hand", Hand.RIGHT);
        Setting<Integer> reaction = store.of(model, "reaction", 0);
        Setting<Integer> trigger = store.of(model, "trigger", 0);
        b.outline = store.of(model, "outline", 0xFFFFFFFF);
        Setting<String> nickname = store.of(model, "nickname", "");
        Setting<KeyBinding> key = store.of(model, "key", (KeyBinding) new FakeKey());
        Setting<Integer> card = store.of(model, "card", 0);
        Setting<Integer> light = store.of(model, "light", 1);
        model.tab(tab);
        model.begin();
        before.accept(b);

        SettingsPanel p = new SettingsPanel(s.theme(), s.words(), 0, 0, model, "Punchy-like mod", () -> { },
                back ? () -> { } : null);
        b.panel = p;
        p.master(b.enabled, "Enable")
                .footer("minuit 2.2.0")
                .railHeading("VIEW")
                .tab("camera", Icon.CHIP, "Camera")
                .group("Third person")
                .steps(b.swing, "Arm swing", "How far the arm swings", 0, 2, 1, i -> new String[]{"Low", "Mid", "High"}[i])
                .choice(b.hand, "Hand", "Which hand punches", h -> h.name().charAt(0) + h.name().substring(1).toLowerCase())
                .cycler(reaction, "Reaction", List.of(new CyclerRowComponent.Option("None", "Plays a reaction through its trigger"),
                        new CyclerRowComponent.Option("Wave", "A short wave of the hand"),
                        new CyclerRowComponent.Option("Cheer", "Both arms up")))
                .dropdown(trigger, "Trigger", "When the reaction plays", List.of("On hit", "On kill", "On jump"))
                .enabledWhen(() -> reaction.get() != 0)
                .tab("hands", Icon.WRENCH, "Hands")
                .toggle(sounds, "Interface sounds", "A click on every button")
                .details("Plays a short click when a button is pressed, a softer one on hover, and a low tick on every "
                        + "toggle. Turn it off if the mod is used next to a streamer's microphone.")
                .slider(volume, "Volume", "Applies to every sound the mod makes", 0, 100, 5, v -> v + " %")
                .enabledWhen(sounds::get)
                .keywords("loud", "quiet")
                .color(b.outline, "Outline colour", "The ring around a punched block",
                        new int[]{0xFFFFFFFF, 0xFFF9801D, 0xFF3AB3DA, 0xFF80C71F})
                .autoColor("Auto", "Follows the theme's accent")
                .details("The ring is drawn one pixel wide around the block you punched and fades over half a second.")
                .railHeading("CREATE")
                .tab("faces", Icon.PALETTE, "Faces")
                .text(nickname, "Nickname", "Shown over your head")
                .keybind(key, "Punch key", "Plays the punch")
                .custom("Light", "Sun, glass or moon", 16, box -> new MultiStopToggleComponent(
                        new Box("stops", box.x(), box.y(), 60, 16), "", 3, light.get(), v -> light.set(v))
                        .stopAccents(0xFF6B7280, 0xFFD9A441, 0xFF3FA66B))
                .tracks(light)
                .group("Cards")
                .block(60, box -> new SwatchPickerComponent(box, SwatchPickerComponent.DYES, card.get(), v -> card.set(v)))
                .tracks(card)
                .action("Export", "Writes the faces as a resource pack", "Export", () -> { });
        if (back) {
            p.headerButton("Apply everywhere", "Every mod wears this", () -> { })
                    .headerButton("Demo", "Opens the components in this look", () -> { })
                    .search(false);
        }
        s.add(new Host(p));
        return b;
    }

    private enum Look { AUTO, LIGHT, DARK }

    private enum Preset { POTATO, LOW, MEDIUM, HIGH, ULTRA }

    /**
     * A one-tab world page cut in four sections, with a status line and a choice whose "Auto" resolves to Dark;
     * {@code after} sets the rail mode and the scroll.
     */
    private static SettingsPanel sections(Scene s, String sky, Consumer<SettingsPanel> after) {
        Store store = new Store();
        SettingsModel model = new SettingsModel();
        Setting<Boolean> caves = store.of(model, "caves", true);
        Setting<Integer> height = store.of(model, "height", 256);
        Setting<Look> look = store.of(model, "look", Look.AUTO);
        Setting<Integer> stars = store.of(model, "stars", 0);
        Setting<Integer> clouds = store.of(model, "clouds", 1);
        Setting<Boolean> waves = store.of(model, "waves", true);
        Setting<Integer> level = store.of(model, "level", 63);
        Setting<Integer> distance = store.of(model, "distance", 12);
        Setting<Boolean> shadows = store.of(model, "shadows", false);
        model.begin();
        SettingsPanel p = new SettingsPanel(s.theme(), s.words(), 0, 0, model, "World options", () -> { }, null);
        p.footer("minuit 2.2.0")
                .tab("world", Icon.CHIP, "World")
                .section("terrain", "Terrain")
                .toggle(caves, "Caves", "Carves caves under the surface")
                .slider(height, "Height", "The highest block", 128, 384, 16, null)
                .section("sky", sky)
                .choice(look, "Sky look", "Auto follows the time of day",
                        l -> l.name().charAt(0) + l.name().substring(1).toLowerCase())
                .marked(() -> Look.DARK.ordinal())
                .dropdown(stars, "Stars", "How many stars show", List.of("Auto", "Few", "Many"))
                .marked(() -> 2)
                .steps(clouds, "Clouds", null, 0, 2, 1, i -> new String[]{"Off", "Fast", "Fancy"}[i])
                .section("water", "Water")
                .toggle(waves, "Waves", "Moves the surface of the sea")
                .slider(level, "Sea level", null, 32, 96, 1, null)
                .section("performance", "Performance")
                .status("Chunks loaded", "Counted on the last frame", () -> "1,024 of 1,089")
                .status("Generator", null, () -> "Ready")
                .slider(distance, "View distance", "In chunks", 2, 32, 1, null)
                .toggle(shadows, "Soft shadows", "Costs a few frames");
        after.accept(p);
        s.add(new Host(p));
        return p;
    }

    /**
     * A page of choices whose labels run long: a three-option choice forced to a dropdown with its third option
     * marked, then a resolution choice forced to segments, whose labels get cut.
     */
    private static SettingsPanel choices(Scene s) {
        Store store = new Store();
        SettingsModel model = new SettingsModel();
        Setting<Integer> quality = store.of(model, "quality", 0);
        Setting<Integer> preset = store.of(model, "preset", 0);
        model.begin();
        SettingsPanel p = new SettingsPanel(s.theme(), s.words(), 0, 0, model, "Capture", () -> { }, null);
        p.tab("capture", Icon.CHIP, "Capture")
                .choice(quality, "Quality", "Auto picks from the frame time", "Auto", "Fast", "Fancy")
                .asDropdown()
                .marked(() -> 2)
                .choice(preset, "Size", "The picture saved", "Preset (512 x 512)", "Preset (1024 x 1024)",
                        "Preset (2048 x 2048)", "Preset (4096 x 4096)")
                .asSegments();
        s.add(new Host(p));
        return p;
    }

    /** A page of decimal sliders: a double in 0.05 steps with the default label, a float with its own format. */
    /** Stage size of the full-screen pages: wide enough for two 280 px columns beside the rail (SettingsPanel.ROW_MIN). */
    private static final int WIDE_W = 960;
    private static final int WIDE_H = 540;

    /** An edge-to-edge page at the wide stage size, two columns; the centred panel always keeps one. */
    private static SettingsPanel wide(Scene s, SettingsModel model, String title) {
        s.noSurface();
        s.paint((d, t) -> {
            for (int i = 0; i * 24 < WIDE_W; i++) {
                d.fill(i * 24, 0, Math.min(WIDE_W, i * 24 + 24), WIDE_H, i % 2 == 0 ? 0xFFE8E8E8 : 0xFF202020);
            }
        });
        return SettingsPanel.fullScreen(FullScreen.Mode.EDGE_TO_EDGE, s.theme(), s.words(), WIDE_W, WIDE_H, model, title,
                () -> { }, null).columns(2, 0);
    }

    private static void decimals(Scene s) {
        Store store = new Store();
        SettingsModel model = new SettingsModel();
        Setting<Double> gain = store.of(model, "gain", 0.35);
        Setting<Float> speed = store.of(model, "speed", 1.25F);
        model.begin();
        SettingsPanel p = new SettingsPanel(s.theme(), s.words(), 0, 0, model, "Audio", () -> { }, null);
        p.tab("audio", Icon.SPEAKER, "Audio")
                .slider(gain, "Gain", "In steps of 0.05", 0.0, 1.0, 0.05, null)
                .slider(speed, "Playback speed", "In quarter steps", 0.5F, 2F, 0.25F, v -> v + "x");
        s.add(new Host(p));
    }

    /** A small mod's page: one tab, seven rows, units in the values; {@code density} null keeps the default. */
    private static void small(Scene s, SettingsPanel.Density density) {
        small(s, density, false);
    }

    private static void small(Scene s, SettingsPanel.Density density, boolean fr) {
        Store store = new Store();
        SettingsModel model = new SettingsModel();
        Setting<Boolean> on = store.of(model, "on", true);
        Setting<Integer> strength = store.of(model, "strength", 100);
        Setting<Double> fade = store.of(model, "fade", 2.0);
        Setting<Integer> drop = store.of(model, "drop", 8);
        Setting<Integer> pitch = store.of(model, "pitch", 20);
        Setting<Boolean> third = store.of(model, "third", false);
        Setting<Boolean> others = store.of(model, "others", true);
        model.begin();
        SettingsPanel p = new SettingsPanel(s.theme(), s.words(), 0, 0, model, "Small mod", () -> { }, null);
        p.tab("main", Icon.CHIP, "Main")
                .toggle(on, fr ? "Activer l'effet de vertige" : "Effect", "Turns the whole effect on or off")
                .slider(strength, fr ? "Intensité de l'effet" : "Strength", "How strong the effect is", 0, 150, 5, v -> v + "%")
                .slider(fade, fr ? "Montée progressive" : "Fade in", "Time to reach full strength", 0.3, 5.0, 0.1,
                        v -> String.format(java.util.Locale.ROOT, "%.1f s", v))
                .slider(drop, fr ? "Hauteur de chute minimale" : "Minimum drop", "The height that starts it", 4, 64, 1, v -> v + " blocks")
                .slider(pitch, fr ? "Regard vers le bas" : "Look down", "Angle below the horizon", 0, 80, 1, v -> v + "°")
                .toggle(third, fr ? "Vue à la troisième personne" : "Third person", "Also in the third-person view")
                .toggle(others, fr ? "Pencher les autres joueurs" : "Other players", "Their bodies tip toward the drop");
        if (density != null) {
            p.density(density);
        }
        s.add(new Host(p));
    }

    /**
     * A row whose description follows its value, one line, then one too long for two after a
     * change and a tick: the row grows to two lines (DESCRIPTION_LINES) ending in "..." and the rows under it move down. {@code above} adds a choice slot over the list.
     */
    private static void growingText(Scene s, boolean above, int columns, boolean changed) {
        // columns above 1 draws a full-screen page at the wide stage size
        Store store = new Store();
        SettingsModel model = new SettingsModel();
        Setting<Boolean> fog = store.of(model, "fog", false);
        Setting<Boolean> rain = store.of(model, "rain", true);
        Setting<Boolean> snow = store.of(model, "snow", true);
        Setting<Look> look = store.of(model, "look", Look.AUTO);
        boolean[] grown = {false};
        model.begin();
        SettingsPanel p = columns > 1 ? wide(s, model, "Round world")
                : new SettingsPanel(s.theme(), s.words(), 0, 0, model, "Round world", () -> { }, null);
        if (above) {
            p.aboveRowsChoice(look, "Profile", l -> l.name().charAt(0) + l.name().substring(1).toLowerCase());
        }
        p.tab("world", Icon.CHIP, "World")
                .toggle(fog, "Edge fog", "Hides the edge")
                .descriptionFrom(() -> grown[0]
                        ? "Hides the edge of the world behind a fog that thickens with distance, so the curve of the"
                        + " horizon never shows a seam between the loaded chunks and the sky beyond them"
                        : "Hides the edge")
                .toggle(rain, "Rain", "Falls on the whole world")
                .toggle(snow, "Snow", "Falls near the poles");
        if (changed) {
            // a write by the panel's own control does not rebuild the rows: only the tick sees the new text
            grown[0] = true;
            p.tick();
        }
        s.add(columns > 1 ? new Host(p, WIDE_W, WIDE_H) : new Host(p));
    }

    /**
     * A five-cell preset slot over a seven-cell row kept on one line and a titled row with a live description.
     * {@code twoColumns} draws a full-screen page with two columns, where {@code span} makes the relief row take a
     * line of its own; the centred page keeps one column and spanColumns changes nothing there.
     * {@code hover} shows the preset slot's details.
     */
    private static SettingsPanel rowControls(Scene s, boolean hover, boolean twoColumns, boolean span) {
        Store store = new Store();
        SettingsModel model = new SettingsModel();
        Setting<Preset> preset = store.of(model, "preset", Preset.MEDIUM);
        Setting<Integer> stars = store.of(model, "stars", 0);
        Setting<Integer> relief = store.of(model, "relief", 3);
        Setting<Boolean> fog = store.of(model, "fog", false);
        Setting<Boolean> rain = store.of(model, "rain", true);
        Setting<Boolean> snow = store.of(model, "snow", true);
        model.begin();
        SettingsPanel p = twoColumns ? wide(s, model, "Round world")
                : new SettingsPanel(s.theme(), s.words(), 0, 0, model, "Round world", () -> { }, null);
        p.aboveRowsChoice(preset, "Preset", v -> v == Preset.POTATO ? "Potato" : v.name().charAt(0) + v.name().substring(1).toLowerCase())
                .asSegments().oneLine().details("Sets every quality piece below at once");
        p.tab("world", Icon.CHIP, "World")
                .choice(stars, "Stars", null, "Auto", "0", "1", "2", "3", "4", "5").oneLine()
                .toggle(fog, "Edge fog", "Hides the edge")
                .choice(relief, "Far relief", "Shape of far terrain", "Auto", "Off", "1", "2", "3", "4", "5");
        if (span) {
            p.spanColumns();
        }
        p.descriptionFrom(() -> "Relief level " + relief.get() + ", read live")
                .toggle(rain, "Rain", "Falls on the whole world")
                .toggle(snow, "Snow", "Falls near the poles");
        s.add(twoColumns ? new Host(p, WIDE_W, WIDE_H) : new Host(p));
        if (hover) {
            s.move(0, 0);
            for (int y = 20; y < 50; y += 2) {
                for (int x = 20; x < 200; x += 8) {
                    List<String> tip = p.tooltipAt(x, y);
                    if (tip != null && tip.stream().anyMatch(l -> l.contains("quality piece"))) {
                        s.move(x, y);
                        return p;
                    }
                }
            }
        }
        return p;
    }

    /** A preset slot greyed by enabledWhen above list rows that stay live. */
    private static void greyedSlot(Scene s) {
        Store store = new Store();
        SettingsModel model = new SettingsModel();
        Setting<Preset> preset = store.of(model, "preset", Preset.MEDIUM);
        Setting<Boolean> fog = store.of(model, "fog", false);
        Setting<Boolean> rain = store.of(model, "rain", true);
        model.begin();
        SettingsPanel p = new SettingsPanel(s.theme(), s.words(), 0, 0, model, "Round world", () -> { }, null);
        p.aboveRowsChoice(preset, "Preset", v -> v.name().charAt(0) + v.name().substring(1).toLowerCase())
                .asSegments().oneLine().enabledWhen(() -> false);
        p.tab("world", Icon.CHIP, "World")
                .toggle(fog, "Edge fog", "Hides the edge")
                .toggle(rain, "Rain", "Falls on the whole world");
        p.tick();
        s.add(new Host(p));
    }

    @Override
    public void states(Stage stage) {
        int w = SettingsPanel.WIDTH;
        int h = SettingsPanel.HEIGHT;
        stage.state("small page: one tab and seven rows", w, h, s -> small(s, null));
        stage.state("small page: French-length titles", w, h, s -> small(s, null, true));
        stage.state("small page: comfortable", w, h, s -> small(s, SettingsPanel.Density.COMFORTABLE));
        stage.state("big page: three tabs and many rows", w, h, s -> build(s, "camera", false));
        stage.state("decimal rows double and float", w, h, s -> decimals(s));
        stage.state("camera tab: steps, segmented, cycler, dropdown greyed", w, h, s -> build(s, "camera", false));
        stage.state("hands tab: toggle, slider, colour with Auto", w, h, s -> build(s, "hands", false));
        stage.state("faces tab: text, keybind, custom, group, block, action", w, h, s -> build(s, "faces", false));
        stage.state("changed: badges, Undo and Changed chips, reset glyphs", w, h, s -> build(s, "camera", false, b -> {
            b.swing.set(2);
            b.hand.set(Hand.BOTH);
            b.outline.set(0xFF3AB3DA);
        }));
        stage.state("row details: hover tooltip on the first row", w, h, s -> {
            Built b = build(s, "hands", false);
            s.move(0, 0);
            for (int y = 20; y < h; y += 4) {
                for (int x = 140; x < 260; x += 12) {
                    if (b.panel.tooltipAt(x, y) != null) {
                        s.move(x, y);
                        return;
                    }
                }
            }
        });
        stage.state("row details: hover tooltip on a lower row", w, h, s -> {
            Built b = build(s, "hands", false);
            s.move(0, 0);
            for (int y = 100; y < h; y += 4) {
                for (int x = 140; x < 260; x += 12) {
                    if (b.panel.tooltipAt(x, y) != null) {
                        s.move(x, y);
                        return;
                    }
                }
            }
        });
        stage.state("master off: every row greyed", w, h, s -> build(s, "hands", false, b -> b.enabled.set(false)));
        stage.state("sub-page: back arrow, header buttons, no search", w, h, s -> build(s, "hands", true));
        stage.state("sections: rail entry scrolled the list to Water", w, h,
                s -> sections(s, "Sky", p -> p.railSections(true).scrollTo("water")));
        stage.state("sections: rail light follows a wheel scroll down", w, h, s -> sections(s, "Sky", p -> {
            p.railSections(true);
            p.mouseScrolled(110, 120, -4);
            p.tick();
        }));
        stage.state("sections: tab mode keeps headings and scrollTo", w, h,
                s -> sections(s, "Sky", p -> p.scrollTo("performance")));
        stage.state("status rows: read-only values under Performance", w, h,
                s -> sections(s, "Sky", p -> p.railSections(true).scrollTo("performance")));
        stage.state("wide rail: a long section name widens it", w, h,
                s -> sections(s, "Sky and weather cycle", p -> p.railSections(true)));
        stage.state("choice marker: Auto chosen and Dark marked", w, h,
                s -> sections(s, "Sky", p -> p.railSections(true).scrollTo("sky")));
        stage.state("choice marker: dropdown open on the marked line", w, h, s -> {
            SettingsPanel p = choices(s);
            // the first row's dropdown sits at the right of its line; the first click that opens a list stops
            for (int x = w - 12; x > w / 2 && p.overlay() == null; x -= 6) {
                for (int y = 30; y < 52 && p.overlay() == null; y += 4) {
                    p.mouseClicked(x, y, 0);
                }
            }
        });
        stage.state("forced choices: dropdown for three options and cut segments", w, h, s -> choices(s));
        stage.state("forced choices: a cut segment shows its whole label", w, h, s -> {
            SettingsPanel p = choices(s);
            // a segment knows it is cut once a frame has drawn it
            s.move(0, 0);
            for (int y = h - 20; y > 40; y -= 2) {
                for (int x = 110; x < w - 10; x += 8) {
                    List<String> tip = p.tooltipAt(x, y);
                    if (tip != null && tip.contains("Preset (2048 x 2048)")) {
                        s.move(x, y);
                        return;
                    }
                }
            }
        });
        stage.state("header slot: a switch stays above the scrolled rows", w, h,
                s -> sections(s, "Sky", p -> p.aboveRows(14, box -> new ToggleComponent(box, "World generation on",
                        true, on -> { })).scrollTo("water")));
        stage.state("header slot: a choice row above the scrolled rows", w, h, s -> {
            Look[] picked = {Look.AUTO};
            sections(s, "Sky", p -> p.aboveRowsChoice(Setting.of("profile", Look.AUTO, () -> picked[0], v -> picked[0] = v),
                    "Profile", l -> l.name().charAt(0) + l.name().substring(1).toLowerCase()).scrollTo("water"));
        });
        stage.state("live text: a row title and description from suppliers", w, h,
                s -> sections(s, "Sky", p -> p.titleFrom(() -> "Soft shadows (needs restart)")
                        .descriptionFrom(() -> "Changed by the mod after the page was built").scrollTo("performance")));
        stage.state("live text: a description grows from one line to two", w, h, s -> growingText(s, false, 1, true));
        stage.state("live text: a growing description under a choice slot", w, h, s -> growingText(s, true, 1, true));
        stage.state("live text: a growing description under a choice slot in two columns, full screen", WIDE_W, WIDE_H,
                s -> growingText(s, true, 2, true));
        stage.state("live text: the one line description before the change, two columns full screen", WIDE_W, WIDE_H, s -> growingText(s, true, 2, false));
        stage.state("row controls: centred page keeps one column, spanColumns changes nothing", w, h,
                s -> rowControls(s, false, false, true));
        stage.state("row controls: two columns full screen, the relief row spans both", WIDE_W, WIDE_H,
                s -> rowControls(s, false, true, true));
        stage.state("row controls: two columns full screen, the same rows without spanColumns", WIDE_W, WIDE_H,
                s -> rowControls(s, false, true, false));
        stage.state("row controls: details tooltip on the preset slot", w, h, s -> rowControls(s, true, false, true));
        stage.state("row controls: a greyed preset slot over live rows", w, h, s -> greyedSlot(s));
    }
}
