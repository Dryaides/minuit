package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.SettingRowComponent;
import dev.dryaides.minuit.widget.SettingRowComponent.Shape;
import dev.dryaides.minuit.widget.SliderComponent;
import dev.dryaides.minuit.widget.ToggleComponent;

/** The settings page row at the panel's 376 px width. */
public final class SettingRowDemo implements Demo {
    private static final int W = 376;
    private static final int X = 12;
    private static final int RW = W - 2 * X;
    private static final int STACKED = SettingRowComponent.heightFor(Shape.STACKED, true, 12);
    private static final String LONG = "Plays a soft click on every button, tab and toggle, and a longer chime when a"
            + " panel opens, so a blind run can be followed by ear";

    private static ToggleComponent toggle(boolean on) {
        return new ToggleComponent(new Box("t", 0, 0, ToggleComponent.SWITCH, 12), "", on, v -> { });
    }

    private static SliderComponent slider() {
        return new SliderComponent(new Box("s", 0, 0, 120, 12), 0, 100, 60, v -> { });
    }

    private static SettingRowComponent inline(Scene s, String desc, boolean changed) {
        return s.add(new SettingRowComponent(new Box("r", X, 6, RW, 30), "Interface sounds", desc, toggle(true))
                .onReset(() -> { }).changed(changed));
    }

    @Override
    public void states(Stage stage) {
        stage.state("inline", W, 42, s -> inline(s, "Plays a click on every button", false));
        stage.state("inline, changed, reset glyph", W, 42, s -> inline(s, "Plays a click on every button", true));
        stage.state("inline, description cut", W, 42, s -> inline(s, LONG, true));
        stage.state("inline, description cut, tooltip", W, 70, s -> {
            inline(s, LONG, true);
            s.move(60, 24);
        });
        stage.state("inline, no description", W, 42, s ->
                s.add(new SettingRowComponent(new Box("r", X, 6, RW, 30), "Interface sounds", "", toggle(false))));
        stage.state("stacked", W, 76, s ->
                s.add(new SettingRowComponent(new Box("r", X, 6, RW, SettingRowComponent.heightFor(Shape.STACKED, true, 12)),
                        "Volume", "Applies to every sound the mod makes", slider())
                        .shape(Shape.STACKED).onReset(() -> { }).changed(true)));
        stage.state("stacked rows, dragging with peek", W, 3 * STACKED + 12, s -> {
            s.panel().peekOnDrag(true);
            SliderComponent dragged = null;
            for (int i = 0; i < 3; i++) {
                SliderComponent slider = slider();
                s.add(new SettingRowComponent(new Box("r" + i, X, 6 + i * STACKED, RW, STACKED),
                        new String[] {"Volume", "Pitch", "Reach"}[i], "Applies to every sound the mod makes", slider)
                        .shape(Shape.STACKED).onReset(() -> { }).changed(true));
                if (i == 1) {
                    dragged = slider;
                }
            }
            s.waitMs(16);
            int y = dragged.y() + dragged.h() / 2;
            s.hold(dragged.x() + dragged.w() * 6 / 10, y, dragged.x() + dragged.w() / 4, y);
            s.waitMs(200);
        });
        stage.state("header", W, 42, s ->
                s.add(new SettingRowComponent(new Box("r", X, 6, RW, SettingRowComponent.heightFor(Shape.HEADER, true, 0)),
                        "Sounds", "What the mod plays and when", null).shape(Shape.HEADER)));
        stage.state("greyed", W, 42, s -> {
            SettingRowComponent row = inline(s, "Needs sounds turned on", true);
            row.active(false);
        });
        stage.state("flash", W, 42, s -> inline(s, "Plays a click on every button", false).flash());
    }
}
