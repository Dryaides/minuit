package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.draw.Icon;

/** ButtonComponent.confirm (a second click within the time runs it) and shortcut (a key cap on the face). */
public final class ButtonConfirmDemo implements Demo {
    private static final int W = 200;

    private static ButtonComponent delete(int[] runs) {
        return new ButtonComponent(new Box("del", 8, 8, 110, 20), "Delete world", () -> runs[0]++)
                .role(ButtonComponent.Role.DESTRUCTIVE).clickToConfirm("Sure?", 3000);
    }

    @Override
    public void states(Stage stage) {
        stage.state("confirm at rest", W, 36, s -> s.add(delete(new int[1])));
        stage.state("armed after one click", W, 56, s -> {
            int[] runs = new int[1];
            s.add(delete(runs));
            s.caption(() -> runs[0] == 0 ? "Not deleted yet" : "Deleted");
            s.click(60, 18);
        });
        stage.state("second click runs it", W, 56, s -> {
            int[] runs = new int[1];
            s.add(delete(runs));
            s.caption(() -> runs[0] == 0 ? "Not deleted yet" : "Deleted");
            s.click(60, 18);
            s.waitMs(500);
            s.click(60, 18);
        });
        stage.state("disarmed after 3 s", W, 36, s -> {
            s.add(delete(new int[1]));
            s.click(60, 18);
            s.waitMs(3200);
        });
        stage.state("shortcut key caps", W, 60, s -> {
            s.add(new ButtonComponent(new Box("map", 8, 8, 110, 20), "Open map", () -> { }).shortcut("M"));
            s.add(new ButtonComponent(new Box("inv", 8, 32, 110, 20), "Backpack", () -> { }).icon(Icon.FOLDER).shortcut("B"));
            s.add(new ButtonComponent(new Box("studio", 124, 8, 68, 20), "Studio", () -> { }).shortcut("F6").disabled(true));
        });
    }
}
