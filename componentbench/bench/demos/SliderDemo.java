package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.widget.SliderComponent;

/** The library's slider, moved by scripted input. */
public final class SliderDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("start value", 180, 36, s ->
                s.add(new SliderComponent(new Box("v", 8, 10, 164, 16), 0, 100, 25, v -> { })));
        stage.state("dragged to 75%", 180, 36, s -> {
            s.add(new SliderComponent(new Box("v", 8, 10, 164, 16), 0, 100, 0, v -> { }));
            s.drag(10, 18, 8 + 164 * 3 / 4, 18);
        });
        stage.state("still dragging", 180, 36, s -> {
            s.add(new SliderComponent(new Box("v", 8, 10, 164, 16), 0, 100, 0, v -> { }));
            s.hold(10, 18, 90, 18);
        });
        stage.state("dragging with peek", 180, 76, s -> {
            s.panel().peekOnDrag(true);
            s.add(new SliderComponent(new Box("a", 8, 10, 164, 16), 0, 100, 30, v -> { }));
            s.add(new SliderComponent(new Box("b", 8, 30, 164, 16), 0, 100, 0, v -> { }));
            s.add(new SliderComponent(new Box("c", 8, 50, 164, 16), 0, 100, 70, v -> { }));
            s.hold(10, 38, 90, 38);
            s.waitMs(200);
        });
        stage.state("origin at centre, changed", 180, 36, s ->
                s.add(new SliderComponent(new Box("v", 8, 10, 164, 16), -100, 100, -50, v -> { })
                        .origin(0).defaultValue(0).markChanged(true)));
        stage.state("disabled", 180, 36, s -> {
            SliderComponent slider = s.add(new SliderComponent(new Box("v", 8, 10, 164, 16), 0, 100, 50, v -> { }));
            slider.active(false);
        });
        stage.state("arrow keys", 180, 36, s -> {
            SliderComponent slider = s.add(new SliderComponent(new Box("v", 8, 10, 164, 16), 0, 100, 40, v -> { })
                    .label(v -> v + " dB"));
            s.focus(slider);
            for (int i = 0; i < 5; i++) {
                s.key(InputKey.RIGHT);
            }
        });
        stage.state("notches", 200, 44, s ->
                s.add(new SliderComponent(new Box("v", 8, 8, 184, 28), 0, 100, 50, v -> { })
                        .step(25).notches(v -> v + "%")));
        stage.state("notches crowded", 120, 44, s ->
                s.add(new SliderComponent(new Box("v", 8, 8, 104, 28), 0, 100, 20, v -> { })
                        .step(10).notches(v -> v + " blocks")));
        stage.state("decimal two keys right", 180, 36, s -> {
            SliderComponent slider = s.add(SliderComponent.decimal(new Box("v", 8, 10, 164, 16), 0.0, 1.0, 0.05, 0.5,
                    v -> { }, null));
            s.focus(slider);
            s.key(InputKey.RIGHT);
            s.key(InputKey.RIGHT);
        });
    }
}
