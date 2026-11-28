package bench.demos;

import bench.api.Demo;
import bench.api.Scene;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.DialogComponent;
import dev.dryaides.minuit.InputKey;

/** DialogComponent.input (a field checked on Enter) and holdToConfirm (an action that needs a hold). */
public final class DialogInputDemo implements Demo {
    private static final int W = 300;
    private static final int H = 176;
    private static final Box AREA = new Box("area", 0, 0, W, H);
    private static final int SETTLED = 260;

    private static DialogComponent open(Scene s, DialogComponent dialog) {
        s.fixture(new ButtonComponent(new Box("join", 8, 8, 90, 20), "Join server", () -> { }));
        s.add(dialog);
        dialog.open(s.panel());
        s.waitMs(SETTLED);
        return dialog;
    }

    private static DialogComponent password() {
        return new DialogComponent(AREA).title("Room password").message("Alex locked this room.")
                .input("Password", pw -> pw.equals("creeper") ? null : "Wrong password")
                .action("Join", ButtonComponent.Role.PRIMARY, () -> { })
                .action("Cancel", ButtonComponent.Role.SECONDARY, () -> { });
    }

    private static DialogComponent reset() {
        return new DialogComponent(AREA).title("Reset all progress?")
                .message("Every quest, skill and unlock goes back to the start. This cannot be undone.")
                .action("Reset", ButtonComponent.Role.DESTRUCTIVE, () -> { })
                .action("Keep", ButtonComponent.Role.SECONDARY, () -> { })
                .holdToConfirm(0, 1500);
    }

    @Override
    public void states(Stage stage) {
        stage.state("password, empty", W, H, s -> open(s, password()));
        stage.state("password, typed", W, H, s -> {
            open(s, password());
            s.type("diamond");
        });
        stage.state("wrong password stays open", W, H, s -> {
            open(s, password());
            s.type("diamond");
            s.key(InputKey.ENTER);
        });
        stage.state("hold to reset", W, H, s -> open(s, reset()));
        stage.state("holding Reset, half way", W, H, s -> {
            open(s, reset());
            s.hold(162, 104, 162, 104);
            s.waitMs(750);
        });
    }
}
