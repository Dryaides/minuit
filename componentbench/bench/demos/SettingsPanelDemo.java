package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.CyclerRowComponent;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.Icon;
import dev.dryaides.minuit.KeyBinding;
import dev.dryaides.minuit.KeyPress;
import dev.dryaides.minuit.MultiStopToggleComponent;
import dev.dryaides.minuit.Setting;
import dev.dryaides.minuit.SettingsModel;
import dev.dryaides.minuit.SettingsPanel;
import dev.dryaides.minuit.SwatchPickerComponent;
import dev.dryaides.minuit.Theme;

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
            super(new Box("host", 0, 0, SettingsPanel.WIDTH, SettingsPanel.HEIGHT));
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
                .footer("minuit 2.1.0")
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
                .slider(volume, "Volume", "Applies to every sound the mod makes", 0, 100, 5, v -> v + " %")
                .enabledWhen(sounds::get)
                .keywords("loud", "quiet")
                .color(b.outline, "Outline colour", "The ring around a punched block",
                        new int[]{0xFFFFFFFF, 0xFFF9801D, 0xFF3AB3DA, 0xFF80C71F})
                .autoColor("Auto", "Follows the theme's accent")
                .railHeading("CREATE")
                .tab("faces", Icon.PALETTE, "Faces")
                .text(nickname, "Nickname", "Shown over your head")
                .keybind(key, "Punch key", "Plays the punch")
                .custom("Light", "Sun, glass or moon", 16, box -> new MultiStopToggleComponent(
                        new Box("stops", box.x(), box.y(), 60, 16), "", 3, light.get(), v -> light.set(v)))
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

    @Override
    public void states(Stage stage) {
        int w = SettingsPanel.WIDTH;
        int h = SettingsPanel.HEIGHT;
        stage.state("camera tab: steps, segmented, cycler, dropdown greyed", w, h, s -> build(s, "camera", false));
        stage.state("hands tab: toggle, slider, colour with Auto", w, h, s -> build(s, "hands", false));
        stage.state("faces tab: text, keybind, custom, group, block, action", w, h, s -> build(s, "faces", false));
        stage.state("changed: badges, Undo and Changed chips, reset glyphs", w, h, s -> build(s, "camera", false, b -> {
            b.swing.set(2);
            b.hand.set(Hand.BOTH);
            b.outline.set(0xFF3AB3DA);
        }));
        stage.state("master off: every row greyed", w, h, s -> build(s, "hands", false, b -> b.enabled.set(false)));
        stage.state("sub-page: back arrow, header buttons, no search", w, h, s -> build(s, "hands", true));
    }
}
