package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.EditableLabelComponent;
import dev.dryaides.minuit.InputKey;

/** A room name that turns into a field on a click: at rest, hovered, editing, a refused name. */
public final class EditableLabelDemo implements Demo {
    private static final int W = 180;
    private static final int H = 16 + EditableLabelComponent.ERROR_LINE + 24;

    private static EditableLabelComponent room() {
        return new EditableLabelComponent(new Box("name", 8, 8, 164, 16), "Survival with friends",
                name -> name.isBlank() ? "A room needs a name" : null);
    }

    @Override
    public void states(Stage stage) {
        stage.state("at rest", W, H, s -> s.add(room()));
        stage.state("hovered, underlined", W, H, s -> {
            s.add(room());
            s.move(40, 14);
        });
        stage.state("editing after a click", W, H, s -> {
            s.add(room());
            s.click(40, 14);
            s.key(InputKey.END);
            s.type(" 2");
        });
        stage.state("empty name refused", W, H, s -> {
            s.add(room());
            s.click(40, 14);
            s.key(InputKey.SELECT_ALL);
            s.key(InputKey.BACKSPACE);
            s.key(InputKey.ENTER);
            s.move(-100, -100);
        });
    }
}
