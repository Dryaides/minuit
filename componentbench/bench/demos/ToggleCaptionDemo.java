package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.ToggleComponent;

/** ToggleComponent.caption (a faint second line) and reasonCaption (why a widget is off, under it). */
public final class ToggleCaptionDemo implements Demo {
    private static final int CH = ToggleComponent.CAPTION_HEIGHT;

    @Override
    public void states(Stage stage) {
        stage.state("toggles with captions", 264, 8 + 2 * (CH + 4) + 4, s -> {
            s.add(new ToggleComponent(new Box("spec", 8, 8, 248, CH), "Allow spectators", true, v -> { })
                    .caption("Players outside the round can watch"));
            s.add(new ToggleComponent(new Box("late", 8, 8 + CH + 4, 248, CH), "Late join", false, v -> { })
                    .caption("New players wait for the next round"));
        });
        stage.state("reason under a disabled button", 220, 8 + 20 + BaseComponent.REASON_CAPTION_HEIGHT + 14, s -> {
            ButtonComponent start = s.add(new ButtonComponent(new Box("start", 8, 8, 110, 20), "Start round", () -> { })
                    .disabled(true, "Needs 2 players"));
            start.reasonCaption(true);
        });
    }
}
