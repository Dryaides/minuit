package bench.demos;

import bench.api.Demo;
import bench.api.Stage;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.draw.Icon;
import java.util.List;

/** The library's own button: proves the renderer, and shows the shape of a demo. */
public final class ButtonDemo implements Demo {
    @Override
    public void states(Stage stage) {
        stage.state("roles", 196, 62, s -> {
            s.add(new ButtonComponent(new Box("hero", 8, 8, 86, 20), "Hero", () -> { }).role(ButtonComponent.Role.HERO));
            s.add(new ButtonComponent(new Box("primary", 102, 8, 86, 20), "Primary", () -> { }).role(ButtonComponent.Role.PRIMARY));
            s.add(new ButtonComponent(new Box("secondary", 8, 34, 86, 20), "Secondary", () -> { }).role(ButtonComponent.Role.SECONDARY));
            s.add(new ButtonComponent(new Box("destructive", 102, 34, 86, 20), "Destroy", () -> { }).role(ButtonComponent.Role.DESTRUCTIVE));
        });
        stage.state("hover", 110, 36, s -> {
            s.add(new ButtonComponent(new Box("b", 8, 8, 94, 20), "Hover me", () -> { }).role(ButtonComponent.Role.PRIMARY));
            s.move(50, 18);
        });
        stage.state("pressed", 110, 36, s -> {
            s.add(new ButtonComponent(new Box("b", 8, 8, 94, 20), "Held down", () -> { }).role(ButtonComponent.Role.PRIMARY));
            s.press(50, 18);
        });
        stage.state("ghost at rest", 110, 36, s ->
                s.add(new ButtonComponent(new Box("b", 8, 8, 94, 20), "Actions", () -> { }).style(ButtonComponent.Style.GHOST)));
        stage.state("disabled", 110, 36, s ->
                s.add(new ButtonComponent(new Box("b", 8, 8, 94, 20), "Disabled", () -> { }).active(false)));
        stage.state("tooltip", 260, 70, s -> {
            s.add(new ButtonComponent(new Box("b", 8, 42, 94, 20), "Save", () -> { })
                    .tooltip("Save", "Writes the settings to disk"));
            s.move(50, 50);
            s.settle(1500);
        });
        stage.state("small", 200, 36, s -> {
            s.add(ButtonComponent.small(new Box("a", 8, 8, 40, 16), "Add", () -> { }));
            s.add(ButtonComponent.small(new Box("b", 56, 8, 60, 16), "A long caption", () -> { }));
            s.add(ButtonComponent.small(new Box("c", 124, 8, 40, 16), "Off", () -> { }).active(false));
        });
        stage.state("modes", 220, 62, s -> {
            List<ButtonComponent.Mode> modes = List.of(new ButtonComponent.Mode("Allow", 0xFF3FA34D),
                    new ButtonComponent.Mode("Ask", 0xFFD9A441), new ButtonComponent.Mode("Deny", 0xFFC0443C));
            s.add(ButtonComponent.modes(new Box("a", 8, 8, 64, 20), modes, 0, i -> { }));
            s.add(ButtonComponent.modes(new Box("b", 80, 8, 64, 20), modes, 2, i -> { }));
            s.add(ButtonComponent.modes(new Box("c", 152, 8, 60, 20), modes, 1, i -> { }).active(false));
            s.add(ButtonComponent.modes(new Box("d", 8, 34, 64, 20), modes, 0, i -> { }));
            s.click(40, 44);
        });
        // Progress fill: rows are angles 0, 90, 45, 200; columns are 0, 0.42 and 1.
        stage.state("progress fill", 300, 116, s -> {
            float[] angles = {0F, 90F, 45F, 200F};
            float[] values = {0F, 0.42F, 1F};
            for (int r = 0; r < angles.length; r++) {
                for (int c = 0; c < values.length; c++) {
                    s.add(new ButtonComponent(new Box("p" + r + c, 8 + c * 96, 8 + r * 26, 88, 20),
                            "Installing " + Math.round(values[c] * 100) + "%", () -> { })
                            .fillAngle(angles[r]).progress(values[c]));
                }
            }
            s.settle(1500);
        });
        stage.state("progress fill stepped and hero", 300, 36, s -> {
            s.add(new ButtonComponent(new Box("s", 8, 8, 88, 20), "Step 10", () -> { }).fillStep(10).progress(0.42F));
            s.add(new ButtonComponent(new Box("h", 104, 8, 88, 20), "Hero 60%", () -> { })
                    .role(ButtonComponent.Role.HERO).progress(0.6F));
            s.add(new ButtonComponent(new Box("p", 200, 8, 92, 20), "Primary 60%", () -> { })
                    .role(ButtonComponent.Role.PRIMARY).progress(0.6F));
            s.settle(1500);
        });
        stage.state("progress busy and done", 300, 36, s -> {
            s.add(new ButtonComponent(new Box("b", 8, 8, 88, 20), "Fetching", () -> { }).busy(true));
            s.add(new ButtonComponent(new Box("v", 104, 8, 88, 20), "Unpacking", () -> { }).fillAngle(90F).busy(true));
            s.add(new ButtonComponent(new Box("d", 200, 8, 92, 20), "Install", () -> { })
                    .progress(0.8F).done("Installed", 0xFF3FA34D));
            s.waitMs(400);
        });
        stage.state("progress failed", 110, 36, s ->
                s.add(new ButtonComponent(new Box("f", 8, 8, 94, 20), "Install", () -> { })
                        .progress(0.6F).failed("Failed")));
        stage.state("cooldown a third left", 110, 36, s ->
                s.add(new ButtonComponent(new Box("c", 8, 8, 94, 20), "Dash", () -> { }).cooldown(0.33F)));
        stage.state("hold to confirm halfway", 110, 36, s -> {
            s.add(new ButtonComponent(new Box("h", 8, 8, 94, 20), "Hold to delete", () -> { })
                    .role(ButtonComponent.Role.DESTRUCTIVE).holdToConfirm(1000));
            s.press(50, 18);
            s.waitMs(500);
            // The default settle would keep the clock running past the half: the hold would read 90 % or fire.
            s.settle(0);
        });
        stage.state("refresh turning while it loads", 120, 36, s -> {
            s.add(new ButtonComponent(new Box("r", 8, 8, 20, 20), "", () -> { }).icon(Icon.REFRESH).loading(true));
            s.add(new ButtonComponent(new Box("l", 34, 8, 76, 20), "Refresh", () -> { }).icon(Icon.REFRESH).loading(true));
            s.waitMs(130);
        });
    }
}
