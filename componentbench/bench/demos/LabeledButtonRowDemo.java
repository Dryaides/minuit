package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.LabeledButtonRowComponent;

/** A label and buttons of one width filling the line; rows sharing one label column; wrapping when narrow. */
public final class LabeledButtonRowDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("one row", 260, 36, s -> {
            LabeledButtonRowComponent row = s.add(new LabeledButtonRowComponent(new Box("boost", 8, 8, 244, 0), "XP boost"));
            row.add("x2", () -> { });
            row.add("x5", () -> { }).role(ButtonComponent.Role.SECONDARY);
            row.add("x10", () -> { }).role(ButtonComponent.Role.SECONDARY);
        });
        stage.state("rows sharing a label column", 260, 84, s -> {
            String[][] rows = {{"Time", "Day", "Noon", "Night"}, {"Weather", "Clear", "Rain", "Thunder"},
                    {"Difficulty", "Easy", "Normal", "Hard"}};
            for (int i = 0; i < rows.length; i++) {
                LabeledButtonRowComponent row = s.add(new LabeledButtonRowComponent(new Box("r" + i, 8, 8 + i * 24, 244, 0), rows[i][0])
                        .labelWidth(56));
                for (int b = 1; b < rows[i].length; b++) {
                    row.add(rows[i][b], () -> { });
                }
            }
        });
        stage.state("narrow, buttons wrap", 160, 64, s -> {
            LabeledButtonRowComponent row = s.add(new LabeledButtonRowComponent(new Box("give", 8, 8, 144, 0), "Give")
                    .minButtonWidth(40));
            row.add("Stone", () -> { });
            row.add("Oak Log", () -> { });
            row.add("Torch", () -> { });
            row.add("Bread", () -> { });
        });
    }
}
