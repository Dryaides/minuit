package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.widget.ScrollComponent;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.widget.ThemePickerPanel;
import dev.dryaides.minuit.widget.TierLadderComponent;
import dev.dryaides.minuit.widget.ToggleGroupComponent;
import dev.dryaides.minuit.widget.ToggleGroupComponent.Mode;
import java.util.List;
import java.util.Set;

/** Proofs of the 2.1.0 fixes: single toggle group ends, scrolled toggle group, compact tier ladder, theme page. */
public final class FixesProofDemo implements Demo {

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
        @Override public boolean mouseScrolled(double mx, double my, double amount) { return panel.mouseScrolled(mx, my, amount); }
        @Override public List<String> tooltipAt(double mx, double my) { return panel.tooltipAt(mx, my); }
        @Override public void tick() { panel.tickAll(); }
    }

    private static void page(Scene s, String tab, int scrolls) {
        SettingsModel model = new SettingsModel();
        model.tab(tab.equals("display") ? "colours" : tab);
        model.begin();
        ThemePickerPanel p = new ThemePickerPanel(s.words(), 0, 0, s.theme(), null, c -> { }, c -> { }, () -> { }, () -> { }, () -> { }, model);
        p.background("none", id -> { });
        p.faceOpacity(100, 40, 100, 100, v -> { });
        p.fullScreenBlur(true, b -> { });
        p.uiScale(0, v -> { });
        s.add(new Host(p));
        // a changed setting makes the header show "Changed" and "Undo changes"
        for (dev.dryaides.minuit.widget.Setting<?> st : model.settings()) {
            if (st.id().endsWith("face opacity")) {
                @SuppressWarnings("unchecked") dev.dryaides.minuit.widget.Setting<Integer> o = (dev.dryaides.minuit.widget.Setting<Integer>) st;
                o.set(80);
            }
        }
        if (tab.equals("display")) {
            s.click(42, 90);
        }
        for (int i = 0; i < scrolls; i++) {
            s.scroll(200, 120, -4);
        }
    }

    private static void toggleOnly(Scene s, int selected) {
        s.add(new ToggleGroupComponent(new Box("g", 8, 8, 120, 20), List.of("x1", "x10", "MAX"), Mode.SINGLE,
                Set.of(selected), on -> { }));
    }

    @Override
    public void states(Stage stage) {
        stage.state("fix1 single first selected", 136, 36, s -> toggleOnly(s, 0));
        stage.state("fix1 single last selected", 136, 36, s -> toggleOnly(s, 2));
        stage.state("fix2 toggle group in scroll 40", 200, 110, s -> {
            ScrollComponent sc = s.add(new ScrollComponent(new Box("s", 8, 8, 184, 94)));
            sc.add(new ButtonComponent(new Box("a", 12, 12, 100, 20), "Above", () -> { }));
            sc.add(new ToggleGroupComponent(new Box("g", 12, 58, 150, 20), List.of("One", "Two", "Three"), Mode.SINGLE,
                    Set.of(1), on -> { }));
            sc.add(new ToggleGroupComponent(new Box("g2", 12, 98, 150, 20), List.of("Low", "Mid", "High"), Mode.SINGLE,
                    Set.of(0), on -> { }));
            sc.add(new ButtonComponent(new Box("b", 12, 138, 100, 20), "Below", () -> { }));
            sc.setScroll(40);
        });
        stage.state("fix3 ladders done current locked", 120, 60, s -> {
            s.add(new TierLadderComponent(new Box("t5", 4, 8, 112, 16), 5).compact().lead(Icon.CHECK.glyph(), "A").current(2));
            s.add(new TierLadderComponent(new Box("t3", 4, 32, 112, 16), 3).compact().lead(Icon.SUN.glyph(), "B").current(1));
        });
        int w = ThemePickerPanel.WIDTH;
        int h = ThemePickerPanel.HEIGHT;
        stage.state("fix4 colours", w, h, s -> page(s, "colours", 0));
        stage.state("fix4 colours scrolled", w, h, s -> page(s, "colours", 1));
        stage.state("fix4 display", w, h, s -> page(s, "display", 0));
    }
}
